# Perguntas e Respostas — Defesa do CORA

> Cada resposta tem: **resposta curta** (oral), **aprofundamento técnico** e **evidência no projeto**. Quando algo não está implementado, está sinalizado como _verificação pendente_.

---

## A. Modelagem e Orientação a Objetos

**1. Por que você criou essas classes (Usuario, Cliente, Agendamento)?**

- **Curta:** Porque são as três entidades do domínio — cada tabela virou uma classe que carrega seus dados.
- **Aprofundado:** São POJOs: atributos privados + getters/setters + construtores. Não têm lógica de persistência (isso está nos DAOs) nem de interface (nos controllers). Essa separação permite que cada camada evolua isolada.
- **Evidência:** `model/Usuario.java`, `model/Cliente.java`, `model/Agendamento.java` (Javadoc de classe mapeia atributo→coluna).

**2. Como uma tabela se transforma em uma classe?**

- **Curta:** Tabela→classe, coluna→atributo, tipo SQL→tipo Java, linha→objeto.
- **Aprofundado:** A conversão é manual: no SELECT, cada `resultado.getXxx("coluna")` alimenta o construtor completo. Em INSERT é o inverso: cada atributo alimenta um parâmetro do PreparedStatement. Uma linha do `ResultSet` corresponde a um objeto; uma consulta inteira, a uma `List`.
- **Evidência:** `ClienteDAO.listarPorUsuario()` (linhas do while) e `ClienteDAO.inserir()` (setString/setInt).

**3. O que representa cada atributo?**

- **Curta:** Cada atributo é uma coluna da tabela correspondente.
- **Aprofundado:** Em `Agendamento`: `data` é a coluna `data` (DATE), `status` a coluna `status` (VARCHAR com CHECK), `idUsuario`/`idCliente` são as FKs. Os Javadocs das classes models documentam esse mapeamento atributo por atributo.
- **Evidência:** Javadocs em `model/*.java`.

**4. Por que utilizar encapsulamento?**

- **Curta:** Para proteger os dados: ninguém altera um atributo direto, sempre via setter controlado.
- **Aprofundado:** Com atributos privados, se amanhã `setStatus` precisar validar os 5 valores do CHECK, mudo num lugar só. Além disso, o encapsulamento deixa a classe "fechada" para a interface: os controllers não conhecem os campos internos, só o contrato público.
- **Evidência:** Todos os atributos de `model/*.java` são `private` com acessores públicos.

**5. Qual é a função dos construtores?**

- **Curta:** Garantir que o objeto nasça completo e válido.
- **Aprofundado:** O projeto usa dois padrões: construtor vazio (montagem campo a campo, necessário para POJOs/JavaBeans) e construtor completo, na MESMA ordem das colunas do SELECT do DAO — é nele que o `ResultSet` vira objeto. O construtor de `Usuario` propositalmente não recebe `senhaHash`: o hash não precisa circular pela interface.
- **Evidência:** `Usuario.java` (Javadoc dos construtores), `ClienteDAO.listarPorUsuario()`.

**6. Qual a diferença entre classe e objeto?**

- **Curta:** Classe é o molde; objeto é a instância em memória.
- **Aprofundado:** `Cliente` (classe) define o formato; cada linha da tabela `cliente` virou, em tempo de execução, um objeto `Cliente` distinto dentro da `ObservableList<Cliente>` da tela — a TableView exibe uma coleção de objetos, não registros.
- **Evidência:** `ClientesController.clientes` (ObservableList) alimentando `tabelaClientes`.

**7. Como você representou os relacionamentos entre entidades?**

- **Curta:** No banco, por chaves estrangeiras; em Java, por atributos que guardam o id do registro relacionado.
- **Aprofundado:** `Cliente` tem `idUsuario`; `Agendamento` tem `idUsuario` e `idCliente`. Não guardo referências a objetos `Usuario`/`Cliente` — só identificadores. Para "nomear" o relacionamento na tela, consulto a lista de clientes e resolvo o nome pelo id (coluna Cliente do Dashboard e de Agendamentos).
- **Evidência:** `DashboardController.nomesClientes` + `obterNomeCliente()`; `AgendamentosController` (cellFactory da colunaCliente).

**8. Por que os atributos são Integer e não int?**

