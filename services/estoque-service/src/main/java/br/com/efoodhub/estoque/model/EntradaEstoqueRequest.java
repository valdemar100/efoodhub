package br.com.efoodhub.estoque.model;

import java.math.BigDecimal;
import java.util.UUID;

public record EntradaEstoqueRequest(
    UUID id,
    String nome,
    String unidadeMedida,
    BigDecimal quantidade,
    BigDecimal quantidadeMinima
) {
}
