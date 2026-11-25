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

/**
 * DAO do Usuario: acesso ao banco para cadastro, consulta, atualização,
 * exclusão e — o mais importante — AUTENTICAÇÃO.
 * <p>
 * Segurança de senhas (regra RB05): nenhuma senha em texto puro toca o banco.
 * Tudo passa por BCrypt:
 * - na gravação: BCrypt.hashpw(senha, gensalt(12)) gera um hash com "salt"
 *   embutido (fator de custo 12 = 2^12 iterações internas);
 * - na verificação: BCrypt.checkpw(senhaDigitada, hashDoBanco) recalcula
 *   e compara em tempo constante. Mesmo que duas pessoas tenham a mesma senha,
 *   os hashes são diferentes (salt aleatório), o que derrotaria tabelas de rainbow.
 * <p>
 * O DAO lança IllegalArgumentException (exceção NÃO verificada) quando a
 * senha não atende à política — decisão de design: erro de validação de
 * entrada é culpa do chamador, não falha de ambiente, então não precisa
 * ser declarado no throws.
 */
public class UsuarioDAO {

    /**
     * Insere um usuário já com o hash da senha preenchido.
     * Método interno: é chamado por inserirComSenha após o hash ser criado.
     * Se o objeto chegar sem hash, a validação falha — nunca gravamos senha vazia.
     */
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

    /**
     * Fluxo completo de cadastro com senha: valida a política (mín. 8 chars),
     * gera o hash BCrypt, anexa o hash ao objeto e delega o INSERT ao inserir().
     * É o método que a aplicação (e o teste de integração) realmente usa.
     */
    public void inserirComSenha(Usuario usuario, String senha)
            throws SQLException, IOException {

        validarSenha(senha);

        String hash = BCrypt.hashpw(senha, BCrypt.gensalt(12));
        usuario.setSenhaHash(hash);

        inserir(usuario);
    }

    /**
     * Lista usuários SEM a coluna senha_hash (o SELECT não a traz). Um detalhe
     * de segurança: o hash não circula pela memória da aplicação sem necessidade.
     */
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

    /**
     * Atualiza apenas os dados de perfil (nome, email, telefone) — nunca a
     * senha, que tem seu próprio fluxo em definirSenha().
     */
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

    /**
     * Redefine a senha de um usuário: valida a política, gera novo hash BCrypt
     * e grava apenas a coluna senha_hash. Usado pelo utilitário
     * ConfigurarSenhasIniciais (console) na primeira configuração do sistema.
     */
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

    /**
     * Autenticação (RF01/RB05): busca o usuário pelo e-mail, recupera o hash
     * do banco e usa BCrypt.checkpw para comparar a senha digitada com o hash.
     * <p>
     * Ponto de segurança: em caso de falha o método devolve null SEM dizer
     * se o problema foi o e-mail ou a senha — mensagem genérica
     * "E-mail ou senha inválidos" na tela, o que evita revelar quais e-mails
     * existem no sistema (user enumeration).
     */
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

    /**
     * Política de senha (mínimo 8 caracteres). Lança IllegalArgumentException
     * — unchecked — porque é erro de uso da API, não falha de runtime.
     */
    private void validarSenha(String senha) {

        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException(
                "A senha deve possuir pelo menos 8 caracteres."
            );
        }
    }
}