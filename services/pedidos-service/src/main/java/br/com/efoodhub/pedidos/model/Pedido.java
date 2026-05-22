package br.com.efoodhub.pedidos.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record Pedido(
    UUID id,
    String numeroPedido,
    OffsetDateTime dataHora,
    String status,
    String observacoes,
    BigDecimal valorTotal,
    Cliente cliente,
    List<ItemPedido> itens
) {
}