- **Curta:** Porque o valor pode não existir ainda — `null` até o banco gerar o id.
- **Aprofundado:** `int` nunca é null; ao cadastrar, o id é null e o banco gera via IDENTITY. Com `Integer`, dá para testar `getIdUsuario() == null` e decidir fluxo (ex.: `atualizarPainel()` só roda se o id não for null). Custo: risco de NullPointerException se desembrulhar sem checar — por isso os controllers sempre testam null antes.
- **Evidência:** `DashboardController.atualizarPainel()` (linha do `usuario.getIdUsuario() == null`).

---

## B. Banco de dados

**9. O que é chave primária?**

- **Curta:** O identificador único de cada linha da tabela.
- **Aprofundado:** No CORA, todas as PKs são `INTEGER GENERATED ALWAYS AS IDENTITY` — o PostgreSQL gera o valor e recusa até que a aplicação tente fornecer um. Isso elimina colisão de ids.
- **Evidência:** `schema.sql` (`id_usuario`, `id_cliente`, `id_agendamento`).

**10. O que é chave estrangeira?**

- **Curta:** Coluna que aponta para a PK de outra tabela, criando o vínculo.
- **Aprofundado:** As três FKs do CORA garantem que não existe cliente sem usuário nem agendamento sem usuário/cliente. O banco **rejeita** INSERT/UPDATE/DELETE que viole o vínculo (erro 23503).
- **Evidência:** `schema.sql` (`fk_cliente_usuario`, `fk_agendamento_usuario`, `fk_agendamento_cliente_usuario`).

**11. O que é cardinalidade 1:N?**

- **Curta:** Um registro do lado 1 se relaciona com vários do lado N.
- **Aprofundado:** Um usuário tem vários clientes; um usuário tem vários agendamentos; um cliente tem vários agendamentos. A convenção de modelagem: a FK fica sempre no lado N.
- **Evidência:** `schema.sql` + seção 3.1 de `docs/Especificacao_Cora.md`.

**12. Como você garantiu a integridade referencial?**

- **Curta:** Deixando o banco validar as FKs — e testando isso.
- **Aprofundado:** Três camadas: (1) FKs declaradas no DDL; (2) FK composta no agendamento, que impede vincular cliente de outro profissional; (3) CHECK de status. O `CrudIntegracaoTest` prova o item (2): a inserção indevida lança `SQLException` com `SQLState 23503` e o teste exige isso.
- **Evidência:** `schema.sql`; `CrudIntegracaoTest` (bloco "TESTAR INSERCAO COM CLIENTE DE OUTRO USUARIO").

**13. Por que uma chave estrangeira composta?**

- **Curta:** Para amarrar o agendamento ao par (cliente, dono do cliente) de uma vez.
- **Aprofundado:** Só a FK simples `id_cliente → cliente.id_cliente` permitiria agendar um cliente que pertence a outro usuário. Com `UNIQUE (id_cliente, id_usuario)` na tabela cliente e FK composta no agendamento, a coerência "cliente e agendamento têm o mesmo dono" é obrigatória no nível do banco, não depende da aplicação se lembrar de validar.
- **Evidência:** `schema.sql` (constraints `uq_cliente_id_usuario` e `fk_agendamento_cliente_usuario`).

**14. Como funciona o isolamento dos dados por usuário?**

- **Curta:** Toda consulta e todo UPDATE/DELETE levam o id do usuário logado no WHERE.
- **Aprofundado:** Os métodos dos DAOs recebem `idUsuario` como parâmetro e aplicam `WHERE id_usuario = ?`. Um `executeUpdate()` que não encontra linha pertencente ao usuário afeta 0 linhas e devolve `false`. No teste, outro usuário não consegue ler, atualizar nem excluir registros alheios.
- **Evidência:** todos os DAOs; `CrudIntegracaoTest` (passos 5, 8 e 9).

**15. O que é o CHECK de status e por que usá-lo?**

- **Curta:** Restrição que limita os valores aceitos na coluna.
- **Aprofundado:** `CHECK (status IN ('PENDENTE','CONFIRMADO','REALIZADO','CANCELADO','FALTA'))` — mesmo que a aplicação tenha um bug, o banco recusa status inválido. É "defesa em profundidade": o ComboBox da tela já limita as opções, e o CHECK cobre o caso da aplicação falhar.
- **Evidência:** `schema.sql` (`chk_agendamento_status`); ComboBox em `AgendamentosController.initialize()`.

