package br.com.efoodhub.estoque.model;

import java.util.List;
import java.util.UUID;

public record BaixaPedidoRequest(
    UUID pedidoId,
    UUID produtoId,
    Integer quantidade,
    List<ItemBaixa> itens
) {
  public record ItemBaixa(UUID produtoId, Integer quantidade) {
  }
}
