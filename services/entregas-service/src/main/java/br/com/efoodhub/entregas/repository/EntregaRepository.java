package br.com.efoodhub.entregas.repository;

import br.com.efoodhub.entregas.model.CriarEntregaRequest;
import br.com.efoodhub.entregas.model.Entrega;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class EntregaRepository {
  private final JdbcTemplate jdbc;

  public EntregaRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public boolean saudavel() {
    return jdbc.queryForObject("SELECT 1", Integer.class) == 1;
  }

  public Entrega salvar(CriarEntregaRequest input) {
    return jdbc.queryForObject("""
        INSERT INTO entregas.entregas (
          id,
          pedido_id,
          cliente_id,
          status,
          endereco_entrega
        )
        VALUES (?, ?, ?, 'PREPARANDO', ?)
        ON CONFLICT (pedido_id) DO UPDATE SET
          cliente_id = COALESCE(EXCLUDED.cliente_id, entregas.entregas.cliente_id),
          endereco_entrega = COALESCE(EXCLUDED.endereco_entrega, entregas.entregas.endereco_entrega)
        RETURNING *
        """,
        (row, index) -> entrega(row),
        UUID.randomUUID(),
        input.pedidoId(),
        input.clienteId(),
        brancoComoNulo(input.enderecoEntrega()));
  }

  public Optional<Entrega> buscarPorPedido(UUID pedidoId) {
    return jdbc.query("""
        SELECT *
        FROM entregas.entregas
        WHERE pedido_id = ?
        """, (row, index) -> entrega(row), pedidoId).stream().findFirst();
  }

  public List<Entrega> listar(String status) {
    if (status == null || status.isBlank()) {
      return jdbc.query("""
          SELECT *
          FROM entregas.entregas
          ORDER BY criado_em DESC
          """, (row, index) -> entrega(row));
    }

    return jdbc.query("""
        SELECT *
        FROM entregas.entregas
        WHERE status = ?
        ORDER BY criado_em DESC
        """, (row, index) -> entrega(row), status);
  }

  public Optional<Entrega> atualizarStatus(UUID id, String status) {
    return jdbc.query("""
        UPDATE entregas.entregas
        SET
          status = ?,
          data_hora_entrega = CASE
            WHEN ? = 'ENTREGUE' THEN COALESCE(data_hora_entrega, now())
            ELSE data_hora_entrega
          END,
          atualizado_em = now()
        WHERE id = ?
        RETURNING *
        """,
        (row, index) -> entrega(row),
        status,
        status,
        id).stream().findFirst();
  }

  private Entrega entrega(ResultSet row) throws SQLException {
    return new Entrega(
        row.getObject("id", UUID.class),
        row.getObject("pedido_id", UUID.class),
        row.getObject("cliente_id", UUID.class),
        row.getString("status"),
        row.getString("endereco_entrega"),
        row.getObject("data_hora_entrega", OffsetDateTime.class),
        row.getObject("criado_em", OffsetDateTime.class),
        row.getObject("atualizado_em", OffsetDateTime.class));
  }

  private String brancoComoNulo(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}
