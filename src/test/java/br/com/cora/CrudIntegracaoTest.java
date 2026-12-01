package br.com.cora;

import br.com.cora.dao.UsuarioDAO;
import br.com.cora.dao.ClienteDAO;
import br.com.cora.dao.AgendamentoDAO;

import br.com.cora.model.Usuario;
import br.com.cora.model.Cliente;
import br.com.cora.model.Agendamento;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Teste de INTEGRAÇÃO do CRUD completo com o PostgreSQL real.
 * <p>
 * Diferente de um teste unitário (que isola uma classe com mocks), este teste
 * exercita a pilha inteira — DAOs + JDBC + banco + regras de FK — sem nenhum mock.
 * Ele exige que o banco cora_java exista e esteja acessível com as credenciais
 * de db.properties; sem isso o teste falha por SQLException.
 * <p>
 * O que ele prova, na ordem:
 * 1. Cadastro de usuário com senha BCrypt (inserirComSenha);
 * 2. Atualização e releitura de usuário;
 * 3. Segundo usuário (para testar isolamento);
 * 4. Cadastro de cliente do primeiro usuário;
 * 5. ISOLAMENTO: o segundo usuário não vê, não altera e não exclui o cliente alheio;
 * 6. O dono consegue atualizar o próprio cliente;
 * 7. Cadastro de agendamento;
 * 8. O banco REJEITA (SQLException, SQLState 23503) agendar um cliente de outro
 *    usuário — prova da FK composta;
 * 9. Isolamento em agendamentos (ver/alterar/excluir);
 * 10. Proprietário atualiza e exclui o agendamento;
 * 11. Proprietário exclui cliente e usuários;
 * 12. finally: limpeza garantida — mesmo que um assert falhe no meio, os
 *     registros de teste são removidos do banco (não suja dados de teste).
 * <p>
 * JUnit 4 (org.junit.Test + Assert.*). E-mails usam nanoTime como sufixo para
 * não colidir com o UNIQUE de email em execuções repetidas.
 */
public class CrudIntegracaoTest {

