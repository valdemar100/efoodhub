# estoque-service

**Atores:** Produtor, Gerente

## Responsabilidades

- Cadastro de ingredientes e quantidades
- Receitas por produto (ex.: pizza → 1 queijo, 2 tomates, 3 farinha)
- Baixa automática via **REST** quando `pedidos-service` chama `POST /estoque/baixa-pedido`
- Reposição manual de estoque (interface do produtor)
- Alerta de estoque baixo para relatórios

## API REST exposta (porta 8082)

| Método | Rota | Descrição |
|--------|------|-----------|
| `GET` | `/ingredientes` | Listar estoque (`?baixo=true` para relatório) |
| `POST` | `/ingredientes` | Reposição manual (produtor) |
| `POST` | `/estoque/baixa-pedido` | Chamado pelo `pedidos-service` ao concluir pedido |

Contrato do body: `shared/contracts/baixa-pedido.json`

## Chamadas REST recebidas

- `pedidos-service` → `POST /estoque/baixa-pedido`
- `relatorio-service` → `GET /ingredientes?baixo=true`
