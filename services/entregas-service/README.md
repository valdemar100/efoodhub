# entregas-service

**Atores:** Cliente, Atendente

## Responsabilidades

- Vincular entrega ao pedido
- Status: preparando, saiu para entrega, entregue
- Acompanhamento em tempo real para o cliente

## API REST exposta (porta 8084)

| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/entregas` | Criar entrega (chamado pelo `pedidos-service`) |
| `GET` | `/entregas/{pedidoId}` | Status para o cliente |
| `PATCH` | `/entregas/{id}/status` | Atualizar etapa da entrega |

Contrato: `shared/contracts/criar-entrega.json`

## Chamadas REST recebidas

- `pedidos-service` → `POST /entregas` ao criar pedido
