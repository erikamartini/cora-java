# Roteiro de Apresentação e Defesa — CORA

> Roteiro baseado na implementação real do projeto. Cada etapa indica o que falar, qual arquivo abrir no VS Code, qual trecho mostrar e qual tela demonstrar. **Nada aqui afirma funcionalidade que não esteja confirmada no código ou no teste de integração.**

Duração sugerida: 15–20 minutos + demonstração prática (5–8 min).

---

## 1. Apresentação do projeto e seu objetivo (≈1 min)

**Fale:** "O CORA é um sistema desktop de gestão de atendimentos para profissionais que trabalham com agenda própria. Ele permite cadastrar clientes, agendar atendimentos e acompanhar o status de cada compromisso. O foco acadêmico do projeto é aplicar Orientação a Objetos com persistência em banco relacional via JDBC."

**Abra:** `docs/Especificacao_Cora.md` (seção 1 — Visão Geral).

**Destaque:** cada profissional só enxerga os próprios dados — regra de negócio RB01, garantida na aplicação **e** no banco.

---

## 2. Tecnologias utilizadas (≈1 min)

**Fale:** "Java 21 com Maven, interface em JavaFX, PostgreSQL como banco, JDBC com PreparedStatement para todas as operações, BCrypt para senhas e JUnit para teste de integração."

**Abra:** `pom.xml` — mostre as dependências: `javafx-controls`, `javafx-fxml`, `org.postgresql:postgresql`, `org.mindrot:jbcrypt`, `junit`.

**Destaque:** nenhuma framework de ORM — a conversão objeto↔relacional é feita manualmente nos DAOs, o que deixa explícito o aprendizado de JDBC.

---

## 3. Estrutura e organização do código (≈2 min)

**Fale:** "A arquitetura segue separação de responsabilidades em pacotes: `model` (entidades), `dao` (persistência), `controller` (telas), `database` (conexão) e `view` (FXMLs). A interface nunca fala com o banco diretamente."

**Abra:** o painel de arquivos do VS Code e aponte:

```
src/main/java/br/com/cora
 ├── MainApp.java                  → ponto de entrada JavaFX
 ├── ConfigurarSenhasIniciais.java → utilitário de console para senhas
 ├── App.java                      → verificador de conexão (entrega 2)
 ├── model/   Usuario, Cliente, Agendamento
 ├── dao/     UsuarioDAO, ClienteDAO, AgendamentoDAO
 ├── controller/ Login, Dashboard, Clientes, Agendamentos
 └── database/ Conexao

src/main/resources
 ├── database/schema.sql           → DDL (PK, FK, CHECK, índices)
 ├── database/db.properties        → URL, usuário e senha do banco
 └── br/com/cora/view/*.fxml       → telas; br/com/cora/css/cora.css
```

**Destaque:** fluxo de dependências em uma direção — `controller → dao → database`. Os DAOs não conhecem a interface; a interface não conhece SQL.

---

## 4. Demonstração das entidades e classes Java (≈2 min)

**Fale:** "Cada tabela do banco virou uma classe POJO no pacote `model`. Elas só carregam dados e expõem acesso via getters/setters — a lógica de persistência mora nos DAOs."

**Abra:** `src/main/java/br/com/cora/model/Agendamento.java` (a mais rica).

**Mostre:**

- O Javadoc da classe, que mapeia cada atributo à coluna correspondente (`idAgendamento → id_agendamento`, `data → data` etc.).
- Os tipos: `LocalDate` para `DATE`, `LocalTime` para `TIME`, `Integer`/`String` para `INTEGER`/`VARCHAR`.
- Dois atributos de FK (`idUsuario`, `idCliente`) representados como identificadores — não como referências a objetos `Usuario`/`Cliente`.

**Destaque:** por que `Integer` (referência) e não `int`: o id vale `null` até o objeto ser gravado; na tela dá para testar `getIdUsuario() == null`.

---

## 5. Explicação da modelagem do banco (≈2 min)

