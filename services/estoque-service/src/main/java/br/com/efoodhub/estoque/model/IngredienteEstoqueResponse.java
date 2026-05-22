package br.com.efoodhub.estoque.model;

import java.math.BigDecimal;
import java.util.UUID;

public record IngredienteEstoqueResponse(
    UUID id,
    String nome,
    String unidadeMedida,
    BigDecimal quantidade,
    BigDecimal quantidadeMinima,
    boolean baixo
) {
  public static IngredienteEstoqueResponse from(Estoque estoque) {
    return new IngredienteEstoqueResponse(
        estoque.id(),
        estoque.ingrediente().nome(),
        estoque.ingrediente().unidadeMedida(),
        estoque.quantidade(),
        estoque.quantidadeMinima(),
        estoque.baixo());
  }
}
