package br.com.efoodhub.estoque.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BaixaPedidoResponse(UUID pedidoId, List<ItemConsumido> itensConsumidos) {
  public record ItemConsumido(
      UUID ingredienteId,
      String ingrediente,
      BigDecimal quantidade,
      String unidadeMedida,
      BigDecimal saldo,
      boolean estoqueBaixo
  ) {
  }
}
