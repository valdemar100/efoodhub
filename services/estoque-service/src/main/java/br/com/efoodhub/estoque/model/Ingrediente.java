package br.com.efoodhub.estoque.model;

import java.util.UUID;

public record Ingrediente(UUID id, String nome, String unidadeMedida) {
}
