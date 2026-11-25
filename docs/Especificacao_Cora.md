# CORA — Sistema de Gestão de Atendimentos

**Programação Orientada a Objetos — Faculdade Senac Cascavel**
**Profª. M.a Roberta Vanessa Rojo Parcianello**

**Entrega 1 — Especificação e Modelagem**

---

## 1. Visão Geral do Sistema

O CORA é um sistema de informação desktop para gestão de atendimentos individuais (ex.: atendimentos de estética, bem-estar, consultas e serviços agendados). Seu objetivo é permitir que um profissional registre seus clientes, agende atendimentos e acompanhe o status de cada compromisso, de forma simples e centralizada.

### 1.1 Finalidade

O sistema centraliza três informações-chave do dia a dia do profissional:

- **Usuários (profissionais)** — quem acessa o sistema, autenticando-se por e-mail e senha.
- **Clientes** — pessoas atendidas pelo profissional, com dados de contato e observações.
- **Agendamentos** — compromissos marcados para uma data e horário, vinculados a um cliente, com status que acompanha o ciclo de atendimento (PENDENTE, CONFIRMADO, REALIZADO, CANCELADO, FALTA).

O painel principal (dashboard) resume, de imediato, quantos atendimentos o profissional tem no dia, quantos agendamentos estão pendentes, quantos foram cancelados e quais são os cinco próximos atendimentos.

### 1.2 Usuários do sistema

O sistema possui **um único perfil de usuário**: o **profissional** (proprietário da agenda). Cada profissional só visualiza e manipula os **próprios dados** — clientes e agendamentos de um profissional nunca são visíveis ou editáveis por outro. O controle é feito tanto na aplicação (consultas sempre filtradas pelo usuário autenticado) quanto no banco de dados (chaves estrangeiras que garantem a coerência dos vínculos).

Para acessar o sistema, o profissional informa **e-mail e senha**. A senha é armazenada com criptografia irreversível (BCrypt), nunca em texto puro.

### 1.3 Funcionalidades

| Tela / Área           | Funcionalidade                                                                                           |
| --------------------- | -------------------------------------------------------------------------------------------------------- |
| Login                 | Autenticação do profissional por e-mail e senha                                                          |
| Dashboard             | Resumo do dia: atendimentos de hoje, pendentes, cancelados e os 5 próximos                               |
| Dashboard — Navegação | Acesso às telas de Clientes e Agendamentos                                                               |
| Clientes              | Cadastro, consulta, alteração e exclusão de clientes                                                     |
| Agendamentos          | Cadastro, consulta, alteração e exclusão de agendamentos, com cliente, data, horário, descrição e status |

### 1.4 Regras de negócio

1. **RB01 — Privacidade por profissional.** Todo cliente e todo agendamento pertencem a exatamente um profissional. Nenhum profissional vê ou altera dados de outro.
2. **RB02 — Cliente único por profissional.** O par (id do cliente, id do profissional) identifica um cliente dentro do escopo do profissional.
3. **RB03 — Agendamento vinculado ao cliente do próprio profissional.** Um agendamento só pode ser criado para um cliente que pertença ao mesmo profissional do agendamento. Essa regra é garantida no banco por uma chave estrangeira composta.
4. **RB04 — Ciclo de status.** Todo agendamento nasce com status **PENDENTE** e pode evoluir para **CONFIRMADO**, **REALIZADO**, **CANCELADO** ou **FALTA**. O banco rejeita qualquer status fora desses cinco valores.
5. **RB05 — Senhas protegidas.** As senhas são armazenadas com hash BCrypt (fator de custo 12) e devem ter no mínimo 8 caracteres.
6. **RB06 — Exclusão em cascata controlada.** Um cliente com agendamentos vinculados não pode ser excluído silenciosamente; o sistema informa o usuário sobre a existência de vínculos.
7. **RB07 — Campos obrigatórios.** Cliente exige nome; agendamento exige data, horário, cliente e status. Telefone, e-mail (do cliente) e descrição (do agendamento) são opcionais.

## 2. Requisitos Funcionais

