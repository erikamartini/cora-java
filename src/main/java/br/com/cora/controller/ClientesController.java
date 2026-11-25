
package br.com.cora.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

import br.com.cora.dao.ClienteDAO;
import br.com.cora.model.Cliente;
import br.com.cora.model.Usuario;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * Controller da tela de Clientes (Clientes.fxml) — CRUD completo (RF04–RF07).
 * <p>
 * Estrutura típica de controller JavaFX deste projeto:
 * - @FXML TextField/TextArea/Label/TableView: injetados pelo FXMLLoader via fx:id;
 * - initialize(): roda automaticamente após o load do FXML — configura as
 *   colunas da tabela e o listener de seleção (clicar numa linha preenche o
 *   formulário para edição);
 * - salvar()/excluir()/limpar(): ligados aos botões via onAction no FXML.
 * <p>
 * A tela NÃO conhece SQL: chama apenas métodos do ClienteDAO. O id do usuário
 * logado chega via setUsuario() (chamado pelo DashboardController ao abrir a
 * tela) e é usado em TODAS as operações de DAO — é o filtro de isolamento.
 * <p>
 * Padrão de salvar(): o mesmo formulário serve para criar (nenhuma linha
 * selecionada → inserir) e editar (linha selecionada → atualizar com o id
 * do registro selecionado). Esse é o padrão "formulário dual-mode".
 */
public class ClientesController {

    @FXML
    private TableView<Cliente> tabelaClientes;

    @FXML
    private TableColumn<Cliente, Integer> colunaId;

    @FXML
    private TableColumn<Cliente, String> colunaNome;

    @FXML
    private TableColumn<Cliente, String> colunaTelefone;

    @FXML
    private TableColumn<Cliente, String> colunaEmail;

    @FXML
    private TextField campoNome;

    @FXML
    private TextField campoTelefone;

    @FXML
    private TextField campoEmail;

    @FXML
    private TextArea campoObservacoes;

    @FXML
    private Label mensagem;

    private final ClienteDAO clienteDAO = new ClienteDAO();

    private final ObservableList<Cliente> clientes =
            FXCollections.observableArrayList();

    private Usuario usuario;

    @FXML
    private void initialize() {

        colunaId.setCellValueFactory(
            new PropertyValueFactory<>("idCliente")
        );

        colunaNome.setCellValueFactory(
            new PropertyValueFactory<>("nome")
        );

        colunaTelefone.setCellValueFactory(
            new PropertyValueFactory<>("telefone")
        );

        colunaEmail.setCellValueFactory(
            new PropertyValueFactory<>("email")
        );

        tabelaClientes.setItems(clientes);

        tabelaClientes.getSelectionModel()
            .selectedItemProperty()
            .addListener((observacao, anterior, selecionado) ->
                preencherFormulario(selecionado)
            );
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;

        if (usuario != null && usuario.getIdUsuario() != null) {
            carregarClientes();
        } else {
            mostrarMensagem("Não foi possível identificar o usuário.");
        }
    }

    private void carregarClientes() {

        try {
            clientes.setAll(
                clienteDAO.listarPorUsuario(usuario.getIdUsuario())
            );

        } catch (SQLException | IOException e) {
            mostrarMensagem("Erro ao carregar os clientes.");
            e.printStackTrace();
        }
    }

