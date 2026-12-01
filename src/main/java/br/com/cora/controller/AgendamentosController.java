package br.com.cora.controller;

import br.com.cora.dao.AgendamentoDAO;
import br.com.cora.dao.ClienteDAO;
import br.com.cora.model.Agendamento;
import br.com.cora.model.Cliente;
import br.com.cora.model.Usuario;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import javafx.beans.property.ReadOnlyStringWrapper;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Controller da tela de Agendamentos (Agendamentos.fxml) — CRUD completo
 * (RF08–RF11). Segue o mesmo padrão do ClientesController: @FXML injetados
 * via fx:id, initialize() configurando colunas/combos, salvar()/excluir()/limpar()
 * nos botões, DAO para toda persistência e usuario via setUsuario().
 * <p>
 * Diferenças notáveis em relação a Clientes:
 * - combo de status com valores fixos (mesmos do CHECK do banco);
 * - combo de clientes preenchido com os clientes DO usuário logado;
 * - campoHorario é um TextField validado com LocalTime.parse (formato HH:mm);
 * - coluna de status tem cellFactory custom que colore o texto por status;
 * - coluna de cliente resolve o nome a partir do id via stream sobre a lista.
 */
public class AgendamentosController {

    @FXML private TableView<Agendamento> tabelaAgendamentos;
    @FXML private TableColumn<Agendamento, Integer> colunaId;
    @FXML private TableColumn<Agendamento, String> colunaData;
    @FXML private TableColumn<Agendamento, String> colunaHorario;
    @FXML private TableColumn<Agendamento, String> colunaDescricao;
    @FXML private TableColumn<Agendamento, String> colunaStatus;
    @FXML private TableColumn<Agendamento, String> colunaCliente;

    @FXML private DatePicker campoData;
    @FXML private TextField campoHorario;
    @FXML private TextField campoDescricao;
    @FXML private ComboBox<Cliente> campoCliente;
    @FXML private ComboBox<String> campoStatus;
    @FXML private Label mensagem;

    private final AgendamentoDAO agendamentoDAO = new AgendamentoDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();

    private final ObservableList<Agendamento> agendamentos =
            FXCollections.observableArrayList();

    private final ObservableList<Cliente> clientes =
            FXCollections.observableArrayList();

    private Usuario usuario;

