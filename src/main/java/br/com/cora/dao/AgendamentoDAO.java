package br.com.cora.dao;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.com.cora.database.Conexao;
import br.com.cora.model.Agendamento;

/**
 * DAO da entidade Agendamento — mesmo padrão do ClienteDAO.
 * <p>
 * Dois detalhes exclusivos desta entidade:
 * 1. Conversão de tipos java.time ↔ java.sql: o objeto usa LocalDate/LocalTime,
 *    mas o JDBC clássico fala java.sql.Date/Time. A conversão é feita com
 *    java.sql.Date.valueOf(LocalDate) e java.sql.Time.valueOf(LocalTime).
 * 2. Isolamento duplo: o idUsuario entra no WHERE E também na FK composta —
 *    se alguém tentar gravar um agendamento para um cliente de outro usuário,
 *    o PostgreSQL rejeita com violação de chave estrangeira (SQLState 23503).
 *    O teste de integração do projeto confirma esse comportamento.
 */
public class AgendamentoDAO {

    /**
     * Grava um novo agendamento. O id_usuario vai em DUAS colunas:
     * na própria coluna id_usuario e na FK composta (id_cliente, id_usuario),
     * o que força a coerência entre agendamento e cliente.
     */
    public void inserir(Agendamento agendamento, int idUsuario)
            throws SQLException, IOException {

        String sql = "INSERT INTO agendamento "
                + "(data, horario, descricao, status, id_usuario, id_cliente) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setDate(1, java.sql.Date.valueOf(agendamento.getData()));
            stmt.setTime(2, java.sql.Time.valueOf(agendamento.getHorario()));
            stmt.setString(3, agendamento.getDescricao());
            stmt.setString(4, agendamento.getStatus());
            stmt.setInt(5, idUsuario);
            stmt.setInt(6, agendamento.getIdCliente());

            stmt.executeUpdate();
        }
    }

    /**
     * Consulta os agendamentos do usuário logado, ordenados por data e horário
     * (é essa ordenação que alimenta a lista "próximos atendimentos" do dashboard).
     * Converte cada linha do ResultSet em Agendamento usando os métodos
     * getDate/getTime, cujo .toLocalDate()/.toLocalTime() devolvem os tipos
     * modernos do java.time usados pelo model.
     */
    public List<Agendamento> listarPorUsuario(int idUsuario)
            throws SQLException, IOException {

        String sql = "SELECT * FROM agendamento "
                + "WHERE id_usuario = ? "
                + "ORDER BY data, horario";

        List<Agendamento> agendamentos = new ArrayList<>();

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idUsuario);

            try (ResultSet resultado = stmt.executeQuery()) {

                while (resultado.next()) {

                    Agendamento agendamento = new Agendamento(
                        resultado.getInt("id_agendamento"),
                        resultado.getDate("data").toLocalDate(),
                        resultado.getTime("horario").toLocalTime(),
                        resultado.getString("descricao"),
                        resultado.getString("status"),
                        resultado.getInt("id_usuario"),
                        resultado.getInt("id_cliente")
                    );

                    agendamentos.add(agendamento);
                }
            }
        }

        return agendamentos;
    }

    /**
     * Atualiza um agendamento apenas se ele pertencer ao usuário logado.
     * Igual ao ClienteDAO: retorna true somente se executeUpdate() afetar
     * pelo menos 1 linha.
     */
    public boolean atualizar(Agendamento agendamento, int idUsuario)
            throws SQLException, IOException {

        String sql = "UPDATE agendamento "
                + "SET data = ?, horario = ?, descricao = ?, "
                + "status = ?, id_cliente = ? "
                + "WHERE id_agendamento = ? AND id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setDate(1, java.sql.Date.valueOf(agendamento.getData()));
            stmt.setTime(2, java.sql.Time.valueOf(agendamento.getHorario()));
            stmt.setString(3, agendamento.getDescricao());
            stmt.setString(4, agendamento.getStatus());
            stmt.setInt(5, agendamento.getIdCliente());
            stmt.setInt(6, agendamento.getIdAgendamento());
            stmt.setInt(7, idUsuario);

            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Exclui um agendamento apenas se ele pertencer ao usuário logado.
     * Não há cascata envolvida: agendamento não tem filhos.
     */
    public boolean excluir(int idAgendamento, int idUsuario)
            throws SQLException, IOException {

        String sql = "DELETE FROM agendamento "
                + "WHERE id_agendamento = ? AND id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idAgendamento);
            stmt.setInt(2, idUsuario);

            return stmt.executeUpdate() > 0;
        }
    }
}
