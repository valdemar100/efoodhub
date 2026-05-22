package br.com.efoodhub.pedidos.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemPedido(
    UUID id,
    UUID produtoId,
    String produto,
    int quantidade,
    BigDecimal precoUnitario,
    BigDecimal subtotal
) {
}