| Código   | Requisito                                                                                                                                                                                  |
| -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **RF01** | O sistema deve autenticar o profissional por e-mail e senha, bloqueando acesso inválido com mensagem clara.                                                                                |
| **RF02** | O sistema deve armazenar as senhas criptografadas (BCrypt) e nunca em texto puro.                                                                                                          |
| **RF03** | O sistema deve exibir, após o login, um painel com: quantidade de atendimentos do dia, quantidade de agendamentos pendentes, quantidade de cancelados e lista dos 5 próximos atendimentos. |
| **RF04** | O sistema deve permitir o cadastro de clientes contendo nome (obrigatório), telefone, e-mail e observações.                                                                                |
| **RF05** | O sistema deve permitir a consulta (listagem) de todos os clientes do profissional autenticado.                                                                                            |
| **RF06** | O sistema deve permitir a alteração dos dados de um cliente selecionado.                                                                                                                   |
| **RF07** | O sistema deve permitir a exclusão de um cliente, mediante confirmação do usuário.                                                                                                         |
| **RF08** | O sistema deve permitir o cadastro de agendamentos contendo data, horário, descrição (opcional), cliente e status.                                                                         |
| **RF09** | O sistema deve permitir a consulta (listagem) de todos os agendamentos do profissional autenticado, ordenados por data e horário.                                                          |
| **RF10** | O sistema deve permitir a alteração dos dados de um agendamento selecionado.                                                                                                               |
| **RF11** | O sistema deve permitir a exclusão de um agendamento, mediante confirmação do usuário.                                                                                                     |
| **RF12** | O sistema deve validar os campos de entrada (obrigatoriedade, tamanho máximo e formato de e-mail/horário) antes de gravar, exibindo mensagens compreensíveis.                              |
| **RF13** | O sistema deve impedir que um profissional crie ou altere registros de outro profissional (isolamento por id de usuário em todas as operações).                                            |
| **RF14** | O sistema deve persistir todos os dados em banco de dados relacional via JDBC, usando `PreparedStatement` em todas as operações.                                                           |

---

## 3. Diagrama Entidade-Relacionamento (DER)

```
┌────────────────────┐         ┌────────────────────┐         ┌────────────────────┐
│      USUARIO       │         │      CLIENTE       │         │     AGENDAMENTO    │
├────────────────────┤         ├────────────────────┤         ├────────────────────┤
│ id_usuario (PK)    │         │ id_cliente (PK)    │         │ id_agendamento (PK)│
│ nome               │         │ nome               │         │ data               │
│ email (UNIQUE)     │         │ telefone           │         │ horario            │
│ telefone           │         │ email              │         │ descricao          │
│ senha_hash         │         │ observacoes        │         │ status (CHECK)     │
└─────────┬──────────┘         │ id_usuario (FK)    │         │ id_usuario (FK)    │
          │                    └─────────┬──────────┘         │ id_cliente (FK)    │
          │ 1:N                          │ 1:N                └────────────────────┘
          │                              │
          └──────────────────────────────┴──────────────────────────────┐
                                                                       │ 1:N
                                                    ┌──────────────────┴───────────┐
                                                    │  AGENDAMENTO (id_cliente FK  │
                                                    │  composta → cliente)         │
                                                    └──────────────────────────────┘
```

### 3.1 Relacionamentos e cardinalidades

