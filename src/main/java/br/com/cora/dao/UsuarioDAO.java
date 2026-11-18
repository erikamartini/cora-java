package br.com.cora.dao;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.mindrot.jbcrypt.BCrypt;

import br.com.cora.database.Conexao;
import br.com.cora.model.Usuario;

public class UsuarioDAO {

    // CADASTRAR USUARIO
    public void inserir(Usuario usuario) throws SQLException, IOException {

        if (usuario.getSenhaHash() == null || usuario.getSenhaHash().isBlank()) {
            throw new IllegalArgumentException(
                "O usuario precisa ter uma senha protegida por BCrypt."
            );
        }

        String sql = "INSERT INTO usuario (nome, email, telefone, senha_hash) "
                   + "VALUES (?, ?, ?, ?)";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getEmail());
            stmt.setString(3, usuario.getTelefone());
            stmt.setString(4, usuario.getSenhaHash());

            stmt.executeUpdate();
        }
    }

    // CADASTRAR USUARIO COM SENHA
    public void inserirComSenha(Usuario usuario, String senha)
            throws SQLException, IOException {

        validarSenha(senha);

        String hash = BCrypt.hashpw(senha, BCrypt.gensalt(12));
        usuario.setSenhaHash(hash);

        inserir(usuario);
    }

    // LISTAR TODOS OS USUARIOS
    public List<Usuario> listarTodos() throws SQLException, IOException {

        String sql = "SELECT id_usuario, nome, email, telefone "
                   + "FROM usuario ORDER BY id_usuario";

        List<Usuario> usuarios = new ArrayList<>();

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql);
             ResultSet resultado = stmt.executeQuery()) {

            while (resultado.next()) {

                Usuario usuario = new Usuario(
                    resultado.getInt("id_usuario"),
                    resultado.getString("nome"),
                    resultado.getString("email"),
                    resultado.getString("telefone")
                );

                usuarios.add(usuario);
            }
        }

        return usuarios;
    }

    // ATUALIZAR DADOS DO USUARIO
    public boolean atualizar(Usuario usuario)
            throws SQLException, IOException {

        String sql = "UPDATE usuario "
                   + "SET nome = ?, email = ?, telefone = ? "
                   + "WHERE id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getEmail());
            stmt.setString(3, usuario.getTelefone());
            stmt.setInt(4, usuario.getIdUsuario());

            return stmt.executeUpdate() > 0;
        }
    }

    // EXCLUIR USUARIO
    public boolean excluir(int idUsuario)
            throws SQLException, IOException {

        String sql = "DELETE FROM usuario WHERE id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idUsuario);

            return stmt.executeUpdate() > 0;
        }
    }

    // DEFINIR OU REDEFINIR SENHA
    public boolean definirSenha(int idUsuario, String senha)
            throws SQLException, IOException {

        validarSenha(senha);

        String hash = BCrypt.hashpw(senha, BCrypt.gensalt(12));

        String sql = "UPDATE usuario SET senha_hash = ? "
                   + "WHERE id_usuario = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, hash);
            stmt.setInt(2, idUsuario);

            return stmt.executeUpdate() > 0;
        }
    }

    // AUTENTICAR USUARIO
    public Usuario autenticar(String email, String senha)
            throws SQLException, IOException {

        if (email == null || email.isBlank()
                || senha == null || senha.isEmpty()) {
            return null;
        }

        String sql = "SELECT id_usuario, nome, email, telefone, senha_hash "
                   + "FROM usuario WHERE email = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setString(1, email.trim());

            try (ResultSet resultado = stmt.executeQuery()) {

                if (resultado.next()) {

                    String hash = resultado.getString("senha_hash");

                    if (hash == null || !BCrypt.checkpw(senha, hash)) {
                        return null;
                    }

                    return new Usuario(
                        resultado.getInt("id_usuario"),
                        resultado.getString("nome"),
                        resultado.getString("email"),
                        resultado.getString("telefone")
                    );
                }
            }
        }

        return null;
    }

    // VALIDAR SENHA
    private void validarSenha(String senha) {

        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException(
                "A senha deve possuir pelo menos 8 caracteres."
            );
        }
    }
}