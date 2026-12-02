# Documentação Técnica — CORA Java

**Versão:** 1.0-SNAPSHOT · **Última atualização:** 2026-12-02

Sistema desktop de gestão de clientes e agendamentos, desenvolvido em **Java 21** com interface **JavaFX**, arquitetura em camadas (View → Controller → DAO → PostgreSQL) e JDBC puro — sem frameworks de persistência.

---

## 1. Visão geral da arquitetura

```
┌──────────────────────────────────────────────────────────────┐
│  VIEW (FXML + CSS)                                           │
│  Login.fxml · Dashboard.fxml · Clientes.fxml · Agendamentos  │
└──────────────────────────┬───────────────────────────────────┘
                           │ fx:controller
┌──────────────────────────▼───────────────────────────────────┐
│  CONTROLLER (br.com.cora.controller)                         │
│  LoginController · DashboardController                       │
│  ClientesController · AgendamentosController                 │
└──────────────────────────┬───────────────────────────────────┘
                           │ chamadas de métodos
┌──────────────────────────▼───────────────────────────────────┐
│  DAO (br.com.cora.dao)                                       │
│  UsuarioDAO · ClienteDAO · AgendamentoDAO                    │
│  (PreparedStatement + try-with-resources)                    │
└──────────────────────────┬───────────────────────────────────┘
                           │
┌──────────────────────────▼───────────────────────────────────┐
│  DATABASE (br.com.cora.database.Conexao)                     │
│  Lê database/db.properties → DriverManager.getConnection()   │
└──────────────────────────┬───────────────────────────────────┘
                           │ JDBC
                    ┌──────▼──────┐
                    │  PostgreSQL │  banco: cora_java
                    └─────────────┘
```

**Princípios aplicados:**

- **Uma conexão por operação** — sem pool; todos os DAOs usam _try-with-resources_, garantindo fechamento mesmo em exceção.
- **Isolamento multiusuário** — todo método de DAO recebe o `id_usuario` do usuário logado como parâmetro e o inclui no `WHERE`/`INSERT`. Nenhum usuário acessa dados de outro.
- **PreparedStatements** — todo parâmetro é vinculado com `setXxx(...)`, eliminando SQL injection.
- **Erros com contexto** — `Conexao` valida as chaves de `db.properties` antes de chamar o `DriverManager` e lança `IllegalArgumentException` nomeando a chave faltante (em vez de um NPE opaco).

## 2. Fluxo de navegação

1. `MainApp.start()` carrega **Login.fxml** em uma janela 1000×650.
2. `LoginController.entrar()` autentica via `UsuarioDAO.autenticar(email, senha)` e carrega **Dashboard.fxml**, chamando `DashboardController.setUsuario(usuario)`.
3. `DashboardController` exibe o resumo do dia e navega para **Clientes** e **Agendamentos**, repassando o objeto `Usuario` logado — a troca de telas é feita substituindo a `Scene` do mesmo `Stage`.

## 3. Descrição das classes

### 3.1 Camada de entrada

| Classe                     | Responsabilidade                                                                         |
| -------------------------- | ---------------------------------------------------------------------------------------- |
| `MainApp`                  | Ponto de entrada JavaFX (`Application`); carrega a tela de login.                        |
| `App`                      | Classe base do projeto Maven.                                                            |
| `ConfigurarSenhasIniciais` | Utilitário de linha de comando para (re)definir/gerar hash BCrypt de senhas de usuários. |

### 3.2 Controllers (`br.com.cora.controller`)

