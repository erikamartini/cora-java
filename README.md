# CORA Java — Sistema de Gestão de Clientes e Agendamentos

Aplicação desktop em **Java 21 + JavaFX 21**, com persistência em **PostgreSQL** via JDBC puro (sem frameworks), autenticação de usuários com **BCrypt** e interface em **FXML + CSS**.

> 📘 Documentação técnica completa: [`docs/DOCUMENTACAO.md`](docs/DOCUMENTACAO.md)

---

## Funcionalidades

- **Login** — autenticação por e-mail + senha (hash BCrypt com fator de custo 12)
- **Dashboard** — resumo do dia (agendamentos de hoje, próximos e atrasados) e navegação
- **Clientes** — cadastro, listagem, edição e exclusão de clientes por usuário
- **Agendamentos** — agenda com data, horário, cliente vinculado e status
  (`PENDENTE`, `CONFIRMADO`, `REALIZADO`, `CANCELADO`, `FALTA`)

Todos os dados são isolados por usuário: um usuário só vê e manipula os **seus** clientes e agendamentos (garantido tanto na interface quanto nas constraints do banco).

## Stack

| Camada         | Tecnologia                               |
| -------------- | ---------------------------------------- |
| Linguagem      | Java 21 (release 21 no Maven)            |
| Interface      | JavaFX 21.0.2 (FXML + CSS customizado)   |
| Banco de dados | PostgreSQL (JDBC 42.7.7)                 |
| Senhas         | jBCrypt 0.4                              |
| Testes         | JUnit 4.13.2 (testes de integração CRUD) |
| Build          | Maven                                    |

## Estrutura do projeto

```
src/main/java/br/com/cora/
├── MainApp.java                  # Ponto de entrada JavaFX (carrega Login.fxml)
├── ConfigurarSenhasIniciais.java # Utilitário para definir/hash de senhas iniciais
├── controller/                   # Controllers FXML (Login, Dashboard, Clientes, Agendamentos)
├── dao/                          # DAOs JDBC (Usuario, Cliente, Agendamento)
├── database/                     # Conexao.java — fábrica de conexões (db.properties)
└── model/                        # Entidades (Usuario, Cliente, Agendamento)

src/main/resources/
├── br/com/cora/view/             # Telas FXML
├── br/com/cora/css/              # Estilo (cora.css)
└── database/
    ├── db.properties             # URL, usuário e senha do PostgreSQL
    ├── schema.sql                # DDL (tabelas, FKs, índices)
    └── data.sql                  # Dados de teste (executar depois do schema.sql)

src/test/java/br/com/cora/        # AppTest + CrudIntegracaoTest (JUnit)
```

## Requisitos

- **JDK 21** ou superior
- **Maven 3.8+**
- **PostgreSQL 12+** rodando localmente (ou ajuste o host em `db.properties`)

## Instalação e execução

### 1. Criar o banco de dados

```sql
CREATE DATABASE cora_java;
```

### 2. Executar os scripts SQL

Na ordem, conectado ao banco `cora_java` (por exemplo, com o `psql` ou pgAdmin):

```bash
psql -U postgres -d cora_java -f src/main/resources/database/schema.sql
psql -U postgres -d cora_java -f src/main/resources/database/data.sql
```

`schema.sql` cria as tabelas (`usuario`, `cliente`, `agendamento`) e os índices; `data.sql` insere um usuário de teste e clientes/agendamentos de demonstração.

**Usuário de teste criado pelo `data.sql`:** `ana.paula@cora.com` / senha `Cora@2025`

### 3. Configurar as credenciais

Edite `src/main/resources/database/db.properties` se o seu PostgreSQL tiver outro usuário, senha ou porta:

```properties
db.url=jdbc:postgresql://localhost:5432/cora_java
user=postgres
password=1234
```

### 4. Rodar a aplicação

```bash
mvn javafx:run
```

### 5. Rodar os testes

```bash
mvn test
```

Os testes de integração em `CrudIntegracaoTest` exercitam os DAOs contra o banco real configurado em `db.properties` (inserir → listar → atualizar → excluir nas três entidades).

## Compilando para distribuição

```bash
mvn clean package
```

Os artefatos ficam em `target/`. Para gerar um binário nativo autocontido (`jlink`/`jpackage`), podem ser adicionados plugins como o `javafx-maven-plugin` com perfil de imagem ou o `maven-shade-plugin`.

---

## Segurança

- Senhas **nunca** são armazenadas em texto puro — apenas o hash BCrypt (`senha_hash`).
- Toda consulta dos DAOs recebe o `id_usuario` do usuário logado e o repassa como parâmetro (`PreparedStatement`), evitando SQL injection e vazamento de dados entre contas.
- A chave composta `(id_cliente, id_usuario)` única em `cliente`, referenciada pela FK de `agendamento`, impede que um agendamento aponte para um cliente de outro usuário.

## Licença

Projeto acadêmico/de estudo — uso livre.
