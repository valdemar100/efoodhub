# relatorio-service

**Atores:** Gerente

## Responsabilidades

- Relatórios diários: total de vendas, faturamento
- Produtos mais vendidos
- Horário de pico
- Estoque baixo via **REST** no `estoque-service` (sem acesso direto ao banco de outro serviço)

## API REST exposta (porta 8083)

| Método | Rota | Descrição |
|--------|------|-----------|
| `GET` | `/relatorios/diario?data=YYYY-MM-DD` | Vendas, faturamento, pico, estoque baixo |
| `GET` | `/relatorios/produtos-mais-vendidos` | Ranking de produtos |
| `GET` | `/relatorios/horario-pico` | Faixas de maior movimento |

## Chamadas REST para outros serviços

| Dado | Chama | Endpoint |
|------|-------|----------|
| Vendas / pico | `pedidos-service` | `GET /pedidos?data=...` |
| Estoque baixo | `estoque-service` | `GET /ingredientes?baixo=true` |

Env: `PEDIDOS_SERVICE_URL`, `ESTOQUE_SERVICE_URL`
