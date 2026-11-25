package br.com.cora.dao;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.com.cora.database.Conexao;
import br.com.cora.model.Cliente;

/**
 * Padrão DAO (Data Access Object): concentra TODO o acesso ao banco para a
 * entidade Cliente. A interface (controllers) nunca monta SQL — ela chama
 * métodos com nomes de negócio (inserir, listarPorUsuario, atualizar, excluir)
 * e recebe objetos Cliente. Se amanhã o banco mudar, só esta classe muda.
 * <p>
 * Regra central de isolamento: todas as operações recebem o id do usuário
 * logado e o aplicam no WHERE. Assim, um profissional só consegue ver,
 * alterar ou excluir clientes que são seus (regra RB01 do projeto).
 * <p>
 * Detalhes técnicos que valem citação na defesa:
 * - PreparedStatement: o SQL tem "?" e os valores são associados por índice,
 *   o que impede SQL injection (nada digitado pelo usuário vira código SQL).
 * - try-with-resources: Connection, PreparedStatement e ResultSet são
 *   recursos que precisam ser fechados; o try com parênteses fecha cada um
 *   automaticamente, na ordem inversa de criação, mesmo se houver exceção.
 * - SQLException e IOException são EXCEÇÕES VERIFICADAS (checked): o
 *   compilador exige que sejam declaradas (throws) ou tratadas (try/catch).
 *   Aqui o DAO opta por propagá-las ao controller, que sabe mostrar
 *   mensagem amigável na tela.
 */
public class ClienteDAO {

    /**
     * Grava um novo cliente no banco.
     * <p>
     * O id não é enviado: a coluna id_cliente é GENERATED ALWAYS AS IDENTITY,
     * o próprio PostgreSQL gera o próximo valor. Por isso o objeto passado
     * pode ter idCliente == null; o id real só passa a existir na base (e,
     * se quisesse recuperá-lo no objeto, usaríamos Statement.RETURN_GENERATED_KEYS).
     *
     * @param cliente objeto já validado pelo controller (nome obrigatório etc.)
     * @throws SQLException erro de SQL (ex.: violação de NOT NULL/FK)
     * @throws IOException  se o arquivo db.properties não for encontrado/lido
     */
    public void inserir(Cliente cliente) throws SQLException, IOException {

        String sql = "INSERT INTO cliente "
                + "(nome, telefone, email, observacoes, id_usuario) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, cliente.getNome());
            stmt.setString(2, cliente.getTelefone());
            stmt.setString(3, cliente.getEmail());
            stmt.setString(4, cliente.getObservacoes());
            stmt.setInt(5, cliente.getIdUsuario());

            stmt.executeUpdate();
        }
    }

    /**
     * Consulta todos os clientes DO usuário informado (filtro de isolamento),
     * ordenados por id.
     * <p>
     * É aqui que o ResultSet vira objetos Java: para cada linha, lê-se cada
     * coluna com o método correspondente ao tipo (getString para VARCHAR,
     * getInt para INTEGER) e monta-se um Cliente via construtor completo.
     * Este é o coração da conversão objeto–relacional do projeto.
     */
    public List<Cliente> listarPorUsuario(int idUsuario)
            throws SQLException, IOException {

        String sql = "SELECT id_cliente, nome, telefone, email, "
                + "observacoes, id_usuario "
                + "FROM cliente WHERE id_usuario = ? "
                + "ORDER BY id_cliente";

        List<Cliente> clientes = new ArrayList<>();

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idUsuario);

            try (ResultSet resultado = stmt.executeQuery()) {

                while (resultado.next()) {

                    Cliente cliente = new Cliente(
                        resultado.getInt("id_cliente"),
                        resultado.getString("nome"),
                        resultado.getString("telefone"),
                        resultado.getString("email"),
                        resultado.getString("observacoes"),
                        resultado.getInt("id_usuario")
                    );

                    clientes.add(cliente);
                }
            }
        }

        return clientes;
    }

    /**
     * Atualiza os dados de um cliente, desde que ele pertença ao usuário logado
     * (WHERE id_cliente = ? AND id_usuario = ?). Retorna true se alguma linha
     * foi realmente alterada — executeUpdate() devolve o número de linhas
     * afetadas. Se o cliente não existir OU pertencer a outro usuário,
     * 0 linhas mudam e o método devolve false (o teste de integração explora
     * exatamente esse comportamento).
     */
    public boolean atualizar(Cliente cliente, int idUsuario)
            throws SQLException, IOException {

        String sql = "UPDATE cliente "
                + "SET nome = ?, telefone = ?, email = ?, observacoes = ? "
                + "WHERE id_cliente = ? AND id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, cliente.getNome());
            stmt.setString(2, cliente.getTelefone());
            stmt.setString(3, cliente.getEmail());
            stmt.setString(4, cliente.getObservacoes());
            stmt.setInt(5, cliente.getIdCliente());
            stmt.setInt(6, idUsuario);

            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Exclui um cliente apenas se ele pertencer ao usuário logado.
     * Retorna true se a exclusão aconteceu. Observação: o banco NÃO tem ON DELETE
     * CASCADE — se o cliente tiver agendamentos, o PostgreSQL rejeita o DELETE
     * com violação de FK (SQLState 23503), e a tela traduz isso em "verifique se
     * existem agendamentos vinculados".
     */
    public boolean excluir(int idCliente, int idUsuario)
            throws SQLException, IOException {

        String sql = "DELETE FROM cliente "
                + "WHERE id_cliente = ? AND id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idCliente);
            stmt.setInt(2, idUsuario);

            return stmt.executeUpdate() > 0;
        }
    }
}