    /**
     * Cenário único e longo que simula a vida real de dois usuários.
     * Os blocos try/finally garantem limpeza; os asserts assertTrue/assertFalse/
     * assertEquals assertNotNull/fail cobrem caminho feliz e caminhos de rejeição.
     */
    @Test
    public void deveTestarCrudEIsolamentoDosClientes() throws Exception {

        UsuarioDAO usuarioDAO = new UsuarioDAO();
        ClienteDAO clienteDAO = new ClienteDAO();
        AgendamentoDAO agendamentoDAO = new AgendamentoDAO();

        Integer idUsuario = null;
        Integer idOutroUsuario = null;
        Integer idCliente = null;
        Integer idAgendamento = null;

        String identificador = String.valueOf(System.nanoTime());

        String email = "teste." + identificador + "@cora.com";
        String emailOutroUsuario = "outro." + identificador + "@cora.com";
        String descricao = "Teste CRUD " + identificador;

        try {

            // 1. CADASTRAR USUARIO PRINCIPAL
            Usuario usuario = new Usuario(
                null,
                "Usuario CRUD Teste",
                email,
                "45999990000"
            );

            usuarioDAO.inserirComSenha(usuario, "SenhaTeste123");

            Usuario usuarioSalvo = usuarioDAO.listarTodos()
                .stream()
                .filter(u -> email.equals(u.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull("Usuario nao foi cadastrado.", usuarioSalvo);
            idUsuario = usuarioSalvo.getIdUsuario();

            // 2. ATUALIZAR USUARIO
            Usuario usuarioAtualizado = new Usuario(
                idUsuario,
                "Usuario CRUD Atualizado",
                "atualizado." + identificador + "@cora.com",
                "45988880000"
            );

            assertTrue(usuarioDAO.atualizar(usuarioAtualizado));

            Usuario usuarioConsultado = usuarioDAO.listarTodos()
                .stream()
                .filter(u -> ("atualizado." + identificador + "@cora.com")
                    .equals(u.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull(usuarioConsultado);
            assertEquals("Usuario CRUD Atualizado", usuarioConsultado.getNome());

            // 3. CADASTRAR SEGUNDO USUARIO
            Usuario outroUsuario = new Usuario(
                null,
                "Segundo Usuario Teste",
                emailOutroUsuario,
                "45988887777"
            );

            usuarioDAO.inserirComSenha(outroUsuario, "SenhaTeste123");

            Usuario outroUsuarioSalvo = usuarioDAO.listarTodos()
                .stream()
                .filter(u -> emailOutroUsuario.equals(u.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull("Segundo usuario nao foi cadastrado.", outroUsuarioSalvo);
            idOutroUsuario = outroUsuarioSalvo.getIdUsuario();

            // 4. CADASTRAR CLIENTE
            Cliente cliente = new Cliente(
                null,
                "Cliente CRUD Teste",
                "45977770000",
                "cliente." + identificador + "@cora.com",
                "Registro temporario para teste",
                idUsuario
            );

            clienteDAO.inserir(cliente);

            Cliente clienteSalvo = clienteDAO.listarPorUsuario(idUsuario)
                .stream()
                .filter(c -> ("cliente." + identificador + "@cora.com")
                    .equals(c.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull("Cliente nao foi cadastrado.", clienteSalvo);
            idCliente = clienteSalvo.getIdCliente();

            // 5. TESTAR ISOLAMENTO ENTRE USUARIOS
            List<Cliente> clientesDoOutroUsuario =
                clienteDAO.listarPorUsuario(idOutroUsuario);

            final Integer idClienteTeste = idCliente;

            assertTrue(
                "Um usuario nao deve visualizar clientes de outro usuario.",
                clientesDoOutroUsuario.stream()
                    .noneMatch(c -> c.getIdCliente().equals(idClienteTeste))
            );

            Cliente tentativaAtualizacao = new Cliente(
                idCliente,
                "Tentativa de alteracao indevida",
                "45966660000",
                "tentativa." + identificador + "@cora.com",
                "Alteracao nao autorizada",
                idOutroUsuario
            );

            assertFalse(
                "Outro usuario nao deve conseguir atualizar este cliente.",
                clienteDAO.atualizar(tentativaAtualizacao, idOutroUsuario)
            );

            assertFalse(
                "Outro usuario nao deve conseguir excluir este cliente.",
                clienteDAO.excluir(idCliente, idOutroUsuario)
            );

            // 6. ATUALIZAR CLIENTE PELO PROPRIETARIO
            Cliente clienteAtualizado = new Cliente(
                idCliente,
                "Cliente CRUD Atualizado",
                "45966660000",
                "cliente.atualizado." + identificador + "@cora.com",
                "Observacao atualizada",
                idUsuario
            );

            assertTrue(clienteDAO.atualizar(clienteAtualizado, idUsuario));

            Cliente clienteConsultado = clienteDAO.listarPorUsuario(idUsuario)
                .stream()
                .filter(c -> ("cliente.atualizado." + identificador + "@cora.com")
                    .equals(c.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull(clienteConsultado);
            assertEquals("Cliente CRUD Atualizado", clienteConsultado.getNome());

            // 7. CADASTRAR AGENDAMENTO
            Agendamento agendamento = new Agendamento(
                null,
                LocalDate.now().plusDays(10),
                LocalTime.of(15, 30),
                descricao,
                "PENDENTE",
                idUsuario,
                idCliente
            );

            agendamentoDAO.inserir(agendamento, idUsuario);

            Agendamento agendamentoSalvo = agendamentoDAO.listarPorUsuario(idUsuario)
                .stream()
                .filter(a -> descricao.equals(a.getDescricao()))
                .findFirst()
                .orElse(null);

            assertNotNull("Agendamento nao foi cadastrado.", agendamentoSalvo);
            idAgendamento = agendamentoSalvo.getIdAgendamento();

            // 8. TESTAR INSERCAO COM CLIENTE DE OUTRO USUARIO
            Agendamento agendamentoInvalido = new Agendamento(
                null,
                LocalDate.now().plusDays(12),
                LocalTime.of(16, 30),
                "Tentativa de associacao indevida",
                "PENDENTE",
                idOutroUsuario,
                idCliente
            );

            // Este bloco valida a FK composta: a inserção DEVE falhar com
            // SQLState 23503 (foreign_key_violation do PostgreSQL). Se nenhuma
            // exceção ocorrer, fail() reprova o teste — é o comportamento
            // esperado sendo testado como "caminho de erro obrigatório".
            try {
                agendamentoDAO.inserir(agendamentoInvalido, idOutroUsuario);
                fail("O banco deveria impedir associar cliente de outro usuario.");
            } catch (java.sql.SQLException e) {
                assertEquals(
                    "A insercao deve ser rejeitada por violacao de chave estrangeira.",
                    "23503",
                    e.getSQLState()
                );
            }
            // 9. TESTAR ISOLAMENTO DE AGENDAMENTOS ENTRE USUARIOS
            List<Agendamento> agendamentosDoOutroUsuario =
                agendamentoDAO.listarPorUsuario(idOutroUsuario);

            final Integer idAgendamentoTeste = idAgendamento;

            assertTrue(
                "Um usuario nao deve visualizar agendamentos de outro usuario.",
                agendamentosDoOutroUsuario.stream()
                    .noneMatch(a -> a.getIdAgendamento().equals(idAgendamentoTeste))
            );

            Agendamento tentativaAtualizacaoAgendamento = new Agendamento(
                idAgendamento,
                LocalDate.now().plusDays(11),
                LocalTime.of(17, 0),
                "Tentativa de alteracao indevida",
                "CONFIRMADO",
                idOutroUsuario,
                idCliente
            );

            assertFalse(
                "Outro usuario nao deve conseguir atualizar este agendamento.",
                agendamentoDAO.atualizar(
                    tentativaAtualizacaoAgendamento,
                    idOutroUsuario
                )
            );

            assertFalse(
                "Outro usuario nao deve conseguir excluir este agendamento.",
                agendamentoDAO.excluir(idAgendamento, idOutroUsuario)
            );

            // 10. ATUALIZAR AGENDAMENTO PELO PROPRIETARIO
            Agendamento agendamentoAtualizado = new Agendamento(
                idAgendamento,
                LocalDate.now().plusDays(12),
                LocalTime.of(16, 30),
                descricao + " atualizado",
                "CONFIRMADO",
                idUsuario,
                idCliente
            );

            assertTrue(agendamentoDAO.atualizar(agendamentoAtualizado, idUsuario));

            Agendamento agendamentoConsultado = agendamentoDAO.listarPorUsuario(idUsuario)
                .stream()
                .filter(a -> (descricao + " atualizado").equals(a.getDescricao()))
                .findFirst()
                .orElse(null);

            assertNotNull(agendamentoConsultado);
            assertEquals("CONFIRMADO", agendamentoConsultado.getStatus());
            assertEquals(
                descricao + " atualizado",
                agendamentoConsultado.getDescricao()
            );

            // 11. EXCLUIR AGENDAMENTO
            assertTrue(agendamentoDAO.excluir(idAgendamento, idUsuario));
            assertFalse(agendamentoDAO.excluir(idAgendamento, idUsuario));
            idAgendamento = null;

            // 12. EXCLUIR CLIENTE PELO PROPRIETARIO
            assertTrue(clienteDAO.excluir(idCliente, idUsuario));
            assertFalse(clienteDAO.excluir(idCliente, idUsuario));
            idCliente = null;

            // 13. EXCLUIR USUARIOS
            assertTrue(usuarioDAO.excluir(idOutroUsuario));
            assertFalse(usuarioDAO.excluir(idOutroUsuario));
            idOutroUsuario = null;

            assertTrue(usuarioDAO.excluir(idUsuario));
            assertFalse(usuarioDAO.excluir(idUsuario));
            idUsuario = null;

        } finally {

            // LIMPEZA DE SEGURANCA: executa MESMO após falha de assert,
            // removendo da base tudo que o teste criou (ordem inversa de
            // dependência: agendamento → cliente → usuários).
            // Aqui o finally demonstra seu propósito real no projeto.
            if (idAgendamento != null) {
                agendamentoDAO.excluir(idAgendamento, idUsuario);
            }

            if (idCliente != null && idUsuario != null) {
                clienteDAO.excluir(idCliente, idUsuario);
            }

            if (idOutroUsuario != null) {
                usuarioDAO.excluir(idOutroUsuario);
            }

            if (idUsuario != null) {
                usuarioDAO.excluir(idUsuario);
            }
        }
    }
}