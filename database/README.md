# Database (PostgreSQL)

- `init/` — scripts executados na primeira subida do container
- `migrations/` — evolução do schema por serviço ou schema único documentado

Cada microserviço pode usar **schema separado** no mesmo PostgreSQL (`pedidos`, `estoque`, etc.) ou banco dedicado em produção.
