# Roteiro da Defesa — 01/12 | CORA — FALAS EXATAS

> Leia de cima para baixo, na ordem, sem pular. Cada passo traz **[TELA]** (o que mostrar na tela do sistema), **[CÓDIGO]** (qual aba do VS Code abrir) e a **fala exata** entre aspas — é só ler.

**Login de teste (usado nos passos 1 e 2):** `ana.paula@cora.com` / senha `Cora@2025`

---

## ANTES DE COMEÇAR (5 min antes da professora chegar)

1. Terminal: `mvn javafx:run` — aplicação aberta na tela de **Login**.
2. VS Code com estas abas abertas, nesta ordem:
   - `docs/Especificacao_Cora.md`
   - imagem do DER (Entrega 2)
   - `src/main/resources/database/schema.sql`
   - `src/main/resources/database/data.sql`
   - `src/main/java/br/com/cora/database/Conexao.java`
   - `src/main/java/br/com/cora/model/Agendamento.java`
   - `src/main/java/br/com/cora/dao/ClienteDAO.java`
   - `src/main/java/br/com/cora/controller/ClientesController.java`
   - `src/main/java/br/com/cora/controller/LoginController.java`
   - `src/test/java/br/com/cora/CrudIntegracaoTest.java`
3. Terminal separado (minimizado) pronto para rodar `mvn test`.

---

## PARTE 1 — ABERTURA (2 min)

### 1.1 — A proposta

[CÓDIGO] Aba 1: `docs/Especificacao_Cora.md`, seção 1.

> "O CORA é um sistema desktop de gestão de atendimentos para profissionais que trabalham com agenda própria. Ele permite cadastrar clientes, agendar atendimentos e acompanhar o status de cada compromisso. O foco acadêmico é aplicar Orientação a Objetos com persistência em PostgreSQL via JDBC."

### 1.2 — Amarrar os três artefatos

[CÓDIGO] Aba 2: o DER. Depois Aba 3: `schema.sql`.

> "O DER da segunda entrega definiu três entidades — usuário, cliente e agendamento — com três relacionamentos 1:N. A implementação seguiu exatamente esse DER: cada tabela virou uma classe no pacote `model` e um DAO no pacote `dao`. Nada foi adicionado nem descartado entre o DER e o código."

> "E a regra central da proposta — cada profissional só enxerga os próprios dados, a RB01 — aparece nos três níveis: na especificação, como FK no DER, e no código como `id_usuario` em todo WHERE e em toda FK."

---

## PARTE 2 — DEMONSTRAÇÃO DO SISTEMA (6 min)

### 2.1 — Login correto

[TELA] Tela de Login. Digite: e-mail `ana.paula@cora.com`, senha `Cora@2025`. Clique em Entrar → abre o Dashboard.

> "O login usa as credenciais do usuário de teste, que já estão no `data.sql` do projeto: e-mail ana.paula@cora.com, senha Cora@2025. A senha nunca é armazenada em texto puro — o banco guarda um hash BCrypt." (RF01)

### 2.2 — Login errado (de propósito)

[TELA] Sair (ou repetir o login), digite a senha errada → "E-mail ou senha inválidos."

> "Com a senha errada, a mensagem é genérica de propósito — não revelo ao usuário se o e-mail existe no sistema."

### 2.3 — Dashboard

[TELA] Dashboard: os três indicadores e a tabela dos próximos atendimentos (deve haver 2 hoje: CONFIRMADO às 09:00 e PENDENTE às 14:30).

> "O dashboard já é um SELECT com filtro por usuário logado e ordenação por data — os indicadores e os cinco próximos atendimentos vêm direto do banco."

### 2.4 — CREATE de cliente

[TELA] Clique em **Clientes** → preencha nome (ex.: "Elaine Costa"), telefone, e-mail e observação → Salvar → "Cliente cadastrado com sucesso." + linha nova na tabela. (RF04)

> "Cadastrando um cliente novo. Ao salvar, o controller chama o DAO, que faz um INSERT com PreparedStatement, e a tabela se atualiza relendo o banco." (RF04)

### 2.5 — READ

[TELA] Aponte a tabela: Bruno Almeida, Carla Mendes, Diego Souza e o recém-criado.

> "A listagem só traz os clientes deste usuário logado — é a RB01 funcionando na tela." (RF05)

### 2.6 — UPDATE

[TELA] Clique na linha "Elaine Costa" → o formulário preenche sozinho → mude o telefone → Salvar → "Cliente atualizado com sucesso." (RF06)

