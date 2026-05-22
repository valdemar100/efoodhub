package br.com.efoodhub.pedidos.model;

import java.util.Map;

public record PedidoCriadoResponse(Pedido pedido, Map<String, Object> entrega, String aviso) {
}
