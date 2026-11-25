package br.com.cora.controller;

import br.com.cora.dao.AgendamentoDAO;
import br.com.cora.dao.ClienteDAO;
import br.com.cora.model.Agendamento;
import br.com.cora.model.Cliente;
import br.com.cora.model.Usuario;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller do painel principal (Dashboard.fxml).
 * <p>
 * Responsabilidades: dar boas-vindas ao usuário logado, exibir três
 * indicadores (atendimentos de hoje, pendentes, cancelados) e a tabela dos
 * 5 próximos atendimentos. Também é o "hub de navegação": os botões
 * abrirClientes/abrirAgendamentos carregam os respectivos FXML dentro do
 * StackPane central (navegação por troca de conteúdo, sem trocar de Scene).
 * <p>
 * Comunicação: recebe o Usuario autenticado via setUsuario() (chamado pelo
 * LoginController logo após o load do FXML) e, a partir do id dele, busca
 * tudo via AgendamentoDAO/ClienteDAO — sempre filtrado pelo id, garantindo
 * que só os dados do próprio usuário aparecem (RB01).
 */
public class DashboardController {

    @FXML
    private Label nomeUsuario;

    @FXML
    private StackPane conteudoCentral;

    @FXML
    private VBox painelInicial;

    @FXML
    private Label totalHoje;

    @FXML
    private Label totalPendentes;

    @FXML
    private Label totalCancelados;

    @FXML
    private TableView<Agendamento> tabelaProximos;

    @FXML
    private TableColumn<Agendamento, String> colunaDataProximo;

    @FXML
    private TableColumn<Agendamento, String> colunaHorarioProximo;

    @FXML
    private TableColumn<Agendamento, String> colunaClienteProximo;

    @FXML
    private TableColumn<Agendamento, String> colunaDescricaoProximo;

    @FXML
    private TableColumn<Agendamento, String> colunaStatusProximo;

    private final AgendamentoDAO agendamentoDAO = new AgendamentoDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();

    private final ObservableList<Agendamento> proximosAtendimentos =
            FXCollections.observableArrayList();

    private Usuario usuario;

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter FORMATO_HORARIO =
            DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    public void initialize() {
        colunaDataProximo.setCellValueFactory(dados ->
                new ReadOnlyStringWrapper(
                        dados.getValue().getData().format(FORMATO_DATA)
                )
        );

        colunaHorarioProximo.setCellValueFactory(dados ->
                new ReadOnlyStringWrapper(
                        dados.getValue().getHorario().format(FORMATO_HORARIO)
                )
        );

        colunaClienteProximo.setCellValueFactory(dados ->
                new ReadOnlyStringWrapper(
                        obterNomeCliente(dados.getValue().getIdCliente())
                )
        );

        colunaDescricaoProximo.setCellValueFactory(dados ->
                new ReadOnlyStringWrapper(
                        dados.getValue().getDescricao() == null
                                || dados.getValue().getDescricao().isBlank()
                                ? "—"
                                : dados.getValue().getDescricao()
                )
        );

        colunaStatusProximo.setCellValueFactory(dados ->
                new ReadOnlyStringWrapper(dados.getValue().getStatus())
        );

        tabelaProximos.setItems(proximosAtendimentos);
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;

        if (usuario != null) {
            nomeUsuario.setText(usuario.getNome());
            atualizarPainel();
        }
    }

    @FXML
    private void abrirDashboard() {
        atualizarPainel();
        conteudoCentral.getChildren().setAll(painelInicial);
    }

