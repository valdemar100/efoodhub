package br.com.efoodhub.pedidos.repository;

import br.com.efoodhub.pedidos.model.Cliente;
import br.com.efoodhub.pedidos.model.ItemPedido;
import br.com.efoodhub.pedidos.model.Pedido;
import br.com.efoodhub.pedidos.model.Produto;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PedidoRepository {
  private static final String PEDIDO_SELECT = """
      SELECT
        p.id,
        p.numero_pedido,
        p.data_hora,
        p.status,
        p.observacoes,
        p.valor_total,
        c.id AS cliente_id,
        c.nome AS cliente_nome,
        c.telefone AS cliente_telefone,
        c.endereco AS cliente_endereco
      FROM pedidos.pedidos p
      LEFT JOIN pedidos.clientes c ON c.id = p.cliente_id
      """;

  private final JdbcTemplate jdbc;

  public PedidoRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public boolean saudavel() {
    return jdbc.queryForObject("SELECT 1", Integer.class) == 1;
  }

  public List<Produto> listarProdutos() {
    return jdbc.query("""
        SELECT id, nome, preco, descricao
        FROM pedidos.produtos
        WHERE ativo = true
        ORDER BY nome
        """, (row, index) -> produto(row));
  }

  public Map<UUID, Produto> buscarProdutos(List<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }

    String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(", "));
    List<Produto> produtos = jdbc.query("""
        SELECT id, nome, preco, descricao
        FROM pedidos.produtos
        WHERE ativo = true AND id IN (%s)
        """.formatted(placeholders), (row, index) -> produto(row), ids.toArray());

    return produtos.stream().collect(Collectors.toMap(Produto::id, produto -> produto));
  }

  @Transactional
  public Pedido salvar(PedidoCadastro cadastro) {
    UUID clienteId = resolverCliente(cadastro.cliente(), cadastro.clienteId());

    jdbc.update("""
        INSERT INTO pedidos.pedidos (
          id,
          numero_pedido,
          cliente_id,
          status,
          observacoes,
          valor_total
        )
        VALUES (?, ?, ?, 'PENDENTE', ?, ?)
        """,
        cadastro.id(),
        cadastro.numeroPedido(),
        clienteId,
        cadastro.observacoes(),
        cadastro.valorTotal());

    for (ItemCadastro item : cadastro.itens()) {
      jdbc.update("""
          INSERT INTO pedidos.itens_pedido (
            id,
            pedido_id,
            produto_id,
            quantidade,
            preco_unitario,
            subtotal
          )
          VALUES (?, ?, ?, ?, ?, ?)
          """,
          UUID.randomUUID(),
          cadastro.id(),
          item.produtoId(),
          item.quantidade(),
          item.precoUnitario(),
          item.subtotal());
    }

    return buscarPorId(cadastro.id()).orElseThrow();
  }

  public Optional<Pedido> buscarPorId(UUID id) {
    List<Pedido> pedidos = jdbc.query(
        PEDIDO_SELECT + " WHERE p.id = ?",
        (row, index) -> pedido(row),
        id);
    return pedidos.stream().findFirst();
  }

  public List<Pedido> listar(String status, LocalDate data, UUID clienteId) {
    List<String> filters = new ArrayList<>();
    List<Object> params = new ArrayList<>();

    if (status != null && !status.isBlank()) {
      filters.add("p.status = ?");
      params.add(status);
    }

    if (data != null) {
      filters.add("p.data_hora::date = ?::date");
      params.add(data);
    }

    if (clienteId != null) {
      filters.add("p.cliente_id = ?");
      params.add(clienteId);
    }

    String where = filters.isEmpty() ? "" : " WHERE " + String.join(" AND ", filters);
    return jdbc.query(
        PEDIDO_SELECT + where + " ORDER BY p.data_hora DESC",
        (row, index) -> pedido(row),
        params.toArray());
  }

  public Optional<Pedido> marcarFeito(UUID id) {
    int updated = jdbc.update("""
        UPDATE pedidos.pedidos
        SET status = 'FEITO'
        WHERE id = ? AND status = 'PENDENTE'
        """, id);
    return updated == 0 ? Optional.empty() : buscarPorId(id);
  }

  private UUID resolverCliente(Cliente cliente, UUID clienteId) {
    if (clienteId != null) {
      return clienteId;
    }

    if (cliente == null || cliente.nome() == null || cliente.nome().isBlank()) {
      return null;
    }

    UUID id = cliente.id() == null ? UUID.randomUUID() : cliente.id();
    jdbc.update("""
        INSERT INTO pedidos.clientes (id, nome, telefone, endereco)
        VALUES (?, ?, ?, ?)
        ON CONFLICT (id) DO UPDATE SET
          nome = EXCLUDED.nome,
          telefone = EXCLUDED.telefone,
          endereco = EXCLUDED.endereco
        """,
        id,
        cliente.nome().trim(),
        blankAsNull(cliente.telefone()),
        blankAsNull(cliente.endereco()));
    return id;
  }

  private Pedido pedido(ResultSet row) throws SQLException {
    UUID id = row.getObject("id", UUID.class);
    UUID clienteId = row.getObject("cliente_id", UUID.class);
    Cliente cliente = clienteId == null
        ? null
        : new Cliente(
            clienteId,
            row.getString("cliente_nome"),
            row.getString("cliente_telefone"),
            row.getString("cliente_endereco"));

    return new Pedido(
        id,
        row.getString("numero_pedido"),
        row.getObject("data_hora", OffsetDateTime.class),
        row.getString("status"),
        value(row.getString("observacoes")),
        row.getBigDecimal("valor_total"),
        cliente,
        buscarItens(id));
  }

  private List<ItemPedido> buscarItens(UUID pedidoId) {
    return jdbc.query("""
        SELECT
          ip.id,
          ip.produto_id,
          prod.nome AS produto,
          ip.quantidade,
          ip.preco_unitario,
          ip.subtotal
        FROM pedidos.itens_pedido ip
        JOIN pedidos.produtos prod ON prod.id = ip.produto_id
        WHERE ip.pedido_id = ?
        ORDER BY prod.nome
        """,
        (row, index) -> new ItemPedido(
            row.getObject("id", UUID.class),
            row.getObject("produto_id", UUID.class),
            row.getString("produto"),
            row.getInt("quantidade"),
            row.getBigDecimal("preco_unitario"),
            row.getBigDecimal("subtotal")),
        pedidoId);
  }

  private Produto produto(ResultSet row) throws SQLException {
    return new Produto(
        row.getObject("id", UUID.class),
        row.getString("nome"),
        row.getBigDecimal("preco"),
        value(row.getString("descricao")));
  }

  private String blankAsNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private String value(String value) {
    return value == null ? "" : value;
  }

  public record PedidoCadastro(
      UUID id,
      String numeroPedido,
      Cliente cliente,
      UUID clienteId,
      String observacoes,
      List<ItemCadastro> itens,
      BigDecimal valorTotal
  ) {
  }

  public record ItemCadastro(
      UUID produtoId,
      int quantidade,
      BigDecimal precoUnitario,
      BigDecimal subtotal
  ) {
  }
}
