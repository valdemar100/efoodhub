package br.com.efoodhub.relatorios.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PedidoResumo(
    UUID id,
    String numeroPedido,
    OffsetDateTime dataHora,
    String status,
    BigDecimal valorTotal,
    List<ItemPedidoResumo> itens
) {
  public record ItemPedidoResumo(UUID produtoId, String produto, int quantidade, BigDecimal subtotal) {
  }
}