    @FXML
    private void abrirClientes() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/br/com/cora/view/Clientes.fxml")
            );

            Parent tela = loader.load();

            ClientesController controller = loader.getController();
            controller.setUsuario(usuario);

            conteudoCentral.getChildren().setAll(tela);

        } catch (IOException e) {
            mostrarErro("Não foi possível abrir a tela de clientes.");
            e.printStackTrace();
        }
    }

    @FXML
    private void abrirAgendamentos() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/br/com/cora/view/Agendamentos.fxml")
            );

            Parent tela = loader.load();

            AgendamentosController controller = loader.getController();
            controller.setUsuario(usuario);

            conteudoCentral.getChildren().setAll(tela);

        } catch (IOException e) {
            mostrarErro("Não foi possível abrir a tela de agendamentos.");
            e.printStackTrace();
        }
    }

    /**
     * Recalcula todos os indicadores do painel a partir das listas do banco:
     * - "hoje": agendamentos do dia corrente que não estão cancelados;
     * - "pendentes": status PENDENTE;
     * - "cancelados": status CANCELADO;
     * - "próximos": hoje inteiro + datas futuras, ainda não concluídos
     *   (exclui CANCELADO, REALIZADO e FALTA), limitado a 5.
     * As contagens usam Streams (filter + count) — bom exemplo de API funcional
     * sobre a lista de objetos vinda do DAO.
     */
    private void atualizarPainel() {
        if (usuario == null || usuario.getIdUsuario() == null) {
            return;
        }

        try {
            int idUsuario = usuario.getIdUsuario();

            List<Agendamento> agendamentos =
                    agendamentoDAO.listarPorUsuario(idUsuario);

            List<Cliente> clientes =
                    clienteDAO.listarPorUsuario(idUsuario);

            // IMPORTANTE: o cache de nomes é atualizado ANTES do setAll() no
            // fim do método — as cellFactory da tabela leem este campo no
            // momento em que cada linha é criada, por isso a ordem garante
            // que a coluna "Cliente" já nasce com o nome correto.
            nomesClientes.clear();

            for (Cliente cliente : clientes) {
                nomesClientes.put(cliente.getIdCliente(), cliente.getNome());
            }

            LocalDate hoje = LocalDate.now();

            long quantidadeHoje = agendamentos.stream()
                    .filter(a -> a.getData().equals(hoje))
                    .filter(a -> !"CANCELADO".equals(a.getStatus()))
                    .count();

            long quantidadePendentes = agendamentos.stream()
                    .filter(a -> "PENDENTE".equals(a.getStatus()))
                    .count();

            long quantidadeCancelados = agendamentos.stream()
                    .filter(a -> "CANCELADO".equals(a.getStatus()))
                    .count();

            totalHoje.setText(String.valueOf(quantidadeHoje));
            totalPendentes.setText(String.valueOf(quantidadePendentes));
            totalCancelados.setText(String.valueOf(quantidadeCancelados));

            List<Agendamento> proximos = agendamentos.stream()
                    .filter(a -> {
                        // "Próximos" = hoje inteiro OU datas futuras. O horário
                        // do dia não é considerado: um atendimento de hoje que
                        // já passou continua sendo "de hoje" e aparece na lista
                        // (relevante para a demonstração à noite/ fim do dia).
                        boolean futuro = !a.getData().isBefore(hoje);

                        boolean statusValido =
                                !"CANCELADO".equals(a.getStatus())
                                && !"REALIZADO".equals(a.getStatus())
                                && !"FALTA".equals(a.getStatus());

                        return futuro && statusValido;
                    })
                    .limit(5)
                    .collect(Collectors.toList());

            // setAll() dispara a (re)criação das linhas da tabela — e é por
            // isso que precisa vir DEPOIS da atualização do cache de nomes.
            proximosAtendimentos.setAll(proximos);

        } catch (SQLException | IOException e) {
            // Exceções verificadas do JDBC/properties: transformadas em
            // diálogo de erro para o usuário; stack trace vai ao console.
            mostrarErro("Não foi possível carregar os dados da visão geral.");
            e.printStackTrace();
        }
    }

    /**
     * Cache local id_cliente → nome, preenchido no início de atualizarPainel()
     * e consultado pela cellFactory da coluna "Cliente". A cellFactory roda
     * no momento em que a linha é criada — por isso atualizarPainel() preenche
     * este cache ANTES de repovoar a lista da tabela (proximosAtendimentos).
     * Com HashMap mutável em vez de reatribuição, a referência lida pelas
     * factories nunca fica desatualizada (evita "Cliente não encontrado").
     */
    private final Map<Integer, String> nomesClientes = new HashMap<>();

    /**
     * Nome do cliente para exibir na tabela; valores padrão amigáveis quando
     * o id é null ou não está no cache.
     */
    private String obterNomeCliente(Integer idCliente) {
        if (idCliente == null) {
            return "—";
        }

        return nomesClientes.getOrDefault(idCliente, "Cliente não encontrado");
    }

    /**
     * Exibe diálogo modal de erro (Alert do JavaFX) — padrão de tratamento
     * visual de falhas deste controller.
     */
    private void mostrarErro(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Erro");
        alerta.setHeaderText("Falha ao carregar o painel");
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }
}