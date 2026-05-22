# API Gateway

Ponto de entrada único para o front-end e integrações externas.

- Proxy REST para os microserviços em `services/` (ex.: `/api/pedidos/*` → `pedidos-service:8081`)
- Comunicação **somente HTTP/JSON** — sem filas nem brokers
- Autenticação e autorização por perfil (cliente, atendente, produtor, gerente)
- Rate limiting e CORS (quando em produção)