**16. Para que servem os índices do schema?**

- **Curta:** Acelerar as consultas filtradas por id_usuario/id_cliente.
- **Aprofundado:** Todo `listarPorUsuario` faz `WHERE id_usuario = ?`; sem índice, o PostgreSQL varreria a tabela inteira. Os índices `idx_cliente_usuario`, `idx_agendamento_usuario` e `idx_agendamento_cliente` suportam exatamente esses filtros.
- **Evidência:** final do `schema.sql`.

**17. O que seria ON DELETE CASCADE e por que você NÃO usou?**

- **Curta:** Cascade excluiria os filhos junto; preferi bloquear e avisar o usuário.
- **Aprofundado:** Sem cascade, excluir um cliente com agendamentos gera erro de FK (23503). O `ClientesController.excluir()` captura isso e mostra "Verifique se existem agendamentos vinculados" — o usuário decide, em vez de perder agendamentos sem perceber. É uma decisão de negócio consciente (RB06).
- **Evidência:** `schema.sql` (FKs sem cascade); catch em `ClientesController.excluir()`.

---

## C. JDBC e DAO

**18. O que é JDBC?**

- **Curta:** A API padrão do Java para falar com bancos relacionais via SQL.
- **Aprofundado:** JDBC define interfaces (`Connection`, `PreparedStatement`, `ResultSet`); cada banco fornece o driver que as implementa — no CORA, o `postgresql` do Maven. O código nunca fala com o driver diretamente: usa `DriverManager.getConnection(url, user, senha)`.
- **Evidência:** `database/Conexao.java`; dependência `org.postgresql:postgresql` no `pom.xml`.

**19. O que é DAO e por que essa separação?**

- **Curta:** Data Access Object — classe que concentra o SQL de uma entidade.
- **Aprofundado:** Sem DAO, os controllers teriam SQL misturado com JavaFX: difícil de testar e duplicado. Com DAO, os controllers chamam `clienteDAO.atualizar(...)` e recebem `boolean`. O teste de integração usa os DAOs **sem abrir a interface** — prova do desacoplamento.
- **Evidência:** `dao/*.java`; `CrudIntegracaoTest` (usa os DAOs diretamente).

**20. Qual a diferença entre Statement e PreparedStatement?**

- **Curta:** PreparedStatement pré-compila o SQL com `?` e associa valores depois — seguro contra SQL injection.
- **Aprofundado:** Com `Statement` + concatenação, `"'; DROP TABLE cliente; --"` digitado no formulário viraria código. Com PreparedStatement, o driver envia o SQL e os parâmetros separadamente: o valor é tratado como dado, nunca como SQL. Bônus: o plano de execução pode ser reaproveitado pelo banco.
- **Evidência:** todos os métodos de `dao/*.java` usam `?` e `stmt.setXxx(índice, valor)`.

**21. Como os dados retornados pelo banco viram objetos?**

- **Curta:** Percorro o ResultSet linha a linha e chamo o construtor completo do model.
- **Aprofundado:** `while (resultado.next())` avança linha; `getInt`/`getString`/`getDate`/`getTime` leem colunas pelo NOME (mais seguro que índice); o objeto criado entra na lista. Em `AgendamentoDAO`, `getDate("data").toLocalDate()` converte `java.sql.Date`→`LocalDate`.
- **Evidência:** `ClienteDAO.listarPorUsuario()`, `AgendamentoDAO.listarPorUsuario()`.

**22. O que é ResultSet?**

- **Curta:** O cursor que aponta para as linhas devolvidas pela consulta.
- **Aprofundado:** Inicialmente posicionado antes da primeira linha; `next()` retorna `false` quando acaba. É um recurso que precisa ser fechado — no CORA ele vive dentro do try-with-resources do PreparedStatement.
- **Evidência:** `listarPorUsuario` em qualquer DAO.

**23. Por que try-with-resources?**

