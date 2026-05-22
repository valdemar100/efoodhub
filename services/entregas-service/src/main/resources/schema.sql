ALTER TABLE entregas.entregas
ADD COLUMN IF NOT EXISTS endereco_entrega text;

ALTER TABLE entregas.entregas
ADD COLUMN IF NOT EXISTS data_hora_entrega timestamptz;
