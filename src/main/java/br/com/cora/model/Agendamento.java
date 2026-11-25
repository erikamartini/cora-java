
package br.com.cora.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Representa um atendimento agendado (entidade "agendamento" no PostgreSQL).
 * <p>
 * É a entidade que materializa os DOIS relacionamentos 1:N restantes:
 * <ul>
 *   <li>Usuario 1:N Agendamento (idUsuario)</li>
 *   <li>Cliente  1:N Agendamento (idCliente)</li>
 * </ul>
 * No banco, a ligação com o cliente é ainda mais forte: a FK é COMPOSTA,
 * (id_cliente, id_usuario) → cliente(id_cliente, id_usuario), garantindo que
 * só se pode agendar um cliente do próprio profissional. No objeto Java esse
 * cuidado se reflete em dois atributos que precisam ser coerentes entre si.
 * <p>
 * Correspondência com a tabela "agendamento":
 * <ul>
 *   <li>idAgendamento → id_agendamento (PK)</li>
 *   <li>data          → data  (DATE  ↔ LocalDate — data sem fuso horário)</li>
 *   <li>horario       → horario (TIME ↔ LocalTime — hora do dia)</li>
 *   <li>descricao     → descricao (VARCHAR(255), opcional)</li>
 *   <li>status        → status (VARCHAR com CHECK: PENDENTE, CONFIRMADO,
 *       REALIZADO, CANCELADO, FALTA; o default do banco é PENDENTE)</li>
 *   <li>idUsuario     → id_usuario (FK)</li>
 *   <li>idCliente     → id_cliente (FK composta com id_usuario)</li>
 * </ul>
 * LocalDate/LocalTime foram escolhidos porque representam exatamente o que
 * as colunas DATE e TIME significam (data e hora "puras", sem timezone),
 * e a API java.time converte de/para java.sql.Date/Time sem ambiguidade.
 */
public class Agendamento {

    private Integer idAgendamento;
    private LocalDate data;
    private LocalTime horario;
    private String descricao;
    private String status;
    private Integer idUsuario;
    private Integer idCliente;

    /**
     * Construtor vazio, usado quando os campos são definidos via setters.
     */
    public Agendamento() {
    }

    /**
     * Construtor completo (mesma ordem do SELECT do AgendamentoDAO).
     * Na tela de cadastro ele é chamado com idAgendamento = null — o banco
     * gera o id real por IDENTITY e o objeto só fica "completo" depois que
     * o registro é recarregado via consulta.
     */
    public Agendamento(Integer idAgendamento, LocalDate data,
                       LocalTime horario, String descricao,
                       String status, Integer idUsuario,
                       Integer idCliente) {

        this.idAgendamento = idAgendamento;
        this.data = data;
        this.horario = horario;
        this.descricao = descricao;
        this.status = status;
        this.idUsuario = idUsuario;
        this.idCliente = idCliente;
    }

    // Getters e Setters
    public Integer getIdAgendamento() {
        return idAgendamento;
    }

    public void setIdAgendamento(Integer idAgendamento) {
        this.idAgendamento = idAgendamento;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public LocalTime getHorario() {
        return horario;
    }

    public void setHorario(LocalTime horario) {
        this.horario = horario;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }
}
