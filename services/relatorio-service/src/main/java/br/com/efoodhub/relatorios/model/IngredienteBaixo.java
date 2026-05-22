package br.com.efoodhub.relatorios.model;

import java.math.BigDecimal;
import java.util.UUID;

public record IngredienteBaixo(
    UUID id,
    String nome,
    String unidadeMedida,
    BigDecimal quantidade,
    BigDecimal quantidadeMinima,
    boolean baixo
) {
}