> "Ao clicar na linha, o formulário preenche pelo listener de seleção; altero o telefone e salvo — é um UPDATE com WHERE id_cliente = ? AND id_usuario = ?." (RF06)

### 2.7 — Validação

[TELA] Limpe o campo nome → Salvar → "Informe o nome do cliente." Depois digite e-mail inválido (ex.: "abc") → "Informe um e-mail válido."

> "Validação de formulário é tratada com if e mensagem, não com exceção — exceção fica para o que é realmente excepcional, como banco fora ou FK violada."

### 2.8 — DELETE

[TELA] Selecione "Elaine Costa" → Excluir → confirme no diálogo → linha some da tabela. (RF07)

> "A exclusão pede confirmação em um diálogo, e o DELETE também carrega o id do usuário no WHERE." (RF07)

### 2.9 — Agendamentos: CREATE + validação

[TELA] Clique em **Agendamentos** → crie um agendamento: cliente Elaine Costa, data de hoje, horário 16:00, descrição "Primeira sessão", status CONFIRMADO → Salvar.

[TELA] Depois tente horário `25:00` → mensagem de formato inválido.

> "O agendamento tem os três elementos de FK: pertence ao usuário logado e a um cliente dele. O status aparece colorido na tabela. Se digito um horário fora do formato HH:mm, o LocalTime.parse lança uma DateTimeParseException, que eu capturo e transformo em mensagem de validação." (RF08)

### 2.10 — UPDATE + DELETE de agendamento

[TELA] Selecione o agendamento criado → mude o status para CANCELADO → Salvar. Depois Excluir → confirme.

> "Mesmo ciclo CRUD da tela de agendamentos: atualizei o status e excluí." (RF10–RF11)

### 2.11 — Se der tempo: isolamento entre usuários

[TELA] Sair → logar com o segundo usuário → Clientes: os clientes de Ana Paula não aparecem.

> "Logando com outro usuário: os clientes e agendamentos da Ana Paula não aparecem — o isolamento vale na tela, no DAO e no banco."

**Se algo falhar na demo, diga exatamente:**

> "Essa operação está coberta pelo teste de integração CrudIntegracaoTest, que passa no mvn test — posso rodá-lo agora."

---

## PARTE 3 — MODELAGEM DE DADOS (3 min)

[CÓDIGO] Aba 3: `schema.sql`. Role mostrando as tabelas na ordem usuario → cliente → agendamento.

> "As chaves primárias usam GENERATED ALWAYS AS IDENTITY — o banco gera o id, a aplicação nunca escolhe."

> "No usuário, o email é UNIQUE e o senha_hash é NOT NULL — regras de integridade vão para o banco, não só para a aplicação."

> "São três chaves estrangeiras, todas 1:N: usuário para cliente, usuário para agendamento e cliente para agendamento. Em todas, o lado N carrega a chave — é a forma padrão de modelar 1:N."

> *(desacelere aqui)* "O ponto mais importante: a FK de agendamento para cliente é COMPOSTA — id_cliente junto com id_usuario, referenciando a chave única composta de cliente. Isso garante no banco que um agendamento só pode apontar para um cliente do mesmo profissional. Nem que a aplicação tentasse gravar, o PostgreSQL rejeita com o erro 23503."

> "E o teste de integração valida exatamente esse erro: ele insere um agendamento com cliente de outro usuário e ESPERA a SQLException com SQLState 23503 — se ela não vier, o teste falha."

---

## PARTE 4 — DECISÕES DE ORIENTAÇÃO A OBJETOS (4 min)

[CÓDIGO] Aba 7: `src/main/java/br/com/cora/model/Agendamento.java`. Mostre os atributos e o Javadoc.

> "Cada tabela do banco virou uma classe POJO no pacote model — Agendamento aqui. A classe só carrega dados, com atributos private e acesso por getters e setters. Lógica de persistência mora nos DAOs, lógica de tela nos controllers; nenhuma classe mistura papéis."

> "O Javadoc da classe mapeia cada atributo à coluna: idAgendamento para id_agendamento, data para data, e assim por diante."

> "Um ponto que costuma gerar pergunta: as FKs são atributos Integer — idUsuario e idCliente — e não referências a objetos Usuario ou Cliente. Guardo o identificador. E é Integer, não int, porque o id vale null até o objeto ser gravado. E eu não mantenho uma List de Agendamento dentro de Cliente: o relacionamento é consultado via SQL, filtrando por id_cliente — responsabilidade do DAO, não do objeto em memória."

[CÓDIGO] Painel lateral do VS Code, mostrando a árvore `br/com/cora`.

