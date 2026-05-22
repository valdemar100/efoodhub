package br.com.efoodhub.estoque.controller;

import br.com.efoodhub.estoque.model.BaixaPedidoRequest;
import br.com.efoodhub.estoque.model.BaixaPedidoResponse;
import br.com.efoodhub.estoque.model.EntradaEstoqueRequest;
import br.com.efoodhub.estoque.model.IngredienteEstoqueResponse;
import br.com.efoodhub.estoque.model.ReceitaItem;
import br.com.efoodhub.estoque.service.EstoqueService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EstoqueController {
  private final EstoqueService service;

  public EstoqueController(EstoqueService service) {
    this.service = service;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    service.saudavel();
    return Map.of("servico", "estoque-service", "status", "ok");
  }

  @GetMapping("/ingredientes")
  public List<IngredienteEstoqueResponse> consultarEstoque(@RequestParam(defaultValue = "false") boolean baixo) {
    return service.consultarEstoque(baixo);
  }

  @PostMapping("/ingredientes")
  @ResponseStatus(HttpStatus.CREATED)
  public IngredienteEstoqueResponse adicionarItemEstoque(@RequestBody EntradaEstoqueRequest input) {
    return service.registrarEntrada(input);
  }

  @PostMapping("/estoque/baixa-pedido")
  public BaixaPedidoResponse baixarPedido(@RequestBody BaixaPedidoRequest input) {
    return service.baixarIngredientes(input);
  }

  @GetMapping("/receitas/{produtoId}")
  public List<ReceitaItem> receita(@PathVariable UUID produtoId) {
    return service.consultarReceita(produtoId);
  }
}
