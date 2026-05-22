# Comunicacao REST do EFOODHUB

Todos os componentes se comunicam por HTTP/JSON nesta versao.

## Portas

| Componente | Porta |
| --- | --- |
| API Gateway e frontend | `8080` |
| `pedidos-service` | `8081` |
| `estoque-service` | `8082` |
| `relatorio-service` | `8083` |
| `entregas-service` | `8084` |

No Docker Compose, os servicos usam o nome do container como host, por exemplo `http://estoque-service:8082`.

## Gateway

O navegador chama apenas o gateway:

| Rota do gateway | Destino |
| --- | --- |
| `/api/produtos` e `/api/pedidos` | `pedidos-service` |
| `/api/ingredientes`, `/api/estoque` e `/api/receitas` | `estoque-service` |
| `/api/relatorios` | `relatorio-service` |
| `/api/entregas` | `entregas-service` |

## Fluxos

### Criar pedido

```http
POST /api/pedidos
Content-Type: application/json

{
  "cliente": {
    "nome": "Ana",
    "telefone": "11999999999",
    "endereco": "Rua A, 10"
  },
  "itens": [
    {
      "produtoId": "10000000-0000-4000-8000-000000000001",
      "quantidade": 1
    }
  ],
  "observacoes": "Sem cebola"
}
```

O servico de pedidos calcula os valores usando o catalogo salvo no PostgreSQL e chama `POST /entregas`.

### Concluir producao

```http
PATCH /api/pedidos/{pedidoId}/concluir
```

O `pedidos-service` chama o estoque:

```http
POST /estoque/baixa-pedido
Content-Type: application/json

{
  "pedidoId": "uuid",
  "itens": [
    {
      "produtoId": "uuid",
      "quantidade": 2
    }
  ]
}
```

O `estoque-service` consulta `ReceitaItem`, bloqueia os ingredientes da receita durante a baixa e retorna erro `409` se o saldo for insuficiente.

### Gerar relatorio

```http
GET /api/relatorios/diario?data=YYYY-MM-DD
```

O `relatorio-service` consulta:

- `GET /pedidos?data=...&status=FEITO`
- `GET /ingredientes?baixo=true`

Ele retorna total de pedidos, faturamento, produtos mais vendidos, horario de pico e estoque baixo.

### Atualizar entrega

```http
PATCH /api/entregas/{entregaId}/status
Content-Type: application/json

{
  "status": "SAIU_PARA_ENTREGA"
}
```
