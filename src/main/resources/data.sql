MERGE INTO cliente (id, denominacao) KEY(id) VALUES (1, 'Cliente Demo A');
MERGE INTO cliente (id, denominacao) KEY(id) VALUES (2, 'Cliente Demo B');
ALTER TABLE cliente ALTER COLUMN id RESTART WITH 3;
