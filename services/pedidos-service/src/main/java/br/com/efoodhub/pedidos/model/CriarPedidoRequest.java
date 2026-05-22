package br.com.efoodhub.pedidos.model;

import java.util.List;
import java.util.UUID;

public record CriarPedidoRequest(
    Cliente cliente,
    UUID clienteId,
    List<ItemPedidoEntrada> itens,
    String observacoes
) {
  public record ItemPedidoEntrada(UUID produtoId, Integer quantidade) {
  }
}
