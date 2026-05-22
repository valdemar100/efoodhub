package br.com.efoodhub.gateway.proxy;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ServiceRouter {
  private final String pedidosUrl;
  private final String estoqueUrl;
  private final String relatoriosUrl;
  private final String entregasUrl;

  public ServiceRouter(
      @Value("${app.services.pedidos}") String pedidosUrl,
      @Value("${app.services.estoque}") String estoqueUrl,
      @Value("${app.services.relatorios}") String relatoriosUrl,
      @Value("${app.services.entregas}") String entregasUrl
  ) {
    this.pedidosUrl = pedidosUrl;
    this.estoqueUrl = estoqueUrl;
    this.relatoriosUrl = relatoriosUrl;
    this.entregasUrl = entregasUrl;
  }

  public String target(String apiPath) {
    if (apiPath.startsWith("/api/pedidos") || apiPath.startsWith("/api/produtos")) {
      return pedidosUrl;
    }

    if (apiPath.startsWith("/api/ingredientes")
        || apiPath.startsWith("/api/estoque")
        || apiPath.startsWith("/api/receitas")) {
      return estoqueUrl;
    }

    if (apiPath.startsWith("/api/relatorios")) {
      return relatoriosUrl;
    }

    if (apiPath.startsWith("/api/entregas")) {
      return entregasUrl;
    }

    return null;
  }
}
