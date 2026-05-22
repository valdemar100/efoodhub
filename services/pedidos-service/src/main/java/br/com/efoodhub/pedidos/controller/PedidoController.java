package br.com.efoodhub.pedidos.controller;

import br.com.efoodhub.pedidos.model.CriarPedidoRequest;
import br.com.efoodhub.pedidos.model.Pedido;
import br.com.efoodhub.pedidos.model.PedidoCriadoResponse;
import br.com.efoodhub.pedidos.model.Produto;
import br.com.efoodhub.pedidos.service.PedidoService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PedidoController {
  private final PedidoService service;

  public PedidoController(PedidoService service) {
    this.service = service;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    service.saudavel();
    return Map.of("servico", "pedidos-service", "status", "ok");
  }

  @GetMapping("/produtos")
  public List<Produto> produtos() {
    return service.listarProdutos();
  }

  @PostMapping("/pedidos")
  @ResponseStatus(HttpStatus.CREATED)
  public PedidoCriadoResponse criarPedido(@RequestBody CriarPedidoRequest request) {
    return service.registrarPedido(request);
  }

  @GetMapping("/pedidos")
  public List<Pedido> consultarPedidos(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) LocalDate data,
      @RequestParam(required = false) UUID clienteId
  ) {
    return service.listarPedidos(status, data, clienteId);
  }

  @GetMapping("/pedidos/{id}")
  public Pedido consultarPedido(@PathVariable UUID id) {
    return service.buscarPedido(id);
  }

  @PatchMapping("/pedidos/{id}/concluir")
  public Map<String, Object> finalizarPedido(@PathVariable UUID id) {
    return service.finalizarPedido(id);
  }
}