**Abra:** `src/main/resources/database/schema.sql`.

**Mostre, na ordem:**

1. `usuario` — PK com `GENERATED ALWAYS AS IDENTITY`, `email UNIQUE`, `senha_hash NOT NULL`.
2. `cliente` — FK `fk_cliente_usuario` e a restrição `UNIQUE (id_cliente, id_usuario)`.
3. `agendamento` — duas FKs, sendo uma **composta**: `FOREIGN KEY (id_cliente, id_usuario) REFERENCES cliente(id_cliente, id_usuario)`; e o `CHECK` de status.

**Fale:** "A FK composta garante no banco a regra 'um agendamento só pode apontar para um cliente do mesmo profissional'. Nem que a aplicação tente, o PostgreSQL rejeita."

**Evidência forte:** o teste de integração valida exatamente esse erro (passo 8 do roteiro de testes, abaixo).

---

## 6. Relacionamentos 1:N (≈1,5 min)

**Fale:** "São três relacionamentos 1:N: usuário→cliente, usuário→agendamento e cliente→agendamento. Em todos, o lado N carrega a chave estrangeira — é a forma padrão de modelar 1:N."

**Aponte no schema.sql:** as três FKs.

**Aponte nos models:** os atributos `idUsuario` em `Cliente` e `idUsuario`+`idCliente` em `Agendamento`.

**Destaque:** no objeto Java o relacionamento é representado só pelo identificador. Não guardo um `List<Agendamento>` dentro de `Cliente` — para obter os agendamentos de um cliente, filtro a consulta por `idCliente`/`idUsuario` (como o `CrudIntegracaoTest` faz com streams).

---

## 7. Conexão JDBC (≈1,5 min)

**Abra:** `src/main/java/br/com/cora/database/Conexao.java` e, ao lado, `db.properties`.

**Fale:** "A conexão é aberta por operação, a partir de um arquivo de propriedades: URL JDBC `jdbc:postgresql://localhost:5432/cora_java`, usuário e senha. O `DriverManager` localiza o driver PostgreSQL no classpath — incluído via Maven — e devolve um objeto `Connection`."

**Mostre:** o bloco `try (InputStream arquivo = ...)` que carrega o properties e a checagem de `arquivo == null` com `FileNotFoundException` de mensagem amigável.

**Destaque:** `Connection`, `PreparedStatement` e `ResultSet` são recursos que precisam ser fechados — todos os DAOs usam try-with-resources.

**Verificação pendente (diga com honestidade, se perguntada):** se uma chave faltar no `db.properties`, `getProperty` devolve null e a exceção resultante é opaca; seria melhor validar as chaves antes.

---

## 8. DAO e PreparedStatement (≈2,5 min)

**Abra:** `src/main/java/br/com/cora/dao/ClienteDAO.java`.

**Fale:** "O padrão DAO isola o acesso a dados: a interface chama métodos de negócio e recebe objetos; só o DAO conhece SQL. Todo comando usa PreparedStatement com `?` — os valores são associados por índice e o driver os trata como dados, nunca como código SQL. Isso elimina SQL injection."

**Mostre:**

- `listarPorUsuario()`: o `ResultSet` percorrido com `while (resultado.next())`, cada linha virando um `Cliente` pelo construtor completo — **a conversão objeto-relacional ao vivo**.
- `atualizar()`/`excluir()`: `executeUpdate()` devolve o número de linhas afetadas; o `WHERE id_cliente = ? AND id_usuario = ?` aplica o isolamento por usuário.

**Destaque:** por que os DAOs fazem `throws SQLException, IOException` em vez de capturar — exceções **verificadas**: quem decide como responder ao usuário é a camada de interface.

---

## 9. Operações CRUD (≈2 min)

**Fale:** "O CRUD completo existe para as três entidades, coberto pelo teste de integração e funcional na interface."

**Evidências:**

