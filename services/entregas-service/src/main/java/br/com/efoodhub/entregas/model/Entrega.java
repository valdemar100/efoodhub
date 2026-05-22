package br.com.efoodhub.entregas.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Entrega(
    UUID id,
    UUID pedidoId,
    UUID clienteId,
    String status,
    String enderecoEntrega,
    OffsetDateTime dataHoraEntrega,
    OffsetDateTime criadoEm,
    OffsetDateTime atualizadoEm
) {
}