| Relacionamento                        | Cardinalidade | Cardinalidade máxima (padrão crow's foot) | Restrição no banco                           |
| ------------------------------------- | ------------- | ----------------------------------------- | -------------------------------------------- |
| USUARIO **atende/agenda** AGENDAMENTO | 1 : N         | 0..\*                                     | FK `fk_agendamento_usuario`                  |
| USUARIO **possui** CLIENTE            | 1 : N         | 0..\*                                     | FK `fk_cliente_usuario`                      |
| CLIENTE **recebe** AGENDAMENTO        | 1 : N         | 0..\*                                     | FK composta `fk_agendamento_cliente_usuario` |

**Observações de modelagem**

- A FK do relacionamento CLIENTE–AGENDAMENTO é **composta** (`(id_cliente, id_usuario) → cliente(id_cliente, id_usuario)`), reforçada por uma restrição `UNIQUE (id_cliente, id_usuario)` na tabela `cliente`. Isso materializa a regra RB03 no próprio banco: é fisicamente impossível criar um agendamento cujo cliente pertença a outro profissional.
- O relacionamento USUARIO–CLIENTE é **participação obrigatória** do lado cliente: todo cliente precisa de um profissional (`id_usuario NOT NULL`).
- A tabela `agendamento` também referencia diretamente `usuario(id_usuario)` para permitir consultas rápidas "todos os agendamentos do profissional X" sem JOIN.

---

## 4. Atributos por Entidade

### 4.1 USUARIO

| Atributo  | Tipo Java | Tipo SQL                               | Chave / Restrição        |
| --------- | --------- | -------------------------------------- | ------------------------ |
| idUsuario | `Integer` | `INTEGER GENERATED ALWAYS AS IDENTITY` | **PK**                   |
| nome      | `String`  | `VARCHAR(100) NOT NULL`                | —                        |
| email     | `String`  | `VARCHAR(150) NOT NULL UNIQUE`         | UNIQUE                   |
| telefone  | `String`  | `VARCHAR(20)`                          | —                        |
| senhaHash | `String`  | `VARCHAR(255) NOT NULL`                | BCrypt, nunca texto puro |

### 4.2 CLIENTE

| Atributo    | Tipo Java | Tipo SQL                               | Chave / Restrição              |
| ----------- | --------- | -------------------------------------- | ------------------------------ |
| idCliente   | `Integer` | `INTEGER GENERATED ALWAYS AS IDENTITY` | **PK**                         |
| nome        | `String`  | `VARCHAR(100) NOT NULL`                | —                              |
| telefone    | `String`  | `VARCHAR(20)`                          | —                              |
| email       | `String`  | `VARCHAR(150)`                         | —                              |
| observacoes | `String`  | `TEXT`                                 | —                              |
| idUsuario   | `Integer` | `INTEGER NOT NULL`                     | **FK** → `usuario(id_usuario)` |

Restrição adicional: `UNIQUE (id_cliente, id_usuario)` — usada como alvo da FK composta do agendamento.

### 4.3 AGENDAMENTO

| Atributo      | Tipo Java   | Tipo SQL                                  | Chave / Restrição                                                              |
| ------------- | ----------- | ----------------------------------------- | ------------------------------------------------------------------------------ |
| idAgendamento | `Integer`   | `INTEGER GENERATED ALWAYS AS IDENTITY`    | **PK**                                                                         |
| data          | `LocalDate` | `DATE NOT NULL`                           | —                                                                              |
| horario       | `LocalTime` | `TIME NOT NULL`                           | —                                                                              |
| descricao     | `String`    | `VARCHAR(255)`                            | —                                                                              |
| status        | `String`    | `VARCHAR(20) NOT NULL DEFAULT 'PENDENTE'` | `CHECK` (PENDENTE, CONFIRMADO, REALIZADO, CANCELADO, FALTA)                    |
| idUsuario     | `Integer`   | `INTEGER NOT NULL`                        | **FK** → `usuario(id_usuario)`                                                 |
| idCliente     | `Integer`   | `INTEGER NOT NULL`                        | **FK composta** `(id_cliente, id_usuario)` → `cliente(id_cliente, id_usuario)` |

### 4.4 Índices criados

| Índice                    | Tabela      | Coluna     |
| ------------------------- | ----------- | ---------- |
| `idx_cliente_usuario`     | cliente     | id_usuario |
| `idx_agendamento_usuario` | agendamento | id_usuario |
| `idx_agendamento_cliente` | agendamento | id_cliente |

---

## 5. Decisões de implementação (resumo para a defesa)

- **Camadas** — `model` (entidades POJO), `dao` (acesso a dados via JDBC), `controller` (telas JavaFX), `database` (`Conexao`).
- **JDBC puro**, com `PreparedStatement` em todas as operações (proteção contra SQL Injection) e _try-with-resources_ garantindo o fechamento de `Connection`, `PreparedStatement` e `ResultSet`.
- **Persistência objeto–relacional** — conversão direta entre registros do banco e objetos Java (`LocalDate`/`LocalTime` ↔ `DATE`/`TIME`; `getters/setters` como contrato entre camadas).
- **Isolamento por usuário** — cada consulta, atualização e exclusão recebe o `idUsuario` como parâmetro e o aplica no `WHERE`, garantindo RB01 mesmo diante de uso indevido da aplicação.
- **Senhas** — BCrypt (fator 12); a autenticação compara o hash, nunca a senha em texto.

---

## 6. Repositório

O código-fonte Java, os scripts SQL e as FXMLs estão organizados em projeto Maven (`cora-java`):

```
src/main/java/br/com/cora
 ├── MainApp.java            (ponto de entrada)
 ├── model/                  (Usuario, Cliente, Agendamento)
 ├── dao/                    (UsuarioDAO, ClienteDAO, AgendamentoDAO)
 ├── controller/             (Login, Dashboard, Clientes, Agendamentos)
 └── database/               (Conexao)

src/main/resources/database
 └── schema.sql              (DDL completo)
```