| Controller               | Principais métodos                                                                                                | Detalhes                                                                                                                                                                                                                                                                                                                                 |
| ------------------------ | ----------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `LoginController`        | `entrar()`                                                                                                        | Valida campos, chama `UsuarioDAO.autenticar`, navega ao Dashboard.                                                                                                                                                                                                                                                                       |
| `DashboardController`    | `initialize()`, `setUsuario()`, `abrirDashboard()`, `abrirClientes()`, `abrirAgendamentos()`, `atualizarPainel()` | `atualizarPainel()` consulta os agendamentos do usuário e monta o resumo: atendimentos de hoje, próximos e atrasados. `obterNomeCliente()` resolve o nome do cliente pelo id.                                                                                                                                                            |
| `ClientesController`     | `initialize()`, `setUsuario()`, `salvar()`, `excluir()`, `limpar()`, `preencherFormulario()`                      | CRUD de clientes em TableView + formulário. Validação de campos antes de gravar. `excluir()` pede confirmação e verifica se há agendamentos vinculados (FK).                                                                                                                                                                             |
| `AgendamentosController` | `initialize()`, `salvar()`, `excluir()`, `preencherFormulario()`                                                  | CRUD de agendamentos. `initialize()` instala um _TableCell_ customizado para colorir a coluna de status e um `StringConverter` no `ComboBox` de clientes (exibe o nome, mantém o objeto `Cliente`). Formata data (`FORMATO_DATA`) e horário (`FORMATO_HORARIO`) com `DateTimeFormatter`. Status limitados aos valores do CHECK do banco. |

### 3.3 DAOs (`br.com.cora.dao`)

Assinatura padrão dos métodos — sempre com `idUsuario` para isolamento:

**`ClienteDAO`**

| Método                                  | Retorno         | SQL                                                                      |
| --------------------------------------- | --------------- | ------------------------------------------------------------------------ |
| `inserir(Cliente)`                      | `void`          | `INSERT INTO cliente ... RETURNING id_cliente` (preenche o id no objeto) |
| `listarPorUsuario(int idUsuario)`       | `List<Cliente>` | `SELECT * FROM cliente WHERE id_usuario = ?`                             |
| `atualizar(Cliente, int idUsuario)`     | `boolean`       | `UPDATE ... WHERE id_cliente = ? AND id_usuario = ?`                     |
| `excluir(int idCliente, int idUsuario)` | `boolean`       | `DELETE ... WHERE id_cliente = ? AND id_usuario = ?`                     |

**`AgendamentoDAO`**

| Método                                      | Retorno             | SQL                                                                       |
| ------------------------------------------- | ------------------- | ------------------------------------------------------------------------- |
| `inserir(Agendamento, int idUsuario)`       | `void`              | `INSERT INTO agendamento ...` (data, horario, descricao, status, cliente) |
| `listarPorUsuario(int idUsuario)`           | `List<Agendamento>` | `SELECT ... WHERE id_usuario = ?` ordenado por data/horário               |
| `atualizar(Agendamento, int idUsuario)`     | `boolean`           | `UPDATE ... WHERE id_agendamento = ? AND id_usuario = ?`                  |
| `excluir(int idAgendamento, int idUsuario)` | `boolean`           | `DELETE ... WHERE id_agendamento = ? AND id_usuario = ?`                  |

**`UsuarioDAO`**

| Método                                      | Retorno          | Observação                                                                   |
| ------------------------------------------- | ---------------- | ---------------------------------------------------------------------------- |
| `inserir(Usuario)`                          | `void`           | Usado pelo utilitário de senhas; lança `SQLException`/`IOException`.         |
| `inserirComSenha(Usuario, String)`          | `void`           | Gera hash BCrypt da senha e insere.                                          |
| `listarTodos()`                             | `List<Usuario>`  | —                                                                            |
| `atualizar(Usuario)`                        | `boolean`        | Dados do perfil (não altera senha).                                          |
| `excluir(int idUsuario)`                    | `boolean`        | FKs em cascata não configuradas — dependências devem ser removidas antes.    |
| `definirSenha(int idUsuario, String senha)` | `boolean`        | Hash BCrypt + `UPDATE senha_hash`.                                           |
| `autenticar(String email, String senha)`    | `Usuario`        | Busca por e-mail e compara com `BCrypt.checkpw()`; retorna `null` se falhar. |
| `validarSenha(String)`                      | `void` (privado) | Regras mínimas de força de senha.                                            |

### 3.4 Banco de dados

**`Conexao`** (`br.com.cora.database`) — única porta de entrada JDBC:

