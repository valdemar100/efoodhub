package br.com.efoodhub.estoque.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ReceitaItem(
    UUID produtoId,
    UUID ingredienteId,
    String ingrediente,
    String unidadeMedida,
    BigDecimal quantidadeUsada
) {
}
