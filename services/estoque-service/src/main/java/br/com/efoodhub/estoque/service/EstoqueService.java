package br.com.efoodhub.estoque.service;

import br.com.efoodhub.estoque.model.BaixaPedidoRequest;
import br.com.efoodhub.estoque.model.BaixaPedidoResponse;
import br.com.efoodhub.estoque.model.EntradaEstoqueRequest;
import br.com.efoodhub.estoque.model.IngredienteEstoqueResponse;
import br.com.efoodhub.estoque.model.ReceitaItem;
import br.com.efoodhub.estoque.repository.EstoqueRepository;
import br.com.efoodhub.estoque.repository.EstoqueRepository.ItemReceita;
import br.com.efoodhub.estoque.support.ApiException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class EstoqueService {
  private final EstoqueRepository repository;

  public EstoqueService(EstoqueRepository repository) {
    this.repository = repository;
  }

  public List<IngredienteEstoqueResponse> consultarEstoque(boolean baixo) {
    return repository.listar(baixo).stream()
        .map(IngredienteEstoqueResponse::from)
        .toList();
  }

  public IngredienteEstoqueResponse registrarEntrada(EntradaEstoqueRequest input) {
    if (input == null || invalida(input.quantidade()) || input.quantidade().compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantidade precisa ser maior que zero.");
    }

    if (input.quantidadeMinima() != null && input.quantidadeMinima().compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantidadeMinima nao pode ser negativa.");
    }

    if (input.id() == null && (vazio(input.nome()) || vazio(input.unidadeMedida()) || input.quantidadeMinima() == null)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Novo ingrediente precisa de nome, unidadeMedida e quantidadeMinima.");
    }

    return repository.repor(input)
        .map(IngredienteEstoqueResponse::from)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ingrediente nao encontrado."));
  }

  public BaixaPedidoResponse baixarIngredientes(BaixaPedidoRequest input) {
    if (input == null || input.pedidoId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "pedidoId e obrigatorio.");
    }

    List<BaixaPedidoRequest.ItemBaixa> itens = input.itens();

    if ((itens == null || itens.isEmpty()) && input.produtoId() != null && input.quantidade() != null) {
      itens = List.of(new BaixaPedidoRequest.ItemBaixa(input.produtoId(), input.quantidade()));
    }

    if (itens == null || itens.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe produtoId/quantidade ou a lista itens.");
    }

    List<ItemReceita> receita = itens.stream()
        .map(item -> {
          int quantidade = item.quantidade() == null ? 0 : item.quantidade();

          if (item.produtoId() == null || quantidade < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Itens de baixa precisam de produtoId e quantidade positiva.");
          }

          return new ItemReceita(item.produtoId(), quantidade);
        })
        .toList();
    return repository.baixar(input.pedidoId(), receita);
  }

  public List<ReceitaItem> consultarReceita(UUID produtoId) {
    List<ReceitaItem> receita = repository.buscarReceita(produtoId);

    if (receita.isEmpty()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Receita nao encontrada.");
    }

    return receita;
  }

  public boolean saudavel() {
    return repository.saudavel();
  }

  private boolean vazio(String value) {
    return value == null || value.isBlank();
  }

  private boolean invalida(BigDecimal value) {
    return value == null;
  }
}