1. Lê `database/db.properties` do classpath (`FileNotFoundException` se ausente).
2. Extrai `db.url`, `user`, `password` e valida cada chave, lançando `IllegalArgumentException` com o nome da chave faltando.
3. `DriverManager.getConnection(url, user, password)` — o driver PostgreSQL vem do Maven.

### 3.5 Modelos (`br.com.cora.model`)

| Entidade      | Campos principais                                                                                           |
| ------------- | ----------------------------------------------------------------------------------------------------------- |
| `Usuario`     | `idUsuario`, `nome`, `email`, `telefone`, `senhaHash`                                                       |
| `Cliente`     | `idCliente`, `nome`, `telefone`, `email`, `observacoes`, `idUsuario`                                        |
| `Agendamento` | `idAgendamento`, `data` (LocalDate), `horario` (LocalTime), `descricao`, `status`, `idUsuario`, `idCliente` |

## 4. Banco de dados PostgreSQL

### 4.1 `schema.sql` — estrutura

**Tabela `usuario`**

| Coluna       | Tipo           | Restrições                         |
| ------------ | -------------- | ---------------------------------- |
| `id_usuario` | `INTEGER`      | PK, `GENERATED ALWAYS AS IDENTITY` |
| `nome`       | `VARCHAR(100)` | `NOT NULL`                         |
| `email`      | `VARCHAR(150)` | `NOT NULL UNIQUE`                  |
| `telefone`   | `VARCHAR(20)`  | —                                  |
| `senha_hash` | `VARCHAR(255)` | `NOT NULL` (hash BCrypt)           |

**Tabela `cliente`**

| Coluna         | Tipo           | Restrições                                                                       |
| -------------- | -------------- | -------------------------------------------------------------------------------- |
| `id_cliente`   | `INTEGER`      | PK, identity                                                                     |
| `nome`         | `VARCHAR(100)` | `NOT NULL`                                                                       |
| `telefone`     | `VARCHAR(20)`  | —                                                                                |
| `email`        | `VARCHAR(150)` | —                                                                                |
| `observacoes`  | `TEXT`         | —                                                                                |
| `id_usuario`   | `INTEGER`      | `NOT NULL`, FK → `usuario(id_usuario)`                                           |
| _(constraint)_ |                | `UNIQUE (id_cliente, id_usuario)` — par que será referenciado pelos agendamentos |

**Tabela `agendamento`**

| Coluna           | Tipo           | Restrições                                                                                    |
| ---------------- | -------------- | --------------------------------------------------------------------------------------------- |
| `id_agendamento` | `INTEGER`      | PK, identity                                                                                  |
| `data`           | `DATE`         | `NOT NULL`                                                                                    |
| `horario`        | `TIME`         | `NOT NULL`                                                                                    |
| `descricao`      | `VARCHAR(255)` | —                                                                                             |
| `status`         | `VARCHAR(20)`  | `NOT NULL DEFAULT 'PENDENTE'`; `CHECK` em `PENDENTE, CONFIRMADO, REALIZADO, CANCELADO, FALTA` |
| `id_usuario`     | `INTEGER`      | `NOT NULL`, FK → `usuario(id_usuario)`                                                        |
| `id_cliente`     | `INTEGER`      | `NOT NULL`, **FK composta** → `cliente(id_cliente, id_usuario)`                               |

A FK composta é a garantia estrutural do isolamento: um agendamento só pode referenciar um cliente que pertença **ao mesmo usuário**.

**Índices:** `idx_cliente_usuario (cliente.id_usuario)`, `idx_agendamento_usuario (agendamento.id_usuario)`, `idx_agendamento_cliente (agendamento.id_cliente)` — aceleram as consultas `listarPorUsuario`.

### 4.2 `data.sql` — dados de demonstração

- Zera as tabelas com `TRUNCATE ... RESTART IDENTITY` (re-executável).
- Cria o usuário **Ana Paula Ferreira** (`ana.paula@cora.com`), senha **`Cora@2025`** em hash BCrypt fator 12 — login funciona direto pela tela.
- Insere 3 clientes e 6 agendamentos com datas **relativas** (`CURRENT_DATE ± n`), para que o Dashboard sempre mostre dados de "hoje", "próximos" e "passados".