- **Curta:** Para fechar Connection/PreparedStatement/ResultSet automaticamente, mesmo com exceção.
- **Aprofundado:** Esses recursos vivem fora da memória Java (conexões de rede); esquecer de fechar vaza conexões até o PostgreSQL recusar novas. O try com parênteses fecha em ordem inversa de criação e substitui o `finally { close() }` manual. O `finally` clássico ainda aparece onde faz sentido: limpeza de dados no teste e zerar senha na memória em `ConfigurarSenhasIniciais`.
- **Evidência:** todos os métodos de DAO; `CrudIntegracaoTest.finally`; `ConfigurarSenhasIniciais` (`Arrays.fill`).

**24. Por que uma conexão nova por operação, e não um pool?**

- **Curta:** Simplicidade para o escopo do projeto; try-with-resources garante que ninguém vaza.
- **Aprofundado:** Pool (HikariCP) reutiliza conexões e é o padrão em produção, mas adiciona configuração. Como cada DAO abre/fecha em try-with-resources, o risco de vazamento está controlado. Limitação reconhecida: abrir conexão tem custo de rede a cada operação.
- **Evidência:** `Conexao.conectar()` chamado dentro de cada método de DAO.

**25. Onde ficam as credenciais do banco e por quê?**

- **Curta:** Em `database/db.properties`, fora do código-fonte.
- **Aprofundado:** Se o host/senha estivessem hardcoded, trocar de ambiente exigiria recompilar. No properties basta editar o arquivo. Limitação a declarar: a senha ainda está em texto dentro do properties e o arquivo está no repositório — em projeto real usaria variáveis de ambiente/segredos. _Verificação pendente: avaliar com a professora se devem entrar no .gitignore._
- **Evidência:** `src/main/resources/database/db.properties`.

---

## D. Exceptions

**26. O que é uma exceção?**

- **Curta:** Um objeto que sinaliza que algo inesperado aconteceu, quebrando o fluxo normal até ser tratada.
- **Aprofundado:** Toda exceção herda de `Throwable` → `Exception` (verificadas) ou `RuntimeException` (não verificadas). Lançar (`throw`) cria o objeto com stack trace; quem captura (`catch`) decide a reação: mensagem ao usuário, log, ou propagação.
- **Evidência:** o projeto usa todas as formas — lançar (`Conexao` lança FileNotFoundException), propagar (`throws` nos DAOs) e tratar (`catch` nos controllers).

**27. Diferença entre checked e unchecked exceptions?**

- **Curta:** Verificadas: o compilador exige try/catch ou throws. Não verificadas: não exige.
- **Aprofundado:** `SQLException` e `IOException` são verificadas — herdam de `Exception` sem passar por `RuntimeException`. `DateTimeParseException` (herda de `RuntimeException`) e `IllegalArgumentException` são não verificadas. Regra prática do projeto: falha de ambiente/externa = verificada (o chamador precisa decidir); erro de programação/validação = não verificada.
- **Evidência:** `throws SQLException, IOException` nos DAOs vs. `IllegalArgumentException` em `UsuarioDAO.validarSenha()` (sem throws).

**28. O que é SQLException?**

- **Curta:** A exceção do JDBC: qualquer falha ao falar com o banco.
- **Aprofundado:** Cobre desde conexão recusada até violações de restrição. O PostgreSQL informa o "motivo" no `getSQLState()`: `23503` = violação de FK, `23505` = unique. O teste de integração usa exatamente esse código para afirmar qual regra do banco foi violada — mostre isso se ela perguntar "como você sabe qual erro foi?".
- **Evidência:** `CrudIntegracaoTest` (`assertEquals("23503", e.getSQLState())`).

**29. try-catch vs throws — quando usar cada um?**

- **Curta:** Quem pode dar uma resposta útil ao usuário captura; quem não pode, propaga.
- **Aprofundado:** No CORA, DAOs propagam (`throws`) porque não têm interface; controllers capturam porque têm. Se o DAO capturasse, a mensagem ficaria presa na camada errada. É a pergunta "quem é o responsável por responder ao usuário?".
- **Evidência:** DAOs (`throws SQLException, IOException`) vs. `catch` em todos os controllers.

**30. Para que serve o finally?**

- **Curta:** Bloco que roda sempre — haja ou não exceção.
- **Aprofundado:** No projeto ele aparece com propósito real: no `CrudIntegracaoTest`, garante a limpeza dos registros de teste mesmo se um assert falhar no meio; em `ConfigurarSenhasIniciais`, zera o array da senha na memória. Nos DAOs, o papel do finally foi assumido pelo try-with-resources.
- **Evidência:** `CrudIntegracaoTest` (finally final), `ConfigurarSenhasIniciais`.

