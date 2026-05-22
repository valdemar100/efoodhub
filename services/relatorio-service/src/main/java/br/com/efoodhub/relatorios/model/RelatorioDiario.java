package br.com.efoodhub.relatorios.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RelatorioDiario(
    LocalDate data,
    int totalPedidos,
    BigDecimal faturamentoTotal,
    List<ProdutoVendido> produtosMaisVendidos,
    List<HorarioPico> horarioPico,
    List<IngredienteBaixo> estoqueBaixo
) {
  public record ProdutoVendido(String produto, int quantidade, BigDecimal faturamento) {
  }

  public record HorarioPico(String faixa, int totalPedidos) {
  }
}