> "A arquitetura tem dependência de uma direção só: controller → dao → database. O DAO não conhece a interface; a interface não conhece SQL. Por isso o teste de integração consegue testar todo o CRUD sem abrir a tela — ele usa só os DAOs."

---

## PARTE 5 — DECISÕES DE JDBC (3 min)

[CÓDIGO] Aba 5: `Conexao.java` (com `db.properties` ao lado, se houver).

> "A conexão é aberta por operação, configurada por um arquivo db.properties — URL, usuário e senha ficam fora do código-fonte. O DriverManager localiza o driver PostgreSQL no classpath, que vem do Maven."

[CÓDIGO] Aba 6: `ClienteDAO.java`. Mostre `inserir` e depois `listarPorUsuario`.

> "Todo comando usa PreparedStatement com interpolação por interrogação — nenhum valor entra por concatenação de string. O driver trata os valores como dados, nunca como código SQL, o que elimina SQL injection por construção."

> "Sem ORM. No listarPorUsuario, o ResultSet é percorrido com while resultado.next(), e cada linha vira um objeto Cliente pelo construtor completo — a conversão objeto-relacional feita à mão, que era o ponto pedagógico da entrega."

> "Connection, PreparedStatement e ResultSet ficam dentro de try-with-resources — são fechados automaticamente, mesmo com exceção, na ordem inversa. Substitui o finally manual com close()."

> "E os DAOs declaram throws SQLException e IOException em vez de engolir as exceções. São exceções verificadas: quem decide como mostrar o erro ao usuário é a camada de interface, não a de persistência."

---

## PARTE 6 — FECHAMENTO (1 min)

> "Resumindo: CRUD completo das três entidades, coberto por um teste de integração JUnit contra o banco real; integridade referencial garantida pelo banco, e não só pela aplicação; autenticação com BCrypt; e interface funcional. Se eu fosse melhorar três coisas: validar as chaves do db.properties na Conexao, mover consultas JDBC para fora da thread do JavaFX, e cobrir a camada de interface com testes."

---

## PARTE 7 — PERGUNTAS TÉCNICAS (fala pronta para cada uma)

| Se ela perguntar... | Responda exatamente: |
|---|---|
| "Por que PreparedStatement?" | "Porque a associação por interrogação faz o driver tratar os valores como dados, nunca como SQL — isso elimina SQL injection — e o driver pode reutilizar o plano de execução." — *mostre `ClienteDAO.inserir`* |
| "Qual a diferença para Statement?" | "O Statement executa o SQL como texto puro; todo valor viraria concatenação de string — inseguro e sem plano reaproveitável." |
| "O que é FK composta?" | "São duas colunas — id_cliente e id_usuario — referenciando a chave única composta de cliente. Garante que o agendamento pertence a um cliente do mesmo profissional." — *mostre `schema.sql`* |
| "Checked vs unchecked?" | "SQLException e IOException são verificadas — o compilador me obriga a declarar ou capturar; DateTimeParseException e IllegalArgumentException são não verificadas, capturadas localmente nos controllers." — *mostre `ClientesController.salvar`* |
| "try-with-resources vs finally?" | "O try-with-resources fecha os recursos automaticamente mesmo com exceção, na ordem inversa. O finally manual só sobrou em dois lugares: na limpeza do teste de integração e no utilitário de senhas, que zera o array de caracteres na memória." |
| "Como o JavaFX fala com o banco?" | "Não fala. O controller chama o DAO, o DAO devolve objetos, e o controller repõe a ObservableList com setAll — a TableView se atualiza por binding." — *mostre `ClientesController.carregarClientes`* |
| "Como o usuário logado circula?" | "No LoginController.entrar, eu troco a Scene inteira e chamo controller.setUsuario com o usuário autenticado. Os DAOs usam esse id em todo WHERE e INSERT." — *mostre `LoginController.java`* |
| "E se o banco cair?" | "A SQLException verificada sobe até o controller, que captura e mostra uma mensagem amigável com printStackTrace — a aplicação não quebra." — *mostre o `mostrarErro()`* |

**Se não souber a resposta, diga exatamente:**

> "Não implementei isso no projeto, então não tenho certeza — mas com base no que fiz, eu esperaria que..."

---

## FALLBACK FINAL (se a demo inteira falhar)

Abra o terminal: `mvn test`. Enquanto roda, diga:

> "Enquanto o teste roda: ele cobre o CRUD das três entidades contra o banco real — insere usuário com BCrypt, cliente e agendamento, valida o isolamento entre usuários, espera a violação da FK composta com SQLState 23503, e o bloco finally limpa os dados de teste ao final."
