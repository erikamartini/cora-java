-- =========================================
-- CORA JAVA - DADOS INICIAIS (DML)
-- =========================================
-- Script de inserção de dados de teste.
-- Executar DEPOIS de schema.sql, em um banco cora_java vazio
-- (ou ajustar/remover os DELETEs iniciais se já houver dados).
--
-- Senha do usuário de teste: Cora@2025
-- (hash BCrypt real, gerado com jbcrypt, fator de custo 12 —
--  o mesmo algoritmo/fator usados pelo UsuarioDAO. Login funciona
--  pela tela sem nenhuma alteração no sistema.)

-- LIMPEZA (ordem inversa das FKs, para permitir re-execução).
-- TRUNCATE ... RESTART IDENTITY também zera as sequências dos ids,
-- garantindo que o primeiro usuário seja id 1 (as FKs abaixo contam com isso).
TRUNCATE TABLE agendamento RESTART IDENTITY CASCADE;
TRUNCATE TABLE cliente RESTART IDENTITY CASCADE;
TRUNCATE TABLE usuario RESTART IDENTITY CASCADE;

-- USUARIO (id gerado: 1)
INSERT INTO usuario (nome, email, telefone, senha_hash)
VALUES (
    'Ana Paula Ferreira',
    'ana.paula@cora.com',
    '(45) 99999-0001',
    '$2a$12$fIZGyNE2cieTM295WjvVoeIAyGeytwnIsJzqIS3OzQSoqli2TBcC6'
);

-- CLIENTES do usuário 1 (relacionamento usuario 1:N cliente)
INSERT INTO cliente (nome, telefone, email, observacoes, id_usuario)
VALUES
    ('Bruno Almeida',  '(45) 98888-1010', 'bruno.almeida@email.com',  'Prefere atendimento pela manhã.',            1),
    ('Carla Mendes',   '(45) 98888-2020', 'carla.mendes@email.com',   NULL,                                          1),
    ('Diego Souza',    '(45) 98888-3030', NULL,                       'Cliente novo — primeira sessão em breve.',   1);

-- AGENDAMENTOS (usuario 1:N agendamento; cliente 1:N agendamento)
-- Datas relativas ao dia em que o script rodar, para que o dashboard
-- sempre tenha atendimentos "de hoje" e "próximos" na demonstração.
INSERT INTO agendamento (data, horario, descricao, status, id_usuario, id_cliente)
VALUES
    (CURRENT_DATE,                 '09:00', 'Avaliação inicial',        'CONFIRMADO', 1, 1),
    (CURRENT_DATE,                 '14:30', 'Retorno — resultados',     'PENDENTE',   1, 2),
    (CURRENT_DATE + 2,             '10:00', 'Sessão de acompanhamento', 'PENDENTE',   1, 1),
    (CURRENT_DATE + 5,             '16:00', 'Primeira consulta',        'PENDENTE',   1, 3),
    (CURRENT_DATE - 3,             '11:00', 'Consulta de rotina',       'REALIZADO',  1, 2),
    (CURRENT_DATE - 1,             '15:00', 'Remarcada pelo cliente',   'CANCELADO',  1, 3);