**31. O que acontece se a conexão com o banco falhar?**

- **Curta:** `SQLException` sobe, o controller captura e o usuário vê mensagem amigável; o sistema não quebra.
- **Aprofundado:** `Conexao.conectar()` lança; o DAO propaga; o controller captura `SQLException | IOException` e mostra "Não foi possível realizar o acesso. Verifique a conexão." (login) ou mensagens equivalentes por tela. O `e.printStackTrace()` mantém o detalhe técnico no console para diagnóstico.
- **Evidência:** `LoginController.entrar()` (catch final); mesmo padrão nos outros controllers.

**32. Por que não simplesmente ignorar uma exceção?**

- **Curta:** Porque o programa continuaria num estado inválido silenciosamente.
- **Aprofundado:** Um catch vazio esconderia, por exemplo, que o cliente NÃO foi salvo — o usuário acredita que sim e a agenda fica errada. O CORA sempre informa o usuário (Label/Alert) e registra o stack trace no console. Ressalva honesta: `printStackTrace` no console não é logging estruturado; um Logger seria melhor.
- **Evidência:** nenhum catch vazio no projeto; todos combinam mensagem + printStackTrace.

**33. Exceções capturadas mas não tratadas adequadamente? (autocrítica)**

- **Curta:** Sim — `printStackTrace` no console não é tratamento completo.
- **Aprofundado:** Em produção, o ideal é log estruturado + mensagem com código de referência. Outra fragilidade: em `Conexao`, chaves ausentes no `db.properties` geram `NullPointerException` opaca em vez de mensagem explicativa. Dizer isso à professora demonstra domínio, não fraqueza.
- **Evidência:** `Conexao.java` (sem validação das chaves); padrão de catch nos controllers.

**34. Erro de validação deveria ser exceção?**

- **Curta:** No formulário, não — é fluxo esperado, tratado com if + mensagem.
- **Aprofundado:** `ClientesController.salvar()` valida nome/tamanho/e-mail com `if` e mostra mensagem no Label; exceção aqui poluiria o fluxo. Já `UsuarioDAO.validarSenha()` lança `IllegalArgumentException` porque é um contrato da API (o chamador **deve** passar senha válida). `DateTimeParseException` do `LocalTime.parse` é capturada e virada em mensagem de validação.
- **Evidência:** `ClientesController.salvar()`; `UsuarioDAO.validarSenha()`; `AgendamentosController.salvar()` (catch de DateTimeParseException).

---

## E. JavaFX e arquitetura

**35. O que é um controller?**

- **Curta:** A classe que recebe os eventos da tela e decide o que fazer.
- **Aprofundado:** Cada FXML declara um `fx:controller`; o FXMLLoader instancia a classe e injeta os componentes com `fx:id` nos campos `@FXML`. Os métodos `@FXML` (salvar, excluir, limpar) são os manipuladores ligados no `onAction` dos botões.
- **Evidência:** `Clientes.fxml` (`fx:controller`, `fx:id`) + `ClientesController.java`.

**36. Qual a relação entre FXML e Controller?**

- **Curta:** O FXML é a tela em XML; o controller é a lógica — unidos pelo FXMLLoader.
- **Aprofundado:** `initialize()` é chamado automaticamente após o load: é lá que as colunas recebem `setCellValueFactory` e os combos são populados. A navegação usa o próprio loader: `abrirClientes()` no Dashboard dá `loader.getController()` e chama `setUsuario(usuario)` para passar o contexto.
- **Evidência:** `DashboardController.abrirClientes()`; `initialize()` de cada controller.

**37. Como a interface conversa com o banco?**

- **Curta:** Através dos DAOs — a interface nunca escreve SQL.
- **Aprofundado:** Fluxo: clique → método `@FXML` → validações → DAO (JDBC) → resultado → atualizar a `ObservableList` → TableView se redesenha sozinha (binding). Após inserir/atualizar/excluir, o controller relê a base com `carregarClientes()`/`carregarAgendamentos()` e `setAll(...)` — assim a tabela sempre reflete o banco.
- **Evidência:** `ClientesController.salvar()` termina com `carregarClientes()` + `limparCampos()`.