    /**
     * Salva o formulário (inserir OU atualizar, conforme há linha selecionada).
     * Ordem de execução: guarda de usuário → lê/trim dos campos → validações
     * (RF12: obrigatório, tamanho, formato de e-mail) → monta Cliente → chama
     * DAO → recarrega tabela e limpa o formulário. Cada falha mostra mensagem
     * específica e devolve o foco ao campo com erro — sem exceções para
     * erro de validação, pois é fluxo esperado, não excepcional.
     */
    @FXML
    private void salvar() {

        if (usuario == null || usuario.getIdUsuario() == null) {
            mostrarMensagem("Usuário não identificado.");
            return;
        }

        String nome = campoNome.getText().trim();
        String telefone = campoTelefone.getText().trim();
        String email = campoEmail.getText().trim();
        String observacoes = campoObservacoes.getText().trim();

        if (nome.isEmpty()) {
            mostrarMensagem("Informe o nome do cliente.");
            campoNome.requestFocus();
            return;
        }

        if (nome.length() > 100) {
            mostrarMensagem("O nome deve ter no máximo 100 caracteres.");
            campoNome.requestFocus();
            return;
        }

        if (telefone.length() > 20) {
            mostrarMensagem("O telefone deve ter no máximo 20 caracteres.");
            campoTelefone.requestFocus();
            return;
        }

        if (email.length() > 150) {
            mostrarMensagem("O e-mail deve ter no máximo 150 caracteres.");
            campoEmail.requestFocus();
            return;
        }

        if (!email.isEmpty()
                && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            mostrarMensagem("Informe um e-mail válido.");
            campoEmail.requestFocus();
            return;
        }

        try {
            Cliente cliente = new Cliente();

            cliente.setNome(nome);
            cliente.setTelefone(telefone.isEmpty() ? null : telefone);
            cliente.setEmail(email.isEmpty() ? null : email);
            cliente.setObservacoes(
                observacoes.isEmpty() ? null : observacoes
            );

            cliente.setIdUsuario(usuario.getIdUsuario());

            Cliente selecionado =
                    tabelaClientes.getSelectionModel().getSelectedItem();

            if (selecionado == null) {

                clienteDAO.inserir(cliente);
                mostrarMensagem("Cliente cadastrado com sucesso.");

            } else {

                cliente.setIdCliente(selecionado.getIdCliente());

                boolean atualizado = clienteDAO.atualizar(
                    cliente,
                    usuario.getIdUsuario()
                );

                if (!atualizado) {
                    mostrarMensagem("Não foi possível atualizar o cliente.");
                    return;
                }

                mostrarMensagem("Cliente atualizado com sucesso.");
            }

            carregarClientes();
            limparCampos();

        } catch (SQLException | IOException e) {
            mostrarMensagem("Erro ao salvar o cliente.");
            e.printStackTrace();
        }
    }

    /**
     * Exclui o cliente selecionado. Usa Alert CONFIRMATION (showAndWait devolve
     * um Optional<ButtonType> — padrão de diálogo modal do JavaFX) e só exclui
     * com OK. O catch traduz violação de FK (cliente com agendamentos) numa
     * mensagem específica para o usuário.
     */
    @FXML
    private void excluir() {

        if (usuario == null || usuario.getIdUsuario() == null) {
            mostrarMensagem("Usuário não identificado.");
            return;
        }

        Cliente selecionado =
                tabelaClientes.getSelectionModel().getSelectedItem();

        if (selecionado == null) {
            mostrarMensagem("Selecione um cliente para excluir.");
            return;
        }

        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);

        confirmacao.setTitle("Excluir cliente");
        confirmacao.setHeaderText(
            "Deseja realmente excluir este cliente?"
        );
        confirmacao.setContentText(selecionado.getNome());

        Optional<ButtonType> resposta = confirmacao.showAndWait();

        if (resposta.isEmpty()
                || resposta.get() != ButtonType.OK) {
            return;
        }

        try {
            boolean excluido = clienteDAO.excluir(
                selecionado.getIdCliente(),
                usuario.getIdUsuario()
            );

            if (excluido) {
                carregarClientes();
                limparCampos();
                mostrarMensagem("Cliente excluído com sucesso.");
            } else {
                mostrarMensagem("Não foi possível excluir o cliente.");
            }

        } catch (SQLException | IOException e) {
            mostrarMensagem(
                "Erro ao excluir. Verifique se existem agendamentos vinculados."
            );
            e.printStackTrace();
        }
    }

    @FXML
    private void limpar() {

        tabelaClientes.getSelectionModel().clearSelection();
        limparCampos();

        mensagem.setText("Novo cadastro de cliente.");
        campoNome.requestFocus();
    }

    /**
     * Listener da seleção da tabela: preenche o formulário com a linha
     * selecionada (modo edição) ou limpa tudo se a seleção acabou (null).
     * Recebe null quando a seleção é limpa — por isso o if inicial.
     */
    private void preencherFormulario(Cliente cliente) {

        if (cliente == null) {
            campoNome.clear();
            campoTelefone.clear();
            campoEmail.clear();
            campoObservacoes.clear();
            return;
        }

        campoNome.setText(cliente.getNome());

        campoTelefone.setText(
            cliente.getTelefone() == null ? "" : cliente.getTelefone()
        );

        campoEmail.setText(
            cliente.getEmail() == null ? "" : cliente.getEmail()
        );

        campoObservacoes.setText(
            cliente.getObservacoes() == null
                ? ""
                : cliente.getObservacoes()
        );

        mensagem.setText("Editando: " + cliente.getNome());
    }

    /**
     * Limpa seleção e campos. Chamar clearSelection() ANTES de limpar os campos
     * evita efeito indesejado: mudar a seleção dispararia o listener de
     * preencherFormulario e reporia dados no formulário.
     */
    private void limparCampos() {

        tabelaClientes.getSelectionModel().clearSelection();

        campoNome.clear();
        campoTelefone.clear();
        campoEmail.clear();
        campoObservacoes.clear();
    }

    private void mostrarMensagem(String texto) {
        mensagem.setText(texto);
    }
}
