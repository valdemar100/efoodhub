CREATE TABLE IF NOT EXISTS pedidos.clientes (
  id uuid PRIMARY KEY,
  nome text NOT NULL,
  telefone text,
  endereco text,
  criado_em timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS pedidos.produtos (
  id uuid PRIMARY KEY,
  nome text NOT NULL UNIQUE,
  preco numeric(10, 2) NOT NULL CHECK (preco >= 0),
  descricao text,
  ativo boolean NOT NULL DEFAULT true
);

CREATE TABLE IF NOT EXISTS pedidos.pedidos (
  id uuid PRIMARY KEY,
  numero_pedido text NOT NULL UNIQUE,
  cliente_id uuid REFERENCES pedidos.clientes (id),
  data_hora timestamptz NOT NULL DEFAULT now(),
  status text NOT NULL CHECK (status IN ('PENDENTE', 'FEITO', 'CANCELADO')),
  observacoes text,
  valor_total numeric(10, 2) NOT NULL CHECK (valor_total >= 0)
);

CREATE TABLE IF NOT EXISTS pedidos.itens_pedido (
  id uuid PRIMARY KEY,
  pedido_id uuid NOT NULL REFERENCES pedidos.pedidos (id) ON DELETE CASCADE,
  produto_id uuid NOT NULL REFERENCES pedidos.produtos (id),
  quantidade integer NOT NULL CHECK (quantidade > 0),
  preco_unitario numeric(10, 2) NOT NULL CHECK (preco_unitario >= 0),
  subtotal numeric(10, 2) NOT NULL CHECK (subtotal >= 0)
);

CREATE INDEX IF NOT EXISTS pedidos_status_idx ON pedidos.pedidos (status);
CREATE INDEX IF NOT EXISTS pedidos_data_hora_idx ON pedidos.pedidos (data_hora);
CREATE INDEX IF NOT EXISTS itens_pedido_pedido_idx ON pedidos.itens_pedido (pedido_id);

CREATE TABLE IF NOT EXISTS estoque.ingredientes (
  id uuid PRIMARY KEY,
  nome text NOT NULL UNIQUE,
  unidade_medida text NOT NULL,
  quantidade numeric(12, 3) NOT NULL CHECK (quantidade >= 0),
  quantidade_minima numeric(12, 3) NOT NULL CHECK (quantidade_minima >= 0)
);

CREATE TABLE IF NOT EXISTS estoque.receita_itens (
  id uuid PRIMARY KEY,
  produto_id uuid NOT NULL,
  ingrediente_id uuid NOT NULL REFERENCES estoque.ingredientes (id),
  quantidade_usada numeric(12, 3) NOT NULL CHECK (quantidade_usada > 0),
  UNIQUE (produto_id, ingrediente_id)
);

CREATE INDEX IF NOT EXISTS receita_produto_idx ON estoque.receita_itens (produto_id);

CREATE TABLE IF NOT EXISTS entregas.entregas (
  id uuid PRIMARY KEY,
  pedido_id uuid NOT NULL UNIQUE,
  cliente_id uuid,
  status text NOT NULL CHECK (status IN ('PREPARANDO', 'SAIU_PARA_ENTREGA', 'ENTREGUE')),
  endereco_entrega text,
  data_hora_entrega timestamptz,
  criado_em timestamptz NOT NULL DEFAULT now(),
  atualizado_em timestamptz NOT NULL DEFAULT now()
);

INSERT INTO pedidos.produtos (id, nome, preco, descricao)
VALUES
  ('10000000-0000-4000-8000-000000000001', 'Pizza de Calabresa', 45.00, 'Pizza com molho, queijo e calabresa.'),
  ('10000000-0000-4000-8000-000000000002', 'Pizza Margherita', 42.00, 'Pizza com molho, queijo e tomate.'),
  ('10000000-0000-4000-8000-000000000003', 'Hamburguer Artesanal', 32.00, 'Hamburguer com pao, carne e queijo.'),
  ('10000000-0000-4000-8000-000000000004', 'Refrigerante Lata', 7.00, 'Lata individual.')
ON CONFLICT (id) DO NOTHING;

INSERT INTO estoque.ingredientes (id, nome, unidade_medida, quantidade, quantidade_minima)
VALUES
  ('20000000-0000-4000-8000-000000000001', 'Massa de pizza', 'unidade', 40, 8),
  ('20000000-0000-4000-8000-000000000002', 'Molho de tomate', 'ml', 10000, 1500),
  ('20000000-0000-4000-8000-000000000003', 'Queijo', 'g', 12000, 2000),
  ('20000000-0000-4000-8000-000000000004', 'Calabresa', 'g', 7000, 1200),
  ('20000000-0000-4000-8000-000000000005', 'Tomate', 'g', 4500, 700),
  ('20000000-0000-4000-8000-000000000006', 'Pao de hamburguer', 'unidade', 80, 15),
  ('20000000-0000-4000-8000-000000000007', 'Carne de hamburguer', 'g', 10000, 1800),
  ('20000000-0000-4000-8000-000000000008', 'Refrigerante em lata', 'unidade', 120, 24)
ON CONFLICT (id) DO NOTHING;

INSERT INTO estoque.receita_itens (id, produto_id, ingrediente_id, quantidade_usada)
VALUES
  ('30000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000001', 1),
  ('30000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000002', 120),
  ('30000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000003', 220),
  ('30000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000004', 160),
  ('30000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000001', 1),
  ('30000000-0000-4000-8000-000000000006', '10000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000002', 120),
  ('30000000-0000-4000-8000-000000000007', '10000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000003', 220),
  ('30000000-0000-4000-8000-000000000008', '10000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000005', 130),
  ('30000000-0000-4000-8000-000000000009', '10000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000006', 1),
  ('30000000-0000-4000-8000-000000000010', '10000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000007', 180),
  ('30000000-0000-4000-8000-000000000011', '10000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000003', 40),
  ('30000000-0000-4000-8000-000000000012', '10000000-0000-4000-8000-000000000004', '20000000-0000-4000-8000-000000000008', 1)
ON CONFLICT (id) DO NOTHING;