- **Create:** `ClienteDAO.inserir`, `AgendamentoDAO.inserir`, `UsuarioDAO.inserirComSenha` (com BCrypt).
- **Read:** `listarPorUsuario` (cliente/agendamento), `listarTodos` (usuário).
- **Update:** `atualizar(...)` em todos os DAOs, sempre com o id do usuário no `WHERE`.
- **Delete:** `excluir(...)` em todos os DAOs, idem.

**Destaque (Update/Delete seguros):** a operação só afeta a linha se ela pertencer ao usuário logado; caso contrário `executeUpdate()` afeta 0 linhas e devolve `false`. O teste de integração afirma exatamente isso com `assertFalse`.

---

## 10. Interface e comunicação com os controllers (≈2,5 min)

**Abra:** `Clientes.fxml` e `ClientesController.java` lado a lado.

**Mostre:** no FXML, `fx:controller="br.com.cora.controller.ClientesController"` e os `fx:id` (`campoNome`, `tabelaClientes`, `mensagem`…). No controller, os mesmos nomes nos atributos `@FXML` — o FXMLLoader injeta por nome. Os botões usam `onAction` apontando para `salvar()`, `excluir()`, `limpar()`.

**Mostre também:** `initialize()` (roda após o load; configura colunas e o listener de seleção) e o `setCellValueFactory` que decide qual dado de cada objeto aparece em cada coluna.

**Navegação:** no `DashboardController`, `abrirClientes()`/`abrirAgendamentos()` carregam o FXML com `FXMLLoader` e trocam o conteúdo do `StackPane` central; no `LoginController`, `entrar()` troca a `Scene` inteira e chama `controller.setUsuario(usuario)` — é assim que o usuário logado circula.

**Atualização da tabela após operações:** após cada inserção/atualização/exclusão o controller chama `carregarClientes()`/`carregarAgendamentos()`, que relê o banco e repõe a `ObservableList` com `setAll(...)` — a TableView se atualiza sozinha por binding.

---

## 11. Tratamento de exceções (≈2 min)

**Abra:** `ClientesController.java` (método `salvar`) e `AgendamentosController.java` (trecho do `LocalTime.parse`).

**Fale a hierarquia real do projeto:**

| Exceção                    | Tipo                                    | Onde ocorre                                                     | Como o projeto reage                                                                          |
| -------------------------- | --------------------------------------- | --------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| `SQLException`             | verificada                              | qualquer operação JDBC (conexão, violação de FK/CHECK/NOT NULL) | DAO propaga com `throws`; controller captura e mostra mensagem amigável + `printStackTrace()` |
| `IOException`              | verificada                              | `db.properties` ausente/ilegível                                | idem                                                                                          |
| `DateTimeParseException`   | **não** verificada (`RuntimeException`) | horário digitado fora do formato HH:mm                          | capturada localmente e virada em mensagem de validação                                        |
| `IllegalArgumentException` | não verificada                          | senha < 8 caracteres em `UsuarioDAO.validarSenha`               | lançada propositadamente: erro de uso da API                                                  |
| `FileNotFoundException`    | verificada                              | `db.properties` inexistente                                     | lançada com mensagem clara em `Conexao`                                                       |

**Mostre o `try-with-resources`** em qualquer DAO: recursos declarados entre parênteses são fechados automaticamente, na ordem inversa, mesmo com exceção — substitui o `finally` manual de `close()`. **O `finally` explícito ainda aparece** no `CrudIntegracaoTest` (limpeza dos dados de teste) e em `ConfigurarSenhasIniciais` (zerar a senha na memória) — dois usos legítimos.

**Erro de validação ≠ exceção:** dados inválidos no formulário são tratados com `if` + mensagem, não com exceção; exceções ficam para o que é realmente excepcional (banco fora, FK violada).

---

## 12. Testes realizados (≈2 min)

**Abra:** `src/test/java/br/com/cora/CrudIntegracaoTest.java`.

**Fale:** "É um teste de integração com JUnit 4 que usa o banco real — sem mocks. Um único cenário cobre o CRUD das três entidades e o isolamento entre usuários, com `finally` garantindo a limpeza dos dados."

