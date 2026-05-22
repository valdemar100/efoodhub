package br.com.efoodhub.estoque.repository;

import br.com.efoodhub.estoque.model.BaixaPedidoResponse;
import br.com.efoodhub.estoque.model.BaixaPedidoResponse.ItemConsumido;
import br.com.efoodhub.estoque.model.EntradaEstoqueRequest;
import br.com.efoodhub.estoque.model.Estoque;
import br.com.efoodhub.estoque.model.Ingrediente;
import br.com.efoodhub.estoque.model.ReceitaItem;
import br.com.efoodhub.estoque.support.ApiException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class EstoqueRepository {
  private final JdbcTemplate jdbc;

  public EstoqueRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public boolean saudavel() {
    return jdbc.queryForObject("SELECT 1", Integer.class) == 1;
  }

  public List<Estoque> listar(boolean apenasBaixo) {
    String filtro = apenasBaixo ? "WHERE quantidade <= quantidade_minima" : "";
    return jdbc.query("""
        SELECT id, nome, unidade_medida, quantidade, quantidade_minima
        FROM estoque.ingredientes
        %s
        ORDER BY nome
        """.formatted(filtro), (row, index) -> estoque(row));
  }

  public Optional<Estoque> repor(EntradaEstoqueRequest input) {
    if (input.id() != null) {
      List<Estoque> atualizados = jdbc.query("""
          UPDATE estoque.ingredientes
          SET
            quantidade = quantidade + ?,
            quantidade_minima = COALESCE(?, quantidade_minima)
          WHERE id = ?
          RETURNING id, nome, unidade_medida, quantidade, quantidade_minima
          """,
          (row, index) -> estoque(row),
          input.quantidade(),
          input.quantidadeMinima(),
          input.id());
      return atualizados.stream().findFirst();
    }

    Estoque criado = jdbc.queryForObject("""
        INSERT INTO estoque.ingredientes (
          id,
          nome,
          unidade_medida,
          quantidade,
          quantidade_minima
        )
        VALUES (?, ?, ?, ?, ?)
        ON CONFLICT (nome) DO UPDATE SET
          unidade_medida = EXCLUDED.unidade_medida,
          quantidade = estoque.ingredientes.quantidade + EXCLUDED.quantidade,
          quantidade_minima = EXCLUDED.quantidade_minima
        RETURNING id, nome, unidade_medida, quantidade, quantidade_minima
        """,
        (row, index) -> estoque(row),
        UUID.randomUUID(),
        input.nome(),
        input.unidadeMedida(),
        input.quantidade(),
        input.quantidadeMinima());
    return Optional.ofNullable(criado);
  }

  public List<ReceitaItem> buscarReceita(UUID produtoId) {
    return jdbc.query("""
        SELECT
          ri.produto_id,
          ri.ingrediente_id,
          ri.quantidade_usada,
          i.nome,
          i.unidade_medida
        FROM estoque.receita_itens ri
        JOIN estoque.ingredientes i ON i.id = ri.ingrediente_id
        WHERE ri.produto_id = ?
        ORDER BY i.nome
        """,
        (row, index) -> new ReceitaItem(
            row.getObject("produto_id", UUID.class),
            row.getObject("ingrediente_id", UUID.class),
            row.getString("nome"),
            row.getString("unidade_medida"),
            row.getBigDecimal("quantidade_usada")),
        produtoId);
  }

  @Transactional
  public BaixaPedidoResponse baixar(UUID pedidoId, List<ItemReceita> itens) {
    Map<UUID, Consumo> consumos = new LinkedHashMap<>();

    for (ItemReceita item : itens) {
      List<Consumo> receita = jdbc.query("""
          SELECT
            i.id,
            i.nome,
            i.unidade_medida,
            i.quantidade,
            i.quantidade_minima,
            ri.quantidade_usada
          FROM estoque.receita_itens ri
          JOIN estoque.ingredientes i ON i.id = ri.ingrediente_id
          WHERE ri.produto_id = ?
          FOR UPDATE OF i
          """,
          (row, index) -> consumo(row, item.quantidade()),
          item.produtoId());

      if (receita.isEmpty()) {
        throw new ApiException(HttpStatus.CONFLICT, "Produto " + item.produtoId() + " nao possui receita cadastrada.");
      }

      for (Consumo consumo : receita) {
        consumos.merge(consumo.ingredienteId(), consumo, Consumo::somar);
      }
    }

    List<Map<String, Object>> indisponiveis = consumos.values().stream()
        .filter(consumo -> consumo.estoqueAtual().compareTo(consumo.quantidade()) < 0)
        .map(consumo -> Map.<String, Object>of(
            "ingrediente", consumo.nome(),
            "disponivel", consumo.estoqueAtual(),
            "necessario", consumo.quantidade(),
            "unidadeMedida", consumo.unidadeMedida()))
        .toList();

    if (!indisponiveis.isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Estoque insuficiente para concluir o pedido.", indisponiveis);
    }

    for (Consumo consumo : consumos.values()) {
      jdbc.update("""
          UPDATE estoque.ingredientes
          SET quantidade = quantidade - ?
          WHERE id = ?
          """, consumo.quantidade(), consumo.ingredienteId());
    }

    List<ItemConsumido> consumidos = consumos.values().stream()
        .map(consumo -> new ItemConsumido(
            consumo.ingredienteId(),
            consumo.nome(),
            consumo.quantidade(),
            consumo.unidadeMedida(),
            consumo.estoqueAtual().subtract(consumo.quantidade()),
            consumo.estoqueAtual().subtract(consumo.quantidade()).compareTo(consumo.quantidadeMinima()) <= 0))
        .toList();
    return new BaixaPedidoResponse(pedidoId, consumidos);
  }

  private Estoque estoque(ResultSet row) throws SQLException {
    BigDecimal quantidade = row.getBigDecimal("quantidade");
    BigDecimal minima = row.getBigDecimal("quantidade_minima");
    Ingrediente ingrediente = new Ingrediente(
        row.getObject("id", UUID.class),
        row.getString("nome"),
        row.getString("unidade_medida"));
    return new Estoque(
        ingrediente.id(),
        ingrediente,
        quantidade,
        minima,
        quantidade.compareTo(minima) <= 0);
  }

  private Consumo consumo(ResultSet row, int quantidadeProduto) throws SQLException {
    BigDecimal quantidadeUsada = row.getBigDecimal("quantidade_usada")
        .multiply(BigDecimal.valueOf(quantidadeProduto));
    return new Consumo(
        row.getObject("id", UUID.class),
        row.getString("nome"),
        row.getString("unidade_medida"),
        row.getBigDecimal("quantidade"),
        row.getBigDecimal("quantidade_minima"),
        quantidadeUsada);
  }

  public record ItemReceita(UUID produtoId, int quantidade) {
  }

  private record Consumo(
      UUID ingredienteId,
      String nome,
      String unidadeMedida,
      BigDecimal estoqueAtual,
      BigDecimal quantidadeMinima,
      BigDecimal quantidade
  ) {
    private Consumo somar(Consumo outro) {
      return new Consumo(
          ingredienteId,
          nome,
          unidadeMedida,
          estoqueAtual,
          quantidadeMinima,
          quantidade.add(outro.quantidade()));
    }
  }
}
