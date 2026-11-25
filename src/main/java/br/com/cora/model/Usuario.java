/**
 * Representa um profissional do sistema CORA (entidade "usuario" no PostgreSQL).
 * <p>
 * Cada usuário é o dono da sua própria agenda: clientes e agendamentos sempre
 * pertencem a um usuário (relacionamento 1:N), e é por ele que o sistema filtra
 * tudo que é exibido. A classe é um POJO simples (só dados + acesso), porque a
 * persistência fica isolada em UsuarioDAO e a interface nos controllers.
 * <p>
 * Correspondência com a tabela "usuario":
 * <ul>
 *   <li>idUsuario  → id_usuario (PK, gerada pelo banco com IDENTITY)</li>
 *   <li>nome       → nome</li>
 *   <li>email      → email (único no banco — usado como login)</li>
 *   <li>telefone   → telefone</li>
 *   <li>senhaHash  → senha_hash (hash BCrypt, nunca a senha em texto puro)</li>
 * </ul>
 * Os atributos usam Integer/String (tipos de referência) porque o valor pode
 * ainda não existir: o id é null até o registro ser gravado e lido do banco,
 * o que também evita NullPointerException em partes da interface que testam null.
 */
package br.com.cora.model;

public class Usuario {

    private Integer idUsuario;
    private String nome;
    private String email;
    private String telefone;
    private String senhaHash;

    /**
     * Construtor vazio: exigido por convenção de POJO e usado quando o objeto
     * é montado campo a campo (setters) antes de ir para o banco.
     */
    public Usuario() {
    }

    /**
     * Construtor "completo de leitura": usado pelos DAOs ao converter cada
     * linha do ResultSet em objeto. Repare que ele NÃO recebe senhaHash —
     * o hash nunca precisa sair do banco para a memória da interface, o que
     * reduz a superfície onde a senha criptografada circula.
     */
    public Usuario(Integer idUsuario, String nome, String email, String telefone) {
        this.idUsuario = idUsuario;
        this.nome = nome;
        this.email = email;
        this.telefone = telefone;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Hash BCrypt da senha. Somente UsuarioDAO grava/verifica este valor;
     * nenhuma tela do sistema exibe ou manipula a senha original.
     */
    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }
}