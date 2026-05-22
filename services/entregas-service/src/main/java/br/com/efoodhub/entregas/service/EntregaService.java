package br.com.efoodhub.entregas.service;

import br.com.efoodhub.entregas.model.AtualizarStatusEntregaRequest;
import br.com.efoodhub.entregas.model.CriarEntregaRequest;
import br.com.efoodhub.entregas.model.Entrega;
import br.com.efoodhub.entregas.repository.EntregaRepository;
import br.com.efoodhub.entregas.support.ApiException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class EntregaService {
  private static final Set<String> STATUS = Set.of("PREPARANDO", "SAIU_PARA_ENTREGA", "ENTREGUE");

  private final EntregaRepository repository;

  public EntregaService(EntregaRepository repository) {
    this.repository = repository;
  }

  public Entrega registrarEntrega(CriarEntregaRequest input) {
    if (input == null || input.pedidoId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "pedidoId e obrigatorio.");
    }

    return repository.salvar(input);
  }

  public Entrega buscarPorPedido(UUID pedidoId) {
    return repository.buscarPorPedido(pedidoId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Entrega nao encontrada."));
  }

  public List<Entrega> listar(String status) {
    String normalizado = normalizar(status);

    if (normalizado != null && !STATUS.contains(normalizado)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Status de entrega invalido.");
    }

    return repository.listar(normalizado);
  }

  public Entrega atualizarStatus(UUID id, AtualizarStatusEntregaRequest input) {
    String status = input == null ? null : normalizar(input.status());

    if (status == null || !STATUS.contains(status)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Use PREPARANDO, SAIU_PARA_ENTREGA ou ENTREGUE.");
    }

    return repository.atualizarStatus(id, status)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Entrega nao encontrada."));
  }

  public boolean saudavel() {
    return repository.saudavel();
  }

  private String normalizar(String status) {
    return status == null || status.isBlank() ? null : status.trim().toUpperCase();
  }
}
