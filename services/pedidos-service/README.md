# pedidos-service

**Atores:** Atendente, Produtor, Cliente

## Responsabilidades

- Registrar pedidos (produto, quantidade, observações)
- Número do pedido, horário, status: `PENDENTE` → `FEITO`
- Fila de produção para o produtor
- Ao concluir pedido, chama **REST** o `estoque-service` e o `entregas-service`

## API REST exposta (porta 8081)

| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/pedidos` | Atendente cria pedido |
| `GET` | `/pedidos` | Listar (query: `status`, `data`, `clienteId`) |
| `GET` | `/pedidos/{id}` | Detalhe do pedido |
| `PATCH` | `/pedidos/{id}/concluir` | Produtor marca como `FEITO` |

## Chamadas REST para outros serviços

| Quando | Chama | Endpoint |
|--------|-------|----------|
| Pedido criado | `entregas-service` | `POST /entregas` |
| Pedido concluído | `estoque-service` | `POST /estoque/baixa-pedido` |

Cliente HTTP: `src/infrastructure/http/`  
Env: `ESTOQUE_SERVICE_URL`, `ENTREGAS_SERVICE_URL`

## Banco

Schema próprio ou schema `pedidos` no PostgreSQL compartilhado (definir na implementação).
