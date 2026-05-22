package br.com.efoodhub.entregas.controller;

import br.com.efoodhub.entregas.model.AtualizarStatusEntregaRequest;
import br.com.efoodhub.entregas.model.CriarEntregaRequest;
import br.com.efoodhub.entregas.model.Entrega;
import br.com.efoodhub.entregas.service.EntregaService;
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
public class EntregaController {
  private final EntregaService service;

  public EntregaController(EntregaService service) {
    this.service = service;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    service.saudavel();
    return Map.of("servico", "entregas-service", "status", "ok");
  }

  @PostMapping("/entregas")
  @ResponseStatus(HttpStatus.CREATED)
  public Entrega criar(@RequestBody CriarEntregaRequest request) {
    return service.registrarEntrega(request);
  }

  @GetMapping("/entregas")
  public List<Entrega> listar(@RequestParam(required = false) String status) {
    return service.listar(status);
  }

  @GetMapping("/entregas/{pedidoId}")
  public Entrega consultarPorPedido(@PathVariable UUID pedidoId) {
    return service.buscarPorPedido(pedidoId);
  }

  @PatchMapping("/entregas/{id}/status")
  public Entrega atualizarStatus(@PathVariable UUID id, @RequestBody AtualizarStatusEntregaRequest request) {
    return service.atualizarStatus(id, request);
  }
}
