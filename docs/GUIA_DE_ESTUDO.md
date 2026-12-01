# 📚 GUIA DE ESTUDO — Projeto CORA

> Documento de referência para a defesa: explica **toda** tecnologia, API e
> biblioteca usada no projeto, com exemplos reais do código e onde cada uma
> aparece. Feito para quem domina "o básico do básico" — nada aqui é
> decorative: tudo está no código.

---

## Índice

1. [Visão geral da arquitetura](#1-visão-geral-da-arquitetura)
2. [Java — conceitos da linguagem usados](#2-java--conceitos-da-linguagem-usados)
3. [Exceções (Exception)](#3-exceções-exception)
4. [API java.time (datas e horas)](#4-api-javatime-datas-e-horas)
5. [API de Streams (Java funcional)](#5-api-de-streams-java-funcional)
6. [JavaFX (parte visual)](#6-javafx-parte-visual)
7. [JDBC (acesso ao banco)](#7-jdbc-acesso-ao-banco)
8. [PostgreSQL (banco de dados)](#8-postgresql-banco-de-dados)
9. [BCrypt (segurança de senhas)](#9-bcrypt-segurança-de-senhas)
10. [JUnit (testes)](#10-junit-testes)
11. [Maven (build)](#11-maven-build)
12. [Padrões de projeto usados](#12-padrões-de-projeto-usados)
13. [Mapa rápido: o que está em cada arquivo](#13-mapa-rápido-o-que-está-em-cada-arquivo)
14. [Perguntas prováveis e respostas prontas](#14-perguntas-prováveis-e-respostas-prontas)

---

## 1. Visão geral da arquitetura

O projeto segue o padrão **MVC** (Model-View-Controller) com uma camada
extra de acesso a dados (DAO):

```
┌─────────────────────────────────────────────────────────┐
│  VIEW (FXML + CSS)          Login.fxml, Dashboard.fxml  │
│                             Clientes.fxml, Agendamentos │
├─────────────────────────────────────────────────────────┤
│  CONTROLLER                 LoginController,            │
│  (valida, navega)           DashboardController,        │
│                             ClientesController,         │
│                             AgendamentosController      │
├─────────────────────────────────────────────────────────┤
│  MODEL (POJOs)              Usuario, Cliente,           │
│                             Agendamento                 │
├─────────────────────────────────────────────────────────┤
│  DAO (único lugar com SQL)  UsuarioDAO, ClienteDAO,     │
│                             AgendamentoDAO              │
├─────────────────────────────────────────────────────────┤
│  DATABASE (conexão)         Conexao → db.properties     │
│                             → JDBC → PostgreSQL         │
└─────────────────────────────────────────────────────────┘
```

**Por que separar?** Se amanhã o banco mudar de PostgreSQL para MySQL,
só a camada DAO muda. Se a tela mudar de JavaFX para Web, só a view
muda. As outras camadas nem ficam sabendo.

---

## 2. Java — conceitos da linguagem usados

### 2.1 POJO (Plain Old Java Object)

Classe simples: atributos privados + getters/setters + construtores.
São os **models**: `Usuario`, `Cliente`, `Agendamento`.

```java
public class Cliente {
    private Integer idCliente;
    private String nome;
    // ... getters e setters
}
```

**Por que `Integer` e não `int`?** O `Integer` é um objeto e pode ser
`null`. O id do cliente é `null` até o registro ser gravado no banco —
com `int` (primitivo) não daria para representar "ainda não tem id".

### 2.2 Encapsulamento

Atributos `private` e acesso só por `get/set`. Assim o model controla
como seus dados são lidos e alterados.

### 2.3 Construtores sobrecarregados (overload)

Mesma classe com dois construtores de assinaturas diferentes:

```java
public Cliente() { }                                   // vazio
public Cliente(Integer idCliente, String nome, ...) { } // completo
```

### 2.4 Herança

Usada no JavaFX: `public class MainApp extends Application` — a classe
herda o comportamento do framework e sobrescreve `start(Stage)`.

### 2.5 Anotações (@)

Marcadores que instruções dão ao framework/compilador:

| Anotação    | Onde               | Significado                                            |
| ----------- | ------------------ | ------------------------------------------------------ |
| `@FXML`     | controllers        | permite ao FXMLLoader injetar o componente no atributo |
| `@Override` | MainApp, TableCell | indica que o método sobrescreve um da superclasse      |
| `@Test`     | CrudIntegracaoTest | marca o método como teste do JUnit                     |

### 2.6 Interface e classe anônima

A `StringConverter<Cliente>` do ComboBox é uma **interface** implementada
inline (classe anônima) — criamos o objeto na hora:

```java
campoCliente.setConverter(new StringConverter<Cliente>() {
    @Override public String toString(Cliente c) { return c.getNome(); }
    @Override public Cliente fromString(String s) { return null; }
});
```

**Para que serve?** O ComboBox guarda objetos `Cliente`, mas precisa
mostrar texto na tela — o converter traduz objeto → texto.

### 2.7 Expressão lambda

Função sem nome, sintaxe `parâmetro -> expressão`:

```java
.filter(a -> a.getData().equals(hoje))       // 1 parâmetro, retorna boolean
.addListener((obs, antigo, novo) -> ...)     // 3 parâmetros
.map(Cliente::getNome)                       // method reference (lambda curta)
```

### 2.8 switch com setas (Java 14+)

```java
switch (status) {
    case "PENDENTE"  -> setStyle("-fx-text-fill: #987326;");
    case "CANCELADO" -> setStyle("-fx-text-fill: #8B2635;");
    default          -> setStyle("");
}
```

Mais enxuto que o switch clássico (sem `break`).

### 2.9 Operador ternário

`condição ? valorSeTrue : valorSeFalse`

```java
cliente.setTelefone(telefone.isEmpty() ? null : telefone);
```

### 2.10 Coleções

- **`List<T>`** (interface) / **`ArrayList<T>`** (implementação): lista
  ordenada, é o que os DAOs retornam.
- **`Map<K,V>`** / **`HashMap<K,V>`**: dicionário chave→valor. No
  Dashboard, cache `idCliente → nome`:
  ```java
  nomesClientes.put(cliente.getIdCliente(), cliente.getNome()); // grava
  nomesClientes.getOrDefault(idCliente, "Cliente não encontrado"); // lê
  ```
- **`ObservableList<T>`** (JavaFX): lista que **avisa a TableView quando
  muda** — é por isso que a tabela atualiza sozinha depois de
  `agendamentos.setAll(...)`.
  ```java
  FXCollections.observableArrayList() // cria
  ```

---

## 3. Exceções (Exception)

### 3.1 Hierarquia

```
Throwable
├── Error                    (não trate: erros graves da JVM)
└── Exception                (checked — compilador OBRIGA a tratar)
    └── RuntimeException    (unchecked — compilador NÃO obriga)
        ├── IllegalArgumentException
        ├── NullPointerException
        └── DateTimeException → DateTimeParseException
```

- **Checked** (verificada): o compilador exige `throws` na assinatura ou
  `try/catch`. Ex.: `SQLException`, `IOException`, `FileNotFoundException`.
- **Unchecked** (não verificada): herda de `RuntimeException`. Não precisa
  declarar. Ex.: `DateTimeParseException`, `IllegalArgumentException`.

### 3.2 Como o projeto usa cada uma

| Exceção                    | Tipo                           | Onde                                                  | Como tratamos                                                       |
| -------------------------- | ------------------------------ | ----------------------------------------------------- | ------------------------------------------------------------------- |
| `SQLException`             | checked                        | DAOs (SQL falha, FK violada)                          | DAO declara `throws`; controller captura e mostra mensagem amigável |
| `IOException`              | checked                        | `Conexao` (db.properties), `FXMLLoader.load()`        | mesmo padrão                                                        |
| `FileNotFoundException`    | checked (filha de IOException) | `Conexao` lança quando o properties não existe        | mensagem explícita                                                  |
| `DateTimeParseException`   | unchecked                      | `LocalTime.parse` do horário                          | catch proposital → mensagem de validação na tela                    |
| `IllegalArgumentException` | unchecked                      | senha < 8 caracteres, chave faltando no db.properties | lançada de propósito — erro de quem CHAMA, não do ambiente          |

### 3.3 As três ferramentas de tratamento

**a) try/catch** — captura e reage:

```java
try {
    horario = LocalTime.parse(texto, FORMATO_HORARIO);
} catch (DateTimeParseException e) {
    mostrarMensagem("Informe um horário válido no formato HH:mm.");
}
```

**b) throws** — propaga para quem chamou decidir:

```java
public void inserir(Cliente cliente) throws SQLException, IOException
```

**c) try-with-resources** — fecha recursos automaticamente (o destaque
do projeto):

```java
try (Connection conexao = Conexao.conectar();
     PreparedStatement stmt = conexao.prepareStatement(sql)) {
    // ... usa os recursos
}   // ← aqui eles são fechados sozinhos, na ordem inversa,
    //    mesmo se uma exceção estourar no meio
```

Sem isso, teríamos de chamar `.close()` num bloco `finally` para cada
recurso — e esquecer um causaria vazamento de conexão.

**d) finally** — bloco que roda sempre (com ou sem exceção). No projeto:

- `CrudIntegracaoTest`: garante a limpeza dos dados de teste;
- `ConfigurarSenhasIniciais`: zera o array da senha da memória
  (`Arrays.fill(senha, '\0')`).

### 3.4 Resposta pronta para a defesa

> "Eu trabalho com as duas categorias. As **checked** — `SQLException` e
> `IOException` — são propagadas pelos DAOs com `throws` e tratadas nos
> controllers, que transformam o erro em mensagem amigável na tela. As
> **unchecked** — `IllegalArgumentException` e `DateTimeParseException` —
> eu lanço ou capturo para erros de validação, porque são fluxo esperado
> do usuário, não falha de ambiente. E todos os recursos de banco são
> abertos com **try-with-resources**, que fecha a conexão automaticamente
> mesmo em caso de exceção."

---

## 4. API java.time (datas e horas)

API moderna do Java 8+ que substituiu `Date`/`Calendar`.

| Classe              | Representa                            | Coluna no banco |
| ------------------- | ------------------------------------- | --------------- |
| `LocalDate`         | data sem hora e sem fuso (2025-12-01) | `DATE`          |
| `LocalTime`         | hora do dia sem data (15:30)          | `TIME`          |
| `DateTimeFormatter` | define formato de exibição/parse      | —               |

### Onde aparece

**No model** (`Agendamento`):

```java
private LocalDate data;
private LocalTime horario;
```

**No controller** (formatar e validar):

```java
private static final DateTimeFormatter FORMATO_DATA    = DateTimeFormatter.ofPattern("dd/MM/yyyy");
private static final DateTimeFormatter FORMATO_HORARIO = DateTimeFormatter.ofPattern("HH:mm");

LocalTime.parse("15:30", FORMATO_HORARIO); // texto → objeto (lança DateTimeParseException se inválido)
agendamento.getData().format(FORMATO_DATA); // objeto → "01/12/2025"
```

**No DAO** (conversão java.time ↔ java.sql — o JDBC clássico só fala
java.sql):

```java
stmt.setDate(1, java.sql.Date.valueOf(agendamento.getData()));     // LocalDate → java.sql.Date
resultado.getDate("data").toLocalDate();                            // java.sql.Date → LocalDate
stmt.setTime(2, java.sql.Time.valueOf(agendamento.getHorario()));   // LocalTime → java.sql.Time
resultado.getTime("horario").toLocalTime();                         // java.sql.Time → LocalTime
```

**Comparação de datas** (Dashboard):

```java
LocalDate hoje = LocalDate.now();
boolean futuro = !a.getData().isBefore(hoje);   // é hoje ou depois?
a.getData().equals(hoje);                       // é exatamente hoje?
```

---

## 5. API de Streams (Java funcional)

Forma declarativa de processar coleções — em vez de `for` com `if`
acumulando em variável, você encadeia a **intenção**.

### Operações usadas no projeto

| Operação                        | O que faz                      | Onde                          |
| ------------------------------- | ------------------------------ | ----------------------------- |
| `.stream()`                     | abre o fluxo sobre a lista     | todos                         |
| `.filter(p -> ...)`             | mantém só quem passa no teste  | dashboard, controllers, teste |
| `.map(Cliente::getNome)`        | transforma cada elemento       | AgendamentosController        |
| `.findFirst()`                  | pega o primeiro que passou     | busca de cliente por id       |
| `.orElse(valor)`                | valor padrão se nada achou     | idem                          |
| `.count()`                      | conta quantos passaram         | indicadores do dashboard      |
| `.limit(5)`                     | corta os 5 primeiros           | "próximos atendimentos"       |
| `.collect(Collectors.toList())` | volta o fluxo para List        | idem                          |
| `.noneMatch(p -> ...)`          | true se NINGUÉM passa no teste | teste de isolamento           |

### Exemplo 1 — indicador "atendimentos de hoje" (DashboardController)

```java
long quantidadeHoje = agendamentos.stream()
    .filter(a -> a.getData().equals(hoje))
    .filter(a -> !"CANCELADO".equals(a.getStatus()))
    .count();
```

Equivalente com `for` (para comparar na defesa):

```java
long quantidadeHoje = 0;
for (Agendamento a : agendamentos) {
    if (a.getData().equals(hoje) && !"CANCELADO".equals(a.getStatus())) {
        quantidadeHoje++;
    }
}
```

### Exemplo 2 — resolver o nome do cliente a partir do id

```java
String nome = clientes.stream()
    .filter(c -> c.getIdCliente().equals(idCliente)) // acha o cliente
    .map(Cliente::getNome)                            // extrai o nome
    .findFirst()                                      // pega o primeiro
    .orElse("Cliente não encontrado");                // fallback
```

### Exemplo 3 — teste de isolamento (CrudIntegracaoTest)

```java
assertTrue(clientesDoOutroUsuario.stream()
    .noneMatch(c -> c.getIdCliente().equals(idClienteTeste)));
// "NENHUM cliente do outro usuário é o meu cliente" → isolamento OK
```

---

## 6. JavaFX (parte visual)

Framework de interface gráfica. A tela é **declarativa** (XML) e o
comportamento fica no controller Java.

### 6.1 FXML — a tela em XML

Cada tela é um arquivo `.fxml` em `src/main/resources/br/com/cora/view/`.
Dois atributos conectam o XML ao Java:

```xml
<VBox fx:controller="br.com.cora.controller.LoginController" ...>
    <TextField fx:id="campoUsuario" ... />
    <Button onAction="#entrar" text="Entrar" />
</VBox>
```

- `fx:controller` → qual classe Java controla a tela;
- `fx:id` → nome pelo qual o componente será injetado no controller;
- `onAction="#entrar"` → qual método rodar quando o botão for clicado.

### 6.2 FXMLLoader e a injeção @FXML

```java
FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/cora/view/Login.fxml"));
Parent painel = loader.load();                          // carrega a árvore de componentes
LoginController c = loader.getController();             // pega o controller criado
```

No controller, o FXMLLoader injeta cada componente marcado:

```java
@FXML private TextField campoUsuario;   // ← é o fx:id="campoUsuario" do XML
```

### 6.3 Cena e palco (Scene / Stage)

- **Stage** = a janela (o "palco").
- **Scene** = o conteúdo da janela num momento.
- Trocar de tela = trocar a Scene do Stage:

```java
Stage stage = (Stage) campoUsuario.getScene().getWindow();
stage.setScene(new Scene(painel, 1000, 650));
```

**Componentes usados:** `TextField`, `PasswordField` (esconde a senha),
`TextArea`, `Label`, `Button`, `DatePicker` (calendário pronto para
escolher data), `ComboBox` (lista suspensa), `TableView` + `TableColumn`
(tabela), `Alert` (diálogo modal), `StackPane`/`VBox` (contêineres de
layout).

### 6.4 TableView — como a tabela é alimentada

```java
// 1. Configura de onde cada coluna tira o valor
colunaNome.setCellValueFactory(new PropertyValueFactory<>("nome"));

// 2. Aponta a tabela para a lista observável
tabelaClientes.setItems(clientes);   // clientes é ObservableList<Cliente>

// 3. Qualquer mudança na lista redesenha a tabela automaticamente
clientes.setAll(clienteDAO.listarPorUsuario(idUsuario));
```

Colunas "calculadas" usam lambda + `ReadOnlyStringWrapper` (ex.: data
formatada em pt-BR em vez do formato ISO):

```java
colunaData.setCellValueFactory(dados ->
    new ReadOnlyStringWrapper(dados.getValue().getData().format(FORMATO_DATA)));
```

### 6.5 CellFactory — personalizar a célula

Na coluna de status, cada célula é colorida conforme o valor:

```java
colunaStatus.setCellFactory(coluna -> new TableCell<Agendamento, String>() {
    @Override protected void updateItem(String status, boolean vazio) {
        ...
        case "CONFIRMADO" -> setStyle("-fx-text-fill: #3E6E64; -fx-font-weight: bold;");
        case "CANCELADO"  -> setStyle("-fx-text-fill: #8B2635; -fx-font-weight: bold;");
    }
});
```

### 6.6 Listener — reagir a eventos

Clicar numa linha da tabela preenche o formulário (modo edição):

```java
tabelaClientes.getSelectionModel().selectedItemProperty()
    .addListener((observacao, anterior, selecionado) -> preencherFormulario(selecionado));
```

### 6.7 Alert (diálogos)

```java
Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
confirmacao.setHeaderText("Deseja realmente excluir este cliente?");
Optional<ButtonType> resposta = confirmacao.showAndWait(); // espera a escolha
if (resposta.isPresent() && resposta.get() == ButtonType.OK) { ... }
```

### 6.8 Navegação no projeto

1. `MainApp` (ponto de entrada) carrega `Login.fxml`.
2. Login OK → `LoginController` troca a **Scene** para o Dashboard e
   passa o `Usuario` autenticado (`controller.setUsuario(usuario)`).
3. Dashboard → os botões carregam Clientes/Agendamentos **dentro** de um
   `StackPane` central, sem trocar de janela:
   ```java
   conteudoCentral.getChildren().setAll(tela);
   ```

### 6.9 CSS

`src/main/resources/br/com/cora/css/cora.css`, ligado no FXML com
`stylesheets="@../css/cora.css"` — mesma sintaxe do CSS web
(`-fx-text-fill`, `-fx-background-color` etc.).

### 6.10 JavaFX Application Thread

A interface roda numa thread própria. Todo o código dos controllers roda
nela — por isso não usamos threads manuais (evita problemas de
concorrência na UI).

---

## 7. JDBC (acesso ao banco)

API padrão do Java para conversar com banco relacional.

### 7.1 Fluxo completo (é sempre este padrão)

```java
// 1. Conexão
Connection conexao = Conexao.conectar();

// 2. SQL com placeholders "?" — NUNCA concatenar o valor digitado
String sql = "SELECT * FROM cliente WHERE id_usuario = ?";
PreparedStatement stmt = conexao.prepareStatement(sql);

// 3. Associar valores por índice (1-based)
stmt.setInt(1, idUsuario);

// 4. Executar
ResultSet resultado = stmt.executeQuery();   // SELECT
stmt.executeUpdate();                        // INSERT/UPDATE/DELETE (devolve nº de linhas)

// 5. Ler o resultado (só para SELECT)
while (resultado.next()) {                   // avança linha a linha
    resultado.getInt("id_cliente");
    resultado.getString("nome");
}
```

### 7.2 PreparedStatement — a defesa contra SQL Injection

Se o SQL fosse montado com concatenação, um usuário malicioso digitando
`' OR '1'='1` no campo mudaria o comando. Com `?` + `setXxx`, o valor
**só é tratado como dado**, nunca como código SQL.

### 7.3 db.properties (configuração externa)

```properties
db.url=jdbc:postgresql://localhost:5432/cora_java
user=postgres
password=****
```

- `jdbc:postgresql` → protocolo do driver; `localhost:5432` → servidor e
  porta padrão do PostgreSQL; `cora_java` → nome do banco.
- O `Conexao` lê com `Properties.getProperty(...)`, valida as chaves e
  chama `DriverManager.getConnection(url, user, password)`.
- **Por que arquivo externo?** Não compilar credencial dentro do código e
  poder trocar de banco sem recompilar. E está no `.gitignore` para não
  subir ao GitHub.

### 7.4 executeUpdate() > 0

Para UPDATE/DELETE, `executeUpdate()` devolve o **número de linhas
afetadas**. O DAO usa isso para dizer se a operação foi do dono:
`WHERE id_cliente = ? AND id_usuario = ?` — se o registro for de outro
usuário, 0 linhas mudam e o método devolve `false`.

---

## 8. PostgreSQL (banco de dados)

### 8.1 Modelo (3 tabelas, relacionamentos 1:N)

```
usuario (1) ──< cliente (1) ──< agendamento
                    └──────────────< (FK composta!)
```

- `usuario 1:N cliente` — todo cliente tem um dono (`id_usuario`).
- `cliente 1:N agendamento` — via FK.
- **FK COMPOSTA** em `agendamento`: `(id_cliente, id_usuario)` referencia
  `cliente(id_cliente, id_usuario)`. Garante no **banco** que só se agenda
  cliente próprio — o isolamento tem duas camadas: o WHERE no DAO (código)
  e a FK composta (banco). O teste prova: tentar agendar cliente alheio →
  PostgreSQL rejeita com `SQLState 23503`.

### 8.2 Recursos SQL usados

| Recurso                                       | Onde                                                             |
| --------------------------------------------- | ---------------------------------------------------------------- |
| `SERIAL / GENERATED ALWAYS AS IDENTITY`       | ids automáticos (o banco gera; por isso o id vai null no INSERT) |
| `CHECK` na coluna status                      | só aceita PENDENTE, CONFIRMADO, REALIZADO, CANCELADO, FALTA      |
| `UNIQUE` no email                             | impede dois usuários com o mesmo login                           |
| `NOT NULL`                                    | campos obrigatórios (ex.: nome do cliente)                       |
| `ORDER BY data, horario`                      | lista ordenada para o dashboard                                  |
| Scripts `schema.sql` (DDL) e `data.sql` (DML) | `src/main/resources/database/`                                   |

### 8.3 Arquitetura cliente-servidor

O PostgreSQL é um **servidor** rodando na porta 5432; a aplicação Java é
um **cliente** que abre conexões via JDBC. Cada operação abre uma conexão
nova (sem pool — escopo do projeto) e fecha com try-with-resources.

---

## 9. BCrypt (segurança de senhas)

Biblioteca `jbcrypt 0.4` (Maven) para **nunca** gravar senha em texto puro.

```java
// GRAVAÇÃO: gera hash com salt aleatório, fator de custo 12 (2^12 iterações)
String hash = BCrypt.hashpw(senha, BCrypt.gensalt(12));

// VERIFICAÇÃO: recalcula com o salt embutido no hash e compara
boolean ok = BCrypt.checkpw(senhaDigitada, hashDoBanco);
```

**Conceitos-chave:**

- **Hash** = transformação de mão única: do hash não se recupera a senha.
- **Salt** = valor aleatório embutido no hash → a MESMA senha gera hashes
  DIFERENTES em dois usuários → derrota tabelas "rainbow" (tabelas de
  hashes pré-computados).
- **Fator de custo 12** = o cálculo é propositalmente lento (~250ms),
  tornando ataques de força bruta caros.
- **checkpw** compara em tempo constante → evita ataques de timing.

**No projeto:** `UsuarioDAO.inserirComSenha()` valida a política (mín. 8
caracteres), gera o hash e grava só o hash na coluna `senha_hash`. O
model `Usuario` nem expõe a senha original — só `getSenhaHash()`.

---

## 10. JUnit (testes)

### 10.1 JUnit 4

```java
import org.junit.Test;
import static org.junit.Assert.*;

@Test
public void deveTestarCrudEIsolamentoDosClientes() throws Exception {
    assertTrue(condicao);      // falha se for false
    assertFalse(condicao);     // falha se for true
    assertEquals(esperado, real);
    assertNotNull(objeto);
    fail("mensagem");          // reprova na hora (usado no "caminho de erro obrigatório")
}
```

### 10.2 Teste de INTEGRAÇÃO (não unitário)

- **Unitário** isolaria uma classe com mocks (objetos falsos).
- **Integração** exercita a pilha real: DAO → JDBC → PostgreSQL → regras
  de FK. Sem nenhum mock — exige o banco rodando.

O `CrudIntegracaoTest` simula a vida de 2 usuários: cadastra, tenta
acessar dados alheios (deve falhar), o dono opera com sucesso, e no
`finally` limpa tudo (não suja o banco, mesmo se um assert falhar no
meio). O caso 8 captura a `SQLException` e **exige** `SQLState 23503`
(violation de FK) — prova de que o banco protege o isolamento.

---

## 11. Maven (build)

Ferramenta que gerencia dependências e o ciclo de build. Tudo vem do
`pom.xml`.

### 11.1 O que o pom.xml declara

- **Dependências** (baixadas do repositório Maven Central):
  - `org.openjfx:javafx-*:21` — JavaFX (controls, fxml)
  - `org.postgresql:postgresql` — driver JDBC do PostgreSQL
  - `org.mindrot:jbcrypt:0.4` — BCrypt
  - `junit:junit:4.13.2` (scope test) — só em testes
- **Plugins**:
  - `maven-compiler-plugin 3.13.0` — compila com Java 21
  - `javafx-maven-plugin` — roda a aplicação com `mvn javafx:run`

### 11.2 Comandos

| Comando          | Faz                        |
| ---------------- | -------------------------- |
| `mvn clean`      | apaga a pasta `target/`    |
| `mvn test`       | compila e roda os testes   |
| `mvn clean test` | compila do zero e testa    |
| `mvn javafx:run` | executa a aplicação JavaFX |
| `mvn compile`    | só compila                 |

### 11.3 target/

Pasta de **saída do build**: `.class` compilados (`target/classes`),
resources copiados, relatórios de teste (`surefire-reports`). É
regenerável a qualquer momento → por isso está no `.gitignore`.

---

## 12. Padrões de projeto usados

| Padrão                           | Onde                     | O que resolve                                                                         |
| -------------------------------- | ------------------------ | ------------------------------------------------------------------------------------- |
| **MVC**                          | visão geral              | separa tela / controle / dados                                                        |
| **DAO** (Data Access Object)     | os 3 DAOs                | único lugar com SQL; controllers nunca montam query                                   |
| **Camada de serviço de conexão** | `Conexao`                | centraliza abertura de conexão + leitura do properties                                |
| **POJO / JavaBean**              | models                   | objetos de dados com getters/setters                                                  |
| **Formulário dual-mode**         | salvar() dos controllers | o mesmo formulário serve para inserir (nada selecionado) e editar (linha selecionada) |

---

## 13. Mapa rápido: o que está em cada arquivo

```
src/main/java/br/com/cora/
├── MainApp.java                  ponto de entrada JavaFX (carrega Login)
├── App.java                      utilitário: testa a conexão com isValid(5)
├── ConfigurarSenhasIniciais.java console: define senhas BCrypt iniciais
├── controller/
│   ├── LoginController.java      autentica e troca de Scene
│   ├── DashboardController.java  indicadores + navegação (hub)
│   ├── ClientesController.java   CRUD de clientes (RF04–RF07)
│   └── AgendamentosController.java CRUD de agendamentos (RF08–RF11)
├── model/
│   ├── Usuario.java              profissional (login = email único)
│   ├── Cliente.java              cliente de um usuário (1:N)
│   └── Agendamento.java          atendimento (FK composta com cliente)
├── dao/
│   ├── UsuarioDAO.java           CRUD + autenticar() com BCrypt
│   ├── ClienteDAO.java           CRUD sempre filtrado por id_usuario
│   └── AgendamentoDAO.java       CRUD + conversão java.time ↔ java.sql
└── database/
    └── Conexao.java              lê db.properties e abre a conexão

src/main/resources/br/com/cora/
├── view/    *.fxml               telas declarativas (XML)
└── css/cora.css                  estilo visual

src/main/resources/database/
├── schema.sql                    DDL (cria tabelas)
├── data.sql                      DML (dados de demonstração, re-executável)
└── db.properties                 credenciais (FORA do git)

src/test/java/br/com/cora/
├── AppTest.java                  teste mínimo
└── CrudIntegracaoTest.java       teste de integração CRUD + isolamento
```

---

## 14. Perguntas prováveis e respostas prontas

**"Como funciona o tratamento de exceções no seu projeto?"**
→ Seção 3.4 (resposta pronta lá em cima).

**"Como você fez a parte visual?"**
→ "As telas são FXML — XML que descreve botões, tabelas e campos. Cada
componente tem um `fx:id` e o FXMLLoader injeta nos atributos `@FXML` do
controller; os botões chamam os métodos via `onAction`. O estilo vem de
um CSS próprio com as cores da marca. A navegação troca a Scene do Stage
no login e, dentro do Dashboard, troca o conteúdo de um StackPane sem
trocar de janela. Usei DatePicker para data, ComboBox com StringConverter
para mostrar só o nome do cliente, e cellFactory para colorir o status na
tabela." (detalhes na seção 6)

**"O que é Stream e onde usou?"**
→ Seção 5 — citar os indicadores do dashboard (filter + count), a busca
de cliente por id (filter + map + findFirst + orElse) e o noneMatch do
teste de isolamento.

**"Como evita SQL Injection?"** → PreparedStatement com `?` (seção 7.2).

**"Como guarda a senha?"** → BCrypt com salt e fator 12; nunca texto
puro (seção 9).

**"Como garante que um usuário não vê dados do outro?"** → Duas camadas:
WHERE `id_usuario = ?` em todas as queries do DAO + FK composta no banco,
provada pelo teste com SQLState 23503 (seção 8.1).

**"O que é try-with-resources?"** → Fecha Connection/Statement/ResultSet
automaticamente, na ordem inversa, mesmo com exceção (seção 3.3c).

**"Por que LocalDate e não Date?"** → java.time representa exatamente o
que a coluna significa (data pura, sem fuso), e converte de/para
java.sql sem ambiguidade (seção 4).

**"O que é o target?"** → Pasta de saída do Maven; regenerável; fora do
git (seção 11.3).

**"Unitário ou de integração?"** → Integração: banco real, sem mock;
finally garante limpeza (seção 10.2).

---

_Última atualização: 01/12/2025 — véspera da apresentação. Boa sorte! 🍀_
