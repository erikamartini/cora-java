
/**
 * Representa um cliente atendido pelo profissional (entidade "cliente" no PostgreSQL).
 * <p>
 * Todo cliente pertence a exatamente um Usuario (coluna id_usuario). Isso é o
 * relacionamento 1:N Usuario → Cliente e, no objeto Java, o vínculo é
 * representado apenas pelo identificador (idUsuario), e não por uma referência
 * a um objeto Usuario — é a forma mais comum de mapear FK em um POJO.
 * <p>
 * Correspondência com a tabela "cliente":
 * <ul>
 *   <li>idCliente   → id_cliente (PK, gerada pelo banco)</li>
 *   <li>nome        → nome (obrigatório no banco)</li>
 *   <li>telefone    → telefone</li>
 *   <li>email       → email</li>
 *   <li>observacoes → observacoes (TEXT, campo livre)</li>
 *   <li>idUsuario   → id_usuario (FK para usuario.id_usuario)</li>
 * </ul>
 * Os campos opcionais (telefone, email, observacoes) recebem null quando não
 * preenchidos — o DAO grava null e o banco guarda NULL na coluna.
 */
package br.com.cora.model;

public class Cliente {

    private Integer idCliente;
    private String nome;
    private String telefone;
    private String email;
    private String observacoes;
    private Integer idUsuario;

    /**
     * Construtor vazio, usado quando o objeto é preenchido campo a campo
     * (por exemplo na tela de cadastro antes de gravar).
     */
    public Cliente() {
    }

    /**
     * Construtor completo, usado pelos DAOs ao converter ResultSet em objeto.
     * A ordem dos parâmetros segue exatamente a ordem das colunas no SELECT.
     */
    public Cliente(Integer idCliente, String nome, String telefone,
                   String email, String observacoes, Integer idUsuario) {

        this.idCliente = idCliente;
        this.nome = nome;
        this.telefone = telefone;
        this.email = email;
        this.observacoes = observacoes;
        this.idUsuario = idUsuario;
    }

    // Getters e Setters
    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }
}
