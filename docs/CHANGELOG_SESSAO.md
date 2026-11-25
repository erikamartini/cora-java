# O que foi adicionado desde o último commit

**Commit:** `a8ba6d2` — _docs+fix: documentação técnica do projeto e correções de robustez_

## 1. Documentação técnica (nova pasta `docs/`)

- **`docs/Especificacao_Cora.md`** — Documento da Entrega 1: visão geral do sistema, 7 regras de negócio (RB01–RB07), 14 requisitos funcionais (RF01–RF14), DER com os 3 relacionamentos 1:N e tabela de atributos de cada entidade com PK/FK/restrições. Inclui seção com as decisões de implementação para usar na defesa.
- **`docs/ROTEIRO_APRESENTACAO.md`** — Roteiro de apresentação em 13 etapas, indicando o que falar, qual arquivo abrir no VS Code, qual trecho mostrar e qual tela demonstrar. Termina com um roteiro prático de demonstração em 10 passos (login → CRUD → isolamento entre usuários).
- **`docs/PERGUNTAS_E_RESPOSTAS.md`** — 50 perguntas de defesa organizadas em 6 blocos (modelagem/POO, banco de dados, JDBC/DAO, exceptions, JavaFX/arquitetura, segurança/testes). Cada resposta tem versão curta (oral), aprofundamento técnico e a evidência no código.

## 2. Documentação no código-fonte (Javadoc em português)

Todas as classes principais ganharam comentários explicando responsabilidade, mapeamento atributo↔coluna e conceitos aplicados — sem alterar lógica, nomes, SQL ou interface:

- **`model/`** (`Usuario`, `Cliente`, `Agendamento`) — por que são POJOs, correspondência com as tabelas, por que `Integer` (e não `int`) nos ids, por que `LocalDate`/`LocalTime`, e como as FKs são representadas por identificadores.
- **`dao/`** (3 DAOs) — o padrão DAO, uso de `PreparedStatement` (proteção contra SQL injection), try-with-resources, conversão `ResultSet`→objeto e o filtro `WHERE id_usuario = ?` que garante o isolamento por usuário.
- **`database/Conexao`** — como a conexão JDBC é aberta a partir do `db.properties`, papel do driver PostgreSQL e tratamento de erros.
- **`controller/`** (4 controllers) — relação FXML↔controller (`fx:id`/`@FXML`), eventos dos botões, validações e fluxo do usuário logado entre telas.
- **`MainApp`, `App`, `ConfigurarSenhasIniciais`, `CrudIntegracaoTest`** — ponto de entrada, verificador de conexão, utilitário de senhas e o que o teste de integração prova passo a passo.

## 3. Correções (robustez, sem mudar funcionalidades)

- **`Conexao.java`** — agora valida as chaves `db.url`, `user` e `password` do `db.properties`. Antes, uma chave ausente gerava um `NullPointerException` opaco; agora a falha sai com mensagem explícita dizendo qual chave está faltando (ex.: _"Chave 'db.url' ausente ou vazia em database/db.properties."_).
- **`DashboardController.java`** — o cache de nomes de clientes (`nomesClientes`) agora é um campo `final` atualizado **antes** de repovoar a tabela de próximos atendimentos. Elimina o risco de a coluna "Cliente" exibir "Cliente não encontrado" na primeira renderização (era uma variável local sombreando o campo, atualizada por reatribuição).

## 4. Telas incluídas no controle de versão

`ClientesController.java`, `Clientes.fxml`, `AgendamentosController.java` e `Agendamentos.fxml` existiam no projeto mas **não estavam commitados** — agora fazem parte do repositório.

## 5. Verificação

- `mvn clean test`: **BUILD SUCCESS** — 2 testes, 0 falhas (incluindo o teste de integração com o PostgreSQL real).
- `git diff --check`: limpo.
- Nenhuma lógica, consulta SQL, dependência ou interface foi alterada.

## 6. Dados iniciais (commit `a59db81`)

- **`src/main/resources/database/data.sql`** (novo) — script DML para demonstração: 1 usuário, 3 clientes e 6 agendamentos com datas relativas (hoje, futuros e passados), cobrindo os 5 status.
- Credenciais de login para a demonstração: **ana.paula@cora.com / Cora@2025** (hash BCrypt real, fator 12 — gerado com a mesma biblioteca do projeto).
- Re-executável via `TRUNCATE ... RESTART IDENTITY CASCADE` (zera as sequências de id; com `DELETE` simples as FKs quebrariam, pois os ids continuariam de onde pararam).
- Validado de verdade: script aplicado no banco, login conferido via `UsuarioDAO.autenticar()` e `mvn clean test` passando.
