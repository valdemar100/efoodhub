package br.com.efoodhub.entregas.model;

import java.util.UUID;

public record CriarEntregaRequest(UUID pedidoId, UUID clienteId, String enderecoEntrega) {
}
