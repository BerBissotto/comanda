-- Estoque opcional por produto e cancelamento de comandas.
-- Produtos e comandas que já existem não mudam de comportamento: nada passa a controlar
-- estoque e nenhuma comanda antiga fica cancelada.

ALTER TABLE produto ADD COLUMN controla_estoque boolean NOT NULL DEFAULT false;

ALTER TABLE comanda ADD COLUMN cancelada    boolean NOT NULL DEFAULT false;
ALTER TABLE comanda ADD COLUMN cancelada_em timestamp(6);

-- Só devolve ao estoque, no cancelamento, o que realmente foi baixado na venda
ALTER TABLE item_comanda ADD COLUMN baixou_estoque boolean NOT NULL DEFAULT false;
