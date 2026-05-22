# Contratos REST (shared)

Definições de payloads JSON usados nas chamadas **serviço → serviço**.

Cada microserviço expõe sua própria API; aqui ficam apenas os DTOs que **dois ou mais serviços** precisam alinhar.

| Arquivo | Uso |
|---------|-----|
| `baixa-pedido.json` | `pedidos-service` → `estoque-service` |
| `criar-entrega.json` | `pedidos-service` → `entregas-service` |

Na implementação, copie ou importe estes modelos na camada `domain/` de cada serviço.