### 4.3 Diagrama entidade-relacionamento

```
usuario (1) ────< cliente (1) ────< agendamento
   │                                    │
   └────────────< agendamento ──────────┘
              (id_usuario em ambas as FKs)
```

## 5. Interface (FXML / CSS)

| Arquivo                  | Tela                                                                                               |
| ------------------------ | -------------------------------------------------------------------------------------------------- |
| `view/Login.fxml`        | E-mail + senha, mensagem de erro inline.                                                           |
| `view/Dashboard.fxml`    | Cards de resumo do dia e botões de navegação.                                                      |
| `view/Clientes.fxml`     | TableView de clientes + formulário lateral.                                                        |
| `view/Agendamentos.fxml` | TableView com coluna de status colorida + formulário (data, horário, cliente em ComboBox, status). |
| `css/cora.css`           | Tema visual compartilhado pelas quatro telas.                                                      |

Convenções usadas nos controllers:

- `@FXML initialize()` — populada automaticamente após o carregamento do FXML (cell factories, formatters, listeners).
- `setUsuario(Usuario)` — chamado por quem navega, para propagar o usuário logado.
- Mensagens ao usuário via `Alert` / labels de status (`mostrarMensagem`, `mostrarErro`).

## 6. Testes

| Classe               | Escopo                                                                                                                                                                                    |
| -------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AppTest`            | Smoke test padrão do Maven.                                                                                                                                                               |
| `CrudIntegracaoTest` | Testes de integração dos DAOs contra o banco real configurado em `db.properties`: ciclo inserir → listar → atualizar → excluir em `Cliente` e `Agendamento`, e autenticação em `Usuario`. |

Execução: `mvn test` (requer o PostgreSQL acessível conforme `db.properties`).

## 7. Build e execução

```bash
mvn compile        # compila (release 21)
mvn test           # roda os testes de integração
mvn javafx:run     # inicia a aplicação (mainClass: br.com.cora.MainApp)
mvn clean package  # empacota
```

Plugins relevantes do `pom.xml`: `maven-compiler-plugin` 3.13.0 (release 21) e `javafx-maven-plugin` 0.0.8.

Dependências: `javafx-controls` e `javafx-fxml` 21.0.2, `postgresql` 42.7.7, `jbcrypt` 0.4, `junit` 4.13.2 (test).

## 8. Solução de problemas

| Sintoma                                  | Causa provável                                                           | Correção                                                                                             |
| ---------------------------------------- | ------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------- |
| `Arquivo db.properties não encontrado`   | `src/main/resources/database/db.properties` ausente ou fora do classpath | Verificar se o arquivo existe e se o build incluiu os resources (`mvn clean compile`)                |
| `Chave 'db.url' ausente...`              | Properties incompleto                                                    | Preencher `db.url`, `user` e `password`                                                              |
| `Connection refused` / timeout           | PostgreSQL parado ou host/porta errados                                  | Subir o serviço e conferir a URL `jdbc:postgresql://host:5432/cora_java`                             |
| `relation "usuario" does not exist`      | Scripts SQL não executados                                               | Rodar `schema.sql` e depois `data.sql` no banco `cora_java`                                          |
| Senha incorreta no login                 | Hash não corresponde                                                     | Recriar o hash com `ConfigurarSenhasIniciais` ou usar o usuário de teste do `data.sql` (`Cora@2025`) |
| Erro ao excluir cliente com agendamentos | FK composta de `agendamento → cliente`                                   | Excluir primeiro os agendamentos do cliente                                                          |

## 9. Possíveis evoluções

- Pool de conexões (HikariCP) em vez de conexão por operação.
- Tela de recuperação de senha e edição de perfil do usuário.
- Paginação/filtro de busca nas listagens de clientes e agendamentos.
- Empacotamento com `jpackage` para instalador nativo (exe/dmg/deb).
- Migração de schema versionada (Flyway) em vez de scripts manuais.
