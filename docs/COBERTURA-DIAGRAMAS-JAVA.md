# Cobertura dos diagramas em Java

## Arquitetura

| Diagrama | Implementacao Java |
| --- | --- |
| Interfaces por perfil | `api-gateway/public` servido pelo API Gateway Java |
| Login e ligacao com interfaces | `api-gateway` com `AuthController` e `AuthService` |
| API Gateway | `api-gateway` na porta `8080` |
| Servico de pedidos | `services/pedidos-service` na porta `8081` |
| Servico de estoque | `services/estoque-service` na porta `8082` |
| Servico de relatorios | `services/relatorio-service` na porta `8083` |
| Servico de entregas | `services/entregas-service` na porta `8084` |
| PostgreSQL | schemas `pedidos`, `estoque`, `relatorio` e `entregas` |

## Classes do dominio

| Classe do diagrama | Codigo Java |
| --- | --- |
| `Cliente` | `services/pedidos-service/.../model/Cliente.java` |
| `Produto` | `services/pedidos-service/.../model/Produto.java` |
| `Pedido` | `services/pedidos-service/.../model/Pedido.java` |
| `ItemPedido` | `services/pedidos-service/.../model/ItemPedido.java` |
| `Ingrediente` | `services/estoque-service/.../model/Ingrediente.java` |
| `ReceitaItem` | `services/estoque-service/.../model/ReceitaItem.java` |
| `Estoque` | `services/estoque-service/.../model/Estoque.java` |
| `Entrega` | `services/entregas-service/.../model/Entrega.java` |
| `RelatorioDiario` | `services/relatorio-service/.../model/RelatorioDiario.java` |

## MVC e camadas

| Camada do diagrama | Exemplos Java |
| --- | --- |
| Controller | `PedidoController`, `EstoqueController`, `EntregaController`, `RelatorioController` |
| Service | `PedidoService`, `EstoqueService`, `EntregaService`, `RelatorioService` |
| Repository | `PedidoRepository`, `EstoqueRepository`, `EntregaRepository` |
| View | interfaces HTML/CSS/JS servidas pelo gateway |

## Fluxos de sequencia

### Pedido

1. Cliente ou atendente envia `POST /api/pedidos`.
2. `PedidoController` chama `PedidoService`.
3. `PedidoService` usa `PedidoRepository` para salvar `Cliente`, `Pedido` e `ItemPedido`.
4. `PedidoService` chama o microservico de entregas para criar `Entrega`.

### Estoque

1. Produtor clica em pedido feito.
2. Gateway envia `PATCH /api/pedidos/{id}/concluir`.
3. `PedidoService` envia `POST /estoque/baixa-pedido`.
4. `EstoqueService` usa `ReceitaItem` para baixar os ingredientes.
5. O pedido muda de `PENDENTE` para `FEITO`.

### Relatorio diario

1. Gerente solicita `GET /api/relatorios/diario?data=YYYY-MM-DD`.
2. `RelatorioService` consulta pedidos feitos do dia e estoque baixo via REST.
3. `RelatorioDiario` retorna total de pedidos, faturamento, produtos mais vendidos, horario de pico e estoque baixo.

### Entrega

1. Pedido registrado cria a entrega com status `PREPARANDO`.
2. Entregador consulta entregas.
3. Entregador atualiza o status por `PATCH /api/entregas/{id}/status`.

## Escopo futuro

IA para recomendacoes, previsao de demanda e alertas de precos continua fora da primeira implementacao.
