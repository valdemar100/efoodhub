package br.com.efoodhub.pedidos.service;

import br.com.efoodhub.pedidos.model.CriarPedidoRequest;
import br.com.efoodhub.pedidos.model.ItemPedido;
import br.com.efoodhub.pedidos.model.Pedido;
import br.com.efoodhub.pedidos.model.PedidoCriadoResponse;
import br.com.efoodhub.pedidos.model.Produto;
import br.com.efoodhub.pedidos.repository.PedidoRepository;
import br.com.efoodhub.pedidos.repository.PedidoRepository.ItemCadastro;
import br.com.efoodhub.pedidos.repository.PedidoRepository.PedidoCadastro;
import br.com.efoodhub.pedidos.support.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class PedidoService {
  private final PedidoRepository repository;
  private final RestClient estoqueClient;
  private final RestClient entregasClient;

  public PedidoService(
      PedidoRepository repository,
      @Value("${app.services.estoque}") String estoqueUrl,
      @Value("${app.services.entregas}") String entregasUrl
  ) {
    this.repository = repository;
    this.estoqueClient = RestClient.builder().baseUrl(estoqueUrl).build();
    this.entregasClient = RestClient.builder().baseUrl(entregasUrl).build();
  }

  public List<Produto> listarProdutos() {
    return repository.listarProdutos();
  }

  public PedidoCriadoResponse registrarPedido(CriarPedidoRequest request) {
    if (request == null || request.itens() == null || request.itens().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe ao menos um produto no pedido.");
    }

    List<UUID> produtoIds = request.itens().stream()
        .map(CriarPedidoRequest.ItemPedidoEntrada::produtoId)
        .distinct()
        .toList();
    Map<UUID, Produto> produtos = repository.buscarProdutos(produtoIds);
    List<ItemCadastro> itens = new ArrayList<>();
    List<UUID> ausentes = new ArrayList<>();

    for (CriarPedidoRequest.ItemPedidoEntrada entrada : request.itens()) {
      int quantidade = entrada.quantidade() == null ? 0 : entrada.quantidade();
      Produto produto = produtos.get(entrada.produtoId());

      if (entrada.produtoId() == null || quantidade < 1) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Cada item precisa de produtoId e quantidade positiva.");
      }

      if (produto == null) {
        ausentes.add(entrada.produtoId());
        continue;
      }

      BigDecimal subtotal = produto.preco().multiply(BigDecimal.valueOf(quantidade));
      itens.add(new ItemCadastro(produto.id(), quantidade, produto.preco(), subtotal));
    }

    if (!ausentes.isEmpty()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Produto nao encontrado.", ausentes);
    }

    BigDecimal valorTotal = itens.stream()
        .map(ItemCadastro::subtotal)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    Pedido pedido = repository.salvar(new PedidoCadastro(
        UUID.randomUUID(),
        numeroPedido(),
        request.cliente(),
        request.clienteId(),
        request.observacoes() == null ? "" : request.observacoes().trim(),
        itens,
        valorTotal));

    try {
      Map<String, Object> criarEntrega = new LinkedHashMap<>();
      criarEntrega.put("pedidoId", pedido.id());

      if (pedido.cliente() != null) {
        criarEntrega.put("clienteId", pedido.cliente().id());
        criarEntrega.put("enderecoEntrega", pedido.cliente().endereco());
      }

      Map<String, Object> entrega = entregasClient.post()
          .uri("/entregas")
          .body(criarEntrega)
          .retrieve()
          .body(new ParameterizedTypeReference<>() {
          });
      return new PedidoCriadoResponse(pedido, entrega, null);
    } catch (RestClientResponseException error) {
      return new PedidoCriadoResponse(
          pedido,
          null,
          "Pedido salvo, mas a entrega ainda nao foi criada: " + error.getStatusText());
    }
  }

  public Pedido buscarPedido(UUID id) {
    return repository.buscarPorId(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Pedido nao encontrado."));
  }

  public List<Pedido> listarPedidos(String status, LocalDate data, UUID clienteId) {
    return repository.listar(status == null ? null : status.toUpperCase(), data, clienteId);
  }

  public Map<String, Object> finalizarPedido(UUID id) {
    Pedido pedido = buscarPedido(id);

    if ("FEITO".equals(pedido.status())) {
      return Map.of("pedido", pedido, "estoque", Map.of("aviso", "O pedido ja estava concluido."));
    }

    if (!"PENDENTE".equals(pedido.status())) {
      throw new ApiException(HttpStatus.CONFLICT, "Somente pedidos pendentes podem ser concluidos.");
    }

    Map<String, Object> baixa = new LinkedHashMap<>();
    baixa.put("pedidoId", pedido.id());
    baixa.put("itens", pedido.itens().stream()
        .map(item -> Map.of("produtoId", item.produtoId(), "quantidade", item.quantidade()))
        .toList());

    Map<String, Object> estoque;
    try {
      estoque = estoqueClient.post()
          .uri("/estoque/baixa-pedido")
          .body(baixa)
          .retrieve()
          .body(new ParameterizedTypeReference<>() {
          });
    } catch (RestClientResponseException error) {
      throw new ApiException(HttpStatus.valueOf(error.getStatusCode().value()), "Estoque recusou a conclusao do pedido.");
    }

    Pedido atualizado = repository.marcarFeito(id)
        .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "O pedido foi alterado antes da conclusao."));
    return Map.of("pedido", atualizado, "estoque", estoque == null ? Map.of() : estoque);
  }

  public boolean saudavel() {
    return repository.saudavel();
  }

  private String numeroPedido() {
    String data = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
    return "PED-" + data + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
  }
}