**Os 6 momentos mais fortes para mostrar:**

1. `usuarioDAO.inserirComSenha(...)` — senha nunca vai em texto puro.
2. Isolamento em clientes: `noneMatch(...)` + `assertFalse(atualizar(...))` + `assertFalse(excluir(...))` por outro usuário.
3. FK composta: a inserção de agendamento com cliente alheio **deve** lançar `SQLException` com `SQLState 23503`; se não lançar, `fail()`.
4. Caminho feliz do proprietário: atualizar e excluir retornam `true`.
5. `excluir` duas vezes: segunda retorna `false` (registro já não existe).
6. Bloco `finally` de limpeza — o teste não suja o banco.

**Como executar:** `mvn test` (ou `mvn clean test`). Exige o banco `cora_java` rodando com as credenciais de `db.properties`.

**Diga com honestidade:** o `AppTest` é apenas o stub do template Maven (`assertTrue(true)`) — não testa nada do sistema. E **não há testes da interface** (controllers JavaFX), apenas da camada de persistência.

---

## 13. Encerramento (≈1 min)

**Fale:** "O projeto cumpre o que foi especificado: modelagem com três relacionamentos 1:N, integridade referencial garantida pelo banco, CRUD completo com PreparedStatement, isolamento por usuário testado por integração, autenticação com BCrypt e interface funcional. As melhorias que apontaria: validação das chaves do `db.properties` na `Conexao`, movimentação das consultas JDBC para fora da thread do JavaFX e cobertura de testes para a camada de interface."

---

## Demonstração prática (roteiro de telas)

> Pré-requisito: banco `cora_java` criado com `schema.sql` e populado com `data.sql`, aplicação iniciada com `mvn javafx:run`.
>
> **Login de demonstração:** `ana.paula@cora.com` / senha `Cora@2025` (dados do `data.sql`; hash BCrypt real — autenticação via tela confirmada).
>
> Dados que estarão no banco: 3 clientes (Bruno Almeida, Carla Mendes, Diego Souza) e 6 agendamentos (2 hoje — um CONFIRMADO às 09:00 e um PENDENTE às 14:30 —, 3 futuros PENDENTE, 1 REALIZADO e 1 CANCELADO passados).
>
> Roteiro de teste manual da interface: ver `docs/TESTE_INTERFACE.md`.

1. **Login** — abrir a aplicação; informar e-mail e senha corretos → Dashboard. Repetir com senha errada → "E-mail ou senha inválidos." _(RF01)_
2. **Dashboard** — conferir os três indicadores e a tabela dos 5 próximos. Clicar em **Clientes**.
3. **CREATE (cliente)** — preencher nome, telefone, e-mail e observação → salvar → mensagem de sucesso + linha nova na tabela. _(RF04)_
4. **READ** — conferir a listagem; mostrar que só os clientes do usuário logado aparecem. _(RF05, RB01)_
5. **UPDATE** — clicar na linha criada (formulário preenche), alterar o telefone, salvar → "Cliente atualizado com sucesso." _(RF06)_
6. **Validação** — limpar o nome e salvar → "Informe o nome do cliente."; digitar e-mail inválido → "Informe um e-mail válido." _(RF12)_
7. **DELETE** — selecionar o cliente, excluir, confirmar no diálogo → removido da tabela. _(RF07)_
8. **Agendamentos** — criar um agendamento para um cliente, escolher status; mostrar a coluna status colorida. Tentar horário `25:00` → mensagem de formato inválido.
9. **SELECT + UPDATE + DELETE de agendamento** — repetir o ciclo 3/5/7 na tela de agendamentos. _(RF08–RF11)_
10. **Isolamento (opcional, se houver segundo usuário)** — logar com outro usuário e mostrar que os clientes/agendamentos do primeiro não aparecem. _(RB01)_

> Se algum passo não estiver funcionando no momento da apresentação, não demonstre-o — referencie o teste de integração correspondente, que é evidência executável.
