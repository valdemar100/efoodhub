package br.com.efoodhub.relatorios.controller;

import br.com.efoodhub.relatorios.model.RelatorioDiario;
import br.com.efoodhub.relatorios.model.RelatorioDiario.HorarioPico;
import br.com.efoodhub.relatorios.model.RelatorioDiario.ProdutoVendido;
import br.com.efoodhub.relatorios.service.RelatorioService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RelatorioController {
  private final RelatorioService service;

  public RelatorioController(RelatorioService service) {
    this.service = service;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("servico", "relatorio-service", "status", "ok");
  }

  @GetMapping("/relatorios/diario")
  public RelatorioDiario gerarRelatorioDiario(@RequestParam(required = false) LocalDate data) {
    return service.gerarRelatorioPedidosDoDia(data);
  }

  @GetMapping("/relatorios/produtos-mais-vendidos")
  public List<ProdutoVendido> produtosMaisVendidos(@RequestParam(required = false) LocalDate data) {
    return service.produtosMaisVendidos(data);
  }

  @GetMapping("/relatorios/horario-pico")
  public List<HorarioPico> horarioPico(@RequestParam(required = false) LocalDate data) {
    return service.horarioPico(data);
  }
}