    private static final DateTimeFormatter FORMATO_HORARIO =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private void initialize() {

        colunaId.setCellValueFactory(
            new PropertyValueFactory<>("idAgendamento")
        );

        colunaData.setCellValueFactory(dados ->
            new ReadOnlyStringWrapper(
                dados.getValue().getData().format(FORMATO_DATA)
            )
        );

        colunaHorario.setCellValueFactory(dados ->
            new ReadOnlyStringWrapper(
                dados.getValue().getHorario().format(FORMATO_HORARIO)
            )
        );

        colunaDescricao.setCellValueFactory(
            new PropertyValueFactory<>("descricao")
        );

        colunaStatus.setCellValueFactory(
            new PropertyValueFactory<>("status")
        );

        colunaStatus.setCellFactory(coluna -> new javafx.scene.control.TableCell<Agendamento, String>() {
            @Override
            protected void updateItem(String status, boolean vazio) {
                super.updateItem(status, vazio);

                if (vazio || status == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                setText(status);

                switch (status) {
                    case "PENDENTE" ->
                        setStyle("-fx-text-fill: #987326; -fx-font-weight: bold;");
                    case "CONFIRMADO" ->
                        setStyle("-fx-text-fill: #3E6E64; -fx-font-weight: bold;");
                    case "REALIZADO" ->
                        setStyle("-fx-text-fill: #315B83; -fx-font-weight: bold;");
                    case "CANCELADO" ->
                        setStyle("-fx-text-fill: #8B2635; -fx-font-weight: bold;");
                    case "FALTA" ->
                        setStyle("-fx-text-fill: #77716D; -fx-font-weight: bold;");
                    default -> setStyle("");
                }
            }
        });

        colunaCliente.setCellValueFactory(dados -> {
            Integer idCliente = dados.getValue().getIdCliente();

            String nome = clientes.stream()
                .filter(c -> c.getIdCliente().equals(idCliente))
                .map(Cliente::getNome)
                .findFirst()
                .orElse("Cliente não encontrado");

            return new ReadOnlyStringWrapper(nome);
        });

        tabelaAgendamentos.setItems(agendamentos);

        campoStatus.setItems(FXCollections.observableArrayList(
            "PENDENTE",
            "CONFIRMADO",
            "REALIZADO",
            "CANCELADO",
            "FALTA"
        ));

        campoStatus.setValue("PENDENTE");

        campoCliente.setConverter(new StringConverter<Cliente>() {
            @Override
            public String toString(Cliente cliente) {
                return cliente == null ? "" : cliente.getNome();
            }

            @Override
            public Cliente fromString(String texto) {
                return null;
            }
        });

        tabelaAgendamentos.getSelectionModel()
            .selectedItemProperty()
            .addListener((observacao, anterior, selecionado) ->
                preencherFormulario(selecionado)
            );
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;

        if (usuario != null && usuario.getIdUsuario() != null) {
            carregarClientes();
            carregarAgendamentos();
        } else {
            mostrarMensagem("Não foi possível identificar o usuário.");
        }
    }

    /**
     * Carrega no ComboBox apenas os clientes do usuário logado — já na carga da
     * tela garante que só clientes próprios podem ser escolhidos (primeira
     * camada da RB03; a segunda é a FK composta no banco).
     */
    private void carregarClientes() {
        try {
            clientes.setAll(
                clienteDAO.listarPorUsuario(usuario.getIdUsuario())
            );
            campoCliente.setItems(clientes);

        } catch (SQLException | IOException e) {
            mostrarMensagem("Erro ao carregar os clientes.");
            e.printStackTrace();
        }
    }

    private void carregarAgendamentos() {
        try {
            agendamentos.setAll(
                agendamentoDAO.listarPorUsuario(usuario.getIdUsuario())
            );

        } catch (SQLException | IOException e) {
            mostrarMensagem("Erro ao carregar os agendamentos.");
            e.printStackTrace();
        }
    }

    /**
     * Salva o agendamento (inserir ou atualizar, conforme seleção na tabela).
     * Validações (RF12) antes de qualquer SQL: usuário, existência de clientes,
     * data preenchida, horário no formato HH:mm (LocalTime.parse com
     * DateTimeParseException), descrição até 255 chars, cliente e status
     * escolhidos. Só então monta o objeto e chama o DAO.
     * Método longo: concentra validação + montagem + persistência num fluxo só.
     */
    @FXML
    private void salvar() {

        if (usuario == null || usuario.getIdUsuario() == null) {
            mostrarMensagem("Usuário não identificado.");
            return;
        }

        if (clientes.isEmpty()) {
            mostrarMensagem("Cadastre um cliente antes de criar um agendamento.");
            return;
        }

        if (campoData.getValue() == null) {
            mostrarMensagem("Informe a data do agendamento.");
            campoData.requestFocus();
            return;
        }

        if (campoHorario.getText() == null
                || campoHorario.getText().trim().isEmpty()) {
            mostrarMensagem("Informe o horário do agendamento.");
            campoHorario.requestFocus();
            return;
        }

        LocalTime horario;

        // LocalTime.parse lança DateTimeParseException. Ela é UNCHECKED
        // (RuntimeException): é filha de DateTimeException, que herda de
        // RuntimeException — por isso o compilador NÃO obriga o try/catch.
        // O catch aqui é opcional mas proposital: horário digitado errado é
        // fluxo esperado do usuário, não situação excepcional.
        try {
            horario = LocalTime.parse(
                campoHorario.getText().trim(),
                FORMATO_HORARIO
            );
        } catch (DateTimeParseException e) {
            // Exceção UNCHECKED capturada propositadamente: entrada inválida do
            // usuário vira mensagem de validação, não erro de sistema.
            mostrarMensagem("Informe um horário válido no formato HH:mm.");
            campoHorario.requestFocus();
            return;
        }

        if (campoDescricao.getText().trim().length() > 255) {
            mostrarMensagem("A descrição deve ter no máximo 255 caracteres.");
            campoDescricao.requestFocus();
            return;
        }

        Cliente clienteSelecionado = campoCliente.getValue();

        if (clienteSelecionado == null) {
            mostrarMensagem("Selecione um cliente.");
            campoCliente.requestFocus();
            return;
        }

        String status = campoStatus.getValue();

        if (status == null) {
            mostrarMensagem("Selecione o status do agendamento.");
            campoStatus.requestFocus();
            return;
        }

        String descricao = campoDescricao.getText().trim();

        Agendamento agendamento = new Agendamento(
            null,
            campoData.getValue(),
            horario,
            descricao.isEmpty() ? null : descricao,
            status,
            usuario.getIdUsuario(),
            clienteSelecionado.getIdCliente()
        );

        Agendamento selecionado =
                tabelaAgendamentos.getSelectionModel().getSelectedItem();

        try {
            if (selecionado == null) {
                agendamentoDAO.inserir(
                    agendamento,
                    usuario.getIdUsuario()
                );

                mostrarMensagem("Agendamento cadastrado com sucesso.");

            } else {
                agendamento.setIdAgendamento(
                    selecionado.getIdAgendamento()
                );

                boolean atualizado = agendamentoDAO.atualizar(
                    agendamento,
                    usuario.getIdUsuario()
                );

                if (!atualizado) {
                    mostrarMensagem("Não foi possível atualizar o agendamento.");
                    return;
                }

                mostrarMensagem("Agendamento atualizado com sucesso.");
            }

            carregarAgendamentos();
            limparCampos();

        } catch (SQLException | IOException e) {
            // SQLException VERIFICADA: pode vir de violação de FK/CHECK/NOT NULL,
            // conexão etc. Mensagem genérica + stack trace no console.
            mostrarMensagem("Erro ao salvar o agendamento.");
            e.printStackTrace();
        }
    }

    /**
     * Exclui o agendamento selecionado, com confirmação via Alert (showAndWait
     * → Optional<ButtonType>). Mesmo padrão do ClientesController.excluir().
     */
    @FXML
    private void excluir() {

        if (usuario == null || usuario.getIdUsuario() == null) {
            mostrarMensagem("Usuário não identificado.");
            return;
        }

        Agendamento selecionado =
            tabelaAgendamentos.getSelectionModel().getSelectedItem();

        if (selecionado == null) {
            mostrarMensagem("Selecione um agendamento para excluir.");
            return;
        }

        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Excluir agendamento");
        confirmacao.setHeaderText("Deseja realmente excluir este agendamento?");
        confirmacao.setContentText(
            selecionado.getData() + " às " + selecionado.getHorario()
        );

        Optional<ButtonType> resposta = confirmacao.showAndWait();

        if (resposta.isEmpty()
                || resposta.get() != ButtonType.OK) {
            return;
        }

        try {
            boolean excluido = agendamentoDAO.excluir(
                selecionado.getIdAgendamento(),
                usuario.getIdUsuario()
            );

            if (excluido) {
                carregarAgendamentos();
                limparCampos();
                mostrarMensagem("Agendamento excluído com sucesso.");
            } else {
                mostrarMensagem("Não foi possível excluir o agendamento.");
            }

        } catch (SQLException | IOException e) {
            mostrarMensagem("Erro ao excluir o agendamento.");
            e.printStackTrace();
        }
    }

    @FXML
    private void limpar() {
        tabelaAgendamentos.getSelectionModel().clearSelection();
        limparCampos();
        mensagem.setText("Novo cadastro de agendamento.");
        campoData.requestFocus();
    }

    private void preencherFormulario(Agendamento agendamento) {

        if (agendamento == null) {
            campoData.setValue(null);
            campoHorario.clear();
            campoDescricao.clear();
            campoCliente.setValue(null);
            campoStatus.setValue("PENDENTE");
            return;
        }

        campoData.setValue(agendamento.getData());
        campoHorario.setText(
            agendamento.getHorario().format(FORMATO_HORARIO)
        );
        campoDescricao.setText(
    agendamento.getDescricao() == null
        ? ""
        : agendamento.getDescricao()
);
        Cliente cliente = clientes.stream()
            .filter(c -> c.getIdCliente().equals(agendamento.getIdCliente()))
            .findFirst()
            .orElse(null);

        campoCliente.setValue(cliente);
        campoStatus.setValue(agendamento.getStatus());

        mensagem.setText("Editando agendamento #" +
            agendamento.getIdAgendamento());
    }

    private void limparCampos() {
        tabelaAgendamentos.getSelectionModel().clearSelection();
        campoData.setValue(null);
        campoHorario.clear();
        campoDescricao.clear();
        campoCliente.setValue(null);
        campoStatus.setValue("PENDENTE");
    }

    private void mostrarMensagem(String texto) {
        mensagem.setText(texto);
    }
}