**38. Por que separar model, DAO e controller? (é MVC?)**

- **Curta:** É uma variação de MVC: Model (entidades), View (FXML/CSS), Controller (JavaFX) — com DAO como camada extra de persistência.
- **Aprofundado:** MVC clássico colocar a persistência dentro do model; aqui ela foi extraída para DAO, deixando o model puro (POJO). Benefícios demonstráveis: o `CrudIntegracaoTest` testa a persistência sem abrir janela; trocar a interface por outra (Swing, web) não tocava nos DAOs.
- **Evidência:** estrutura de pacotes; teste que usa DAOs sem UI.

**39. Qual é o fluxo completo de um cadastro?**

- **Curta:** Clique → validar → objeto → DAO → PreparedStatement → banco → reler → tabela.
- **Aprofundado:** Detalhado para cliente: (1) botão Salvar chama `salvar()`; (2) valida usuário, campos, e-mail; (3) monta `Cliente` (campos vazios viram `null`); (4) se há linha selecionada, `atualizar(cliente, idUsuario)`, senão `inserir(cliente)`; (5) o DAO abre conexão, executa o INSERT/UPDATE com `?`; (6) `executeUpdate()`; (7) o controller recarrega a lista do banco e limpa o formulário. Idem fluxo em `ClientesController.salvar()` → `ClienteDAO.inserir()` — caminho completo para desenhar no quadro.
- **Evidência:** `ClientesController.salvar()` + `ClienteDAO.inserir()`.

**40. O que é ObservableList e por que a TableView "se atualiza sozinha"?**

- **Curta:** É uma lista que avisa os ouvintes quando muda.
- **Aprofundado:** `FXCollections.observableArrayList()` + `tabela.setItems(lista)` criam o binding: `setAll(...)` dispara evento e a TableView re-renderiza. É o JavaFX Properties em ação — a "parte reativa" da interface.
- **Evidência:** `clientes`/`agendamentos` em ambos os controllers; `setAll` nos métodos de carga.

---

## F. Segurança e testes

**41. O que é BCrypt e por que não armazenar senha em texto puro?**

- **Curta:** Algoritmo de hash com salt embutido, lento de propósito — se o banco vazar, as senhas não são legíveis.
- **Aprofundado:** `BCrypt.hashpw(senha, gensalt(12))`: o salt aleatório é incorporado ao hash (duas pessoas com a mesma senha geram hashes diferentes — derrota rainbow tables); o fator 12 = 2^12 iterações torna brute force caro. Na autenticação, `checkpw` recalcula e compara. Texto puro vazaria a senha de todo mundo em qualquer dump do banco.
- **Evidência:** `UsuarioDAO.inserirComSenha()`, `UsuarioDAO.autenticar()`, dependência `jbcrypt` no `pom.xml`.

**42. Por que o hash da senha não sai no SELECT dos listados?**

- **Curta:** Minimizar exposição: o hash só é lido quando necessário (autenticação).
- **Aprofundado:** `listarTodos()` não traz `senha_hash`; apenas `autenticar()` a lê. Menos cópias do hash circulando = menor superfície de vazamento. É o princípio do menor privilégio aplicado a dados.
- **Evidência:** SELECTs de `UsuarioDAO` (com e sem a coluna).

**43. O que é teste de integração? (vs teste unitário)**

- **Curta:** Teste que exercita várias camadas juntas, com dependências reais — aqui, o banco PostgreSQL.
- **Aprofundado:** Um teste unitário isolaria o DAO com mock de `Connection`; o `CrudIntegracaoTest` faz o contrário: usa DAOs reais + JDBC + PostgreSQL + FKs. É o teste certo para as regras do banco (a FK composta só pode ser provada com o banco real). Custo: exige o banco configurado — sem ele, o teste falha por SQLException.
- **Evidência:** `CrudIntegracaoTest` (nenhum mock; usa `Conexao`/db.properties).

**44. O que o JUnit faz?**

- **Curta:** Framework que executa métodos de teste e verifica resultados com asserts.
- **Aprofundado:** Versão 4 (`org.junit.Test`, `org.junit.Assert.*`). `assertNotNull/assertTrue/assertFalse/assertEquals` falham o teste quando a condição é falsa; `fail()` reprova quando um erro **deveria** ter acontecido e não aconteceu (usado na FK composta).
- **Evidência:** imports do `CrudIntegracaoTest`; JUnit 4.13.2 no `pom.xml` (scope test).

