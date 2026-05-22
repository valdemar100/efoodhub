# EFOODHUB

Prototipo corporativo em Java com Spring Boot para pedidos, producao, estoque, entregas e relatorios. A versao atual usa quatro microservicos REST, API Gateway, interfaces web por perfil e PostgreSQL.

## Arquitetura atual

| Componente | Porta | Responsabilidade |
| --- | --- | --- |
| `api-gateway` | `8080` | Interface web por perfil e proxy REST para o frontend |
| `pedidos-service` | `8081` | Produtos, pedidos, itens e fila de producao |
| `estoque-service` | `8082` | Ingredientes, receitas, reposicao e baixa automatica |
| `relatorio-service` | `8083` | Relatorio diario agregado via REST |
| `entregas-service` | `8084` | Entregas e mudanca de status |
| `postgres` | `5432` | Schemas `pedidos`, `estoque`, `relatorio` e `entregas` |

O frontend chama o gateway. O gateway chama os servicos. O `pedidos-service` chama `estoque-service` ao concluir a producao e cria a entrega no `entregas-service` quando um pedido e registrado. O `relatorio-service` le pedidos feitos e estoque baixo pelas APIs dos outros servicos.

Cada microservico Java explicita o padrao usado nos diagramas:

- `controller`: entrada REST;
- `service`: regra de negocio;
- `repository`: acesso ao PostgreSQL quando o dominio persiste dados;
- `model`: classes do dominio como `Pedido`, `ItemPedido`, `Ingrediente`, `Entrega` e `RelatorioDiario`.

## Rodar

```bash
docker compose up --build
```

Abra `http://localhost:8080`.

O build Java acontece dentro do Docker; nao e necessario ter Java ou Maven instalados na maquina para rodar por esse comando.

O login encaminha cada usuario somente para sua interface:

| Perfil | Usuario | Senha |
| --- | --- | --- |
| Cliente | `cliente` | `cliente123` |
| Atendente | `atendente` | `atendente123` |
| Produtor | `produtor` | `produtor123` |
| Gerente | `gerente` | `gerente123` |
| Entregador | `entregador` | `entregador123` |

O banco inicia com produtos, ingredientes e receitas de exemplo:

- Pizza de Calabresa
- Pizza Margherita
- Hamburguer Artesanal
- Refrigerante Lata

Se o volume PostgreSQL ja existir e voce quiser recriar os dados iniciais:

```bash
docker compose down -v
docker compose up --build
```

## Fluxo principal

1. Cliente ou atendente registra um pedido pela interface.
2. `pedidos-service` salva `Pedido` e `ItemPedido` no PostgreSQL.
3. `entregas-service` cria a entrega com status `PREPARANDO`.
4. Produtor conclui o pedido pela fila de producao.
5. `pedidos-service` chama `POST /estoque/baixa-pedido`.
6. `estoque-service` consulta as receitas, baixa ingredientes e bloqueia conclusao se faltar estoque.
7. Gerente gera o relatorio diario dos pedidos feitos.

## Endpoints principais

| Servico | Metodo e rota |
| --- | --- |
| Pedidos | `GET /produtos`, `POST /pedidos`, `GET /pedidos`, `PATCH /pedidos/{id}/concluir` |
| Estoque | `GET /ingredientes`, `POST /ingredientes`, `POST /estoque/baixa-pedido` |
| Relatorio | `GET /relatorios/diario?data=YYYY-MM-DD` |
| Entregas | `POST /entregas`, `GET /entregas`, `GET /entregas/{pedidoId}`, `PATCH /entregas/{id}/status` |

Mais detalhes de comunicacao: [`docs/COMUNICACAO-REST.md`](docs/COMUNICACAO-REST.md).
Mapeamento entre diagramas e codigo Java: [`docs/COBERTURA-DIAGRAMAS-JAVA.md`](docs/COBERTURA-DIAGRAMAS-JAVA.md).

## Melhoria futura

IA para recomendacoes, previsao de demanda e alertas de precos fica fora desta primeira implementacao e pode ser descrita como evolucao do produto.
