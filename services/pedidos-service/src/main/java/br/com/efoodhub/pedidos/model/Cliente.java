package br.com.efoodhub.pedidos.model;

import java.util.UUID;

public record Cliente(UUID id, String nome, String telefone, String endereco) {
}
