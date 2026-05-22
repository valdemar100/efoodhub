package br.com.efoodhub.estoque.model;

import java.math.BigDecimal;
import java.util.UUID;

public record Estoque(
    UUID id,
    Ingrediente ingrediente,
    BigDecimal quantidade,
    BigDecimal quantidadeMinima,
    boolean baixo
) {
}