**45. Como você verificou que um usuário não acessa dados de outro?**

- **Curta:** Com asserts do teste: outro usuário não vê, não altera e não exclui o registro alheio.
- **Aprofundado:** O teste cria dois usuários, um cliente e um agendamento do primeiro; depois afirma, com o id do segundo: `noneMatch` na listagem, `assertFalse(atualizar(...))`, `assertFalse(excluir(...))`. E prova também o lado do banco: inserir agendamento com cliente alheio gera `SQLException` 23503.
- **Evidência:** `CrudIntegracaoTest` — passos 5, 8 e 9 do método `deveTestarCrudEIsolamentoDosClientes`.

**46. Quais comportamentos ainda NÃO têm teste?**

- **Curta:** Toda a interface (controllers JavaFX), a autenticação isolada e a classe `Conexao`.
- **Aprofundado:** O `AppTest` é o stub do template (`assertTrue(true)`) — não testa nada. Não há teste para: `autenticar()` (login certo/errado), validações de formulário (if's dos controllers), mensagens de erro das telas, `Conexao.conectar()` isoladamente. São os próximos candidatos a teste (autenticação seria fácil: um teste com usuário temporário).
- **Evidência:** `AppTest.java`; ausência de outros testes em `src/test`.

**47. (Difícil) Por que o DAO devolve `boolean` no update/delete em vez de lançar exceção quando não encontra?**

- **Curta:** Porque "não encontrou" não é falha — é resultado válido da regra de isolamento.
- **Aprofundado:** `executeUpdate() > 0` retorna `false` tanto para "id inexistente" quanto para "registro de outro usuário". Exceção aqui confundiria os dois casos e forçaria try/catch no fluxo normal. A interface traduz `false` em mensagem adequada ("Não foi possível atualizar..."). Decisão de design que pode ser discutida: um `Optional`/enum com o motivo seria mais expressivo.
- **Evidência:** `atualizar`/`excluir` nos três DAOs + tratamento do `false` nos controllers.

**48. (Difícil) As consultas rodam na thread do JavaFX. Isso é um problema?**

- **Curta:** Sim, reconhecidamente — em banco lento a tela congela; para o escopo acadêmico, aceitável.
- **Aprofundado:** JavaFX renderiza tudo no FX Application Thread; chamadas de rede/JDBC nessa thread bloqueiam a renderização. O correto seria `Task`/`Service` com atualização da lista via `Platform.runLater`. Não foi implementado — é uma melhoria declarada, não escondida.
- **Evidência:** chamadas diretas de DAO em `atualizarPainel()`/`carregarClientes()` nos controllers.

**49. (Difícil) Por que o construtor de Usuario não recebe a senha?**

- **Curta:** Para o hash não circular pela interface desnecessariamente.
- **Aprofundado:** O fluxo de senha é próprio: `inserirComSenha(usuario, senha)` valida, gera o hash e anexa via setter. `autenticar()` lê o hash direto do ResultSet. Nenhum controller precisa conhecer `senhaHash` — o campo existe no model porque o DAO o usa.
- **Evidência:** construtor de `Usuario`; Javadoc do construtor; fluxo em `UsuarioDAO`.

**50. (Difícil) O que aconteceria se dois usuários tentassem excluir o mesmo cliente ao mesmo tempo?**

- **Curta:** Um consegue; o outro recebe `false` — e é isso que o projeto quer.
- **Aprofundado:** O `DELETE ... WHERE id_cliente = ? AND id_usuario = ?` afeta no máximo uma linha por transação; quem chegar primeiro exclui, o segundo tem `executeUpdate() == 0`. Não há condição de corrida destrutiva: sem o id do dono, a operação é inócua. Transações explícitas (`commit`/`rollback`) não são usadas — cada operação é auto-commit, o que é suficiente para comandos de linha única. _Verificação pendente: o projeto não trata isolamento transacional entre operações compostas (não há fluxo de múltiplos comandos atômicos)._
- **Evidência:** `WHERE ... AND id_usuario = ?` em todos os update/delete; auto-commit padrão do JDBC.
