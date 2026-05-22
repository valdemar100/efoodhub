package br.com.efoodhub.relatorios.service;

import br.com.efoodhub.relatorios.model.IngredienteBaixo;
import br.com.efoodhub.relatorios.model.PedidoResumo;
import br.com.efoodhub.relatorios.model.RelatorioDiario;
import br.com.efoodhub.relatorios.model.RelatorioDiario.HorarioPico;
import br.com.efoodhub.relatorios.model.RelatorioDiario.ProdutoVendido;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class RelatorioService {
  private final RestClient pedidosClient;
  private final RestClient estoqueClient;

  public RelatorioService(
      @Value("${app.services.pedidos}") String pedidosUrl,
      @Value("${app.services.estoque}") String estoqueUrl
  ) {
    this.pedidosClient = RestClient.builder().baseUrl(pedidosUrl).build();
    this.estoqueClient = RestClient.builder().baseUrl(estoqueUrl).build();
  }

  public RelatorioDiario gerarRelatorioPedidosDoDia(LocalDate data) {
    LocalDate dia = data == null ? LocalDate.now() : data;
    List<PedidoResumo> pedidos = pedidosFeitos(dia);
    List<IngredienteBaixo> estoqueBaixo = estoqueClient.get()
        .uri("/ingredientes?baixo=true")
        .retrieve()
        .body(new ParameterizedTypeReference<>() {
        });

    return new RelatorioDiario(
        dia,
        pedidos.size(),
        calcularFaturamentoDiario(pedidos),
        produtosMaisVendidos(pedidos),
        horarioPico(pedidos),
        estoqueBaixo == null ? List.of() : estoqueBaixo);
  }

  public BigDecimal calcularFaturamentoDiario(List<PedidoResumo> pedidos) {
    return pedidos.stream()
        .map(PedidoResumo::valorTotal)
        .filter(valor -> valor != null)
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .setScale(2, RoundingMode.HALF_UP);
  }

  public List<ProdutoVendido> produtosMaisVendidos(LocalDate data) {
    return produtosMaisVendidos(pedidosFeitos(data == null ? LocalDate.now() : data));
  }

  public List<HorarioPico> horarioPico(LocalDate data) {
    return horarioPico(pedidosFeitos(data == null ? LocalDate.now() : data));
  }

  private List<PedidoResumo> pedidosFeitos(LocalDate dia) {
    List<PedidoResumo> pedidos = pedidosClient.get()
        .uri(uri -> uri.path("/pedidos")
            .queryParam("data", dia)
            .queryParam("status", "FEITO")
            .build())
        .retrieve()
        .body(new ParameterizedTypeReference<>() {
        });
    return pedidos == null ? List.of() : pedidos;
  }

  private List<ProdutoVendido> produtosMaisVendidos(List<PedidoResumo> pedidos) {
    Map<String, VendaProduto> vendas = new LinkedHashMap<>();

    for (PedidoResumo pedido : pedidos) {
      if (pedido.itens() == null) {
        continue;
      }

      for (PedidoResumo.ItemPedidoResumo item : pedido.itens()) {
        vendas.merge(
            item.produto(),
            new VendaProduto(item.quantidade(), valor(item.subtotal())),
            VendaProduto::somar);
      }
    }

    return vendas.entrySet().stream()
        .map(entry -> new ProdutoVendido(entry.getKey(), entry.getValue().quantidade(), entry.getValue().faturamento()))
        .sorted(Comparator.comparing(ProdutoVendido::quantidade).reversed())
        .toList();
  }

  private List<HorarioPico> horarioPico(List<PedidoResumo> pedidos) {
    Map<Integer, Integer> quantidades = new LinkedHashMap<>();

    for (PedidoResumo pedido : pedidos) {
      if (pedido.dataHora() == null) {
        continue;
      }

      int hora = pedido.dataHora().atZoneSameInstant(ZoneId.systemDefault()).getHour();
      quantidades.merge(hora, 1, Integer::sum);
    }

    List<HorarioPico> faixas = new ArrayList<>();
    quantidades.forEach((hora, total) -> faixas.add(new HorarioPico("%02d:00".formatted(hora), total)));
    return faixas.stream()
        .sorted(Comparator.comparing(HorarioPico::totalPedidos).reversed())
        .toList();
  }

  private BigDecimal valor(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private record VendaProduto(int quantidade, BigDecimal faturamento) {
    private VendaProduto somar(VendaProduto outra) {
      return new VendaProduto(quantidade + outra.quantidade(), faturamento.add(outra.faturamento()));
    }
  }
}
