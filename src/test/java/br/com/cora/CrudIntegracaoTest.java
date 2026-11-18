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

import static org.junit.Assert.*;

public class CrudIntegracaoTest {

    @Test
    public void deveTestarAtualizacaoEExclusaoDosTresDaos() throws Exception {

        UsuarioDAO usuarioDAO = new UsuarioDAO();
        ClienteDAO clienteDAO = new ClienteDAO();
        AgendamentoDAO agendamentoDAO = new AgendamentoDAO();

        Integer idUsuario = null;
        Integer idCliente = null;
        Integer idAgendamento = null;

        String identificador = String.valueOf(System.nanoTime());

        String email = "teste." + identificador + "@cora.com";
        String descricao = "Teste CRUD " + identificador;

        try {

            // 1. CADASTRAR USUARIO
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
                .filter(u -> ("atualizado." + identificador + "@cora.com").equals(u.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull(usuarioConsultado);
            assertEquals("Usuario CRUD Atualizado", usuarioConsultado.getNome());

            // 3. CADASTRAR CLIENTE
            Cliente cliente = new Cliente(
                null,
                "Cliente CRUD Teste",
                "45977770000",
                "cliente." + identificador + "@cora.com",
                "Registro temporario para teste",
                idUsuario
            );

            clienteDAO.inserir(cliente);

            Cliente clienteSalvo = clienteDAO.listarTodos()
                .stream()
                .filter(c -> ("cliente." + identificador + "@cora.com")
                    .equals(c.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull("Cliente nao foi cadastrado.", clienteSalvo);
            idCliente = clienteSalvo.getIdCliente();

            // 4. ATUALIZAR CLIENTE
            Cliente clienteAtualizado = new Cliente(
                idCliente,
                "Cliente CRUD Atualizado",
                "45966660000",
                "cliente.atualizado." + identificador + "@cora.com",
                "Observacao atualizada",
                idUsuario
            );

            assertTrue(clienteDAO.atualizar(clienteAtualizado));

            Cliente clienteConsultado = clienteDAO.listarTodos()
                .stream()
                .filter(c -> ("cliente.atualizado." + identificador + "@cora.com").equals(c.getEmail()))
                .findFirst()
                .orElse(null);

            assertNotNull(clienteConsultado);
            assertEquals("Cliente CRUD Atualizado", clienteConsultado.getNome());

            // 5. CADASTRAR AGENDAMENTO
            Agendamento agendamento = new Agendamento(
                null,
                LocalDate.now().plusDays(10),
                LocalTime.of(15, 30),
                descricao,
                "PENDENTE",
                idUsuario,
                idCliente
            );

            agendamentoDAO.inserir(agendamento);

            Agendamento agendamentoSalvo = agendamentoDAO.listarTodos()
                .stream()
                .filter(a -> descricao.equals(a.getDescricao()))
                .findFirst()
                .orElse(null);

            assertNotNull("Agendamento nao foi cadastrado.", agendamentoSalvo);
            idAgendamento = agendamentoSalvo.getIdAgendamento();

            // 6. ATUALIZAR AGENDAMENTO
            Agendamento agendamentoAtualizado = new Agendamento(
                idAgendamento,
                LocalDate.now().plusDays(12),
                LocalTime.of(16, 30),
                descricao + " atualizado",
                "CONFIRMADO",
                idUsuario,
                idCliente
            );

            assertTrue(agendamentoDAO.atualizar(agendamentoAtualizado));

            Agendamento agendamentoConsultado = agendamentoDAO.listarTodos()
                .stream()
                .filter(a -> (descricao + " atualizado").equals(a.getDescricao()))
                .findFirst()
                .orElse(null);

            assertNotNull(agendamentoConsultado);
            assertEquals("CONFIRMADO", agendamentoConsultado.getStatus());
            assertEquals(descricao + " atualizado",
                agendamentoConsultado.getDescricao());

            // 7. EXCLUIR AGENDAMENTO
            assertTrue(agendamentoDAO.excluir(idAgendamento));
            assertFalse(agendamentoDAO.excluir(idAgendamento));
            idAgendamento = null;

            // 8. EXCLUIR CLIENTE
            assertTrue(clienteDAO.excluir(idCliente));
            assertFalse(clienteDAO.excluir(idCliente));
            idCliente = null;

            // 9. EXCLUIR USUARIO
            assertTrue(usuarioDAO.excluir(idUsuario));
            assertFalse(usuarioDAO.excluir(idUsuario));
            idUsuario = null;

        } finally {

            // LIMPEZA DE SEGURANCA
            if (idAgendamento != null) {
                agendamentoDAO.excluir(idAgendamento);
            }

            if (idCliente != null) {
                clienteDAO.excluir(idCliente);
            }

            if (idUsuario != null) {
                usuarioDAO.excluir(idUsuario);
            }
        }
    }
}
