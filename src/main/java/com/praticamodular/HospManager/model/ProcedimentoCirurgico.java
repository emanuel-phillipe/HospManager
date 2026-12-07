package com.praticamodular.HospManager.model;

import com.praticamodular.HospManager.exception.AtendimentoIndisponivelException;
import com.praticamodular.HospManager.exception.ProfissionalIncompativelException;
import com.praticamodular.HospManager.exception.RegraNegocioException;
import com.praticamodular.HospManager.exception.TransicaoInvalidaException;
import com.praticamodular.HospManager.model.enums.TipoCirurgia;
import com.praticamodular.HospManager.model.enums.StatusProcedimento;


import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Procedimento cirúrgico. Data/horário herdados de Atendimento são o AGENDAMENTO;
 * dataEfetiva/horarioEfetivo são preenchidos quando a cirurgia realmente começa.
 *
 * Ordem de uso esperada pelo serviço: validarCondicoes() -> cirurgiao.registrarProcedimento(this).
 * (validarCondicoes checa conflito de agenda, então deve rodar antes de registrar o procedimento no cirurgião.)
 */
@org.springframework.data.mongodb.core.mapping.Document("procedimentos")
public class ProcedimentoCirurgico extends Atendimento {

    @org.springframework.data.annotation.Transient
    private Cirurgiao cirurgiao;
    private String cirurgiaoId;
    private String descricao;
    private TipoCirurgia tipoCirurgia;
    private String sala;
    private LocalTime horarioFim;
    private String observacoesPreOperatorias;
    private String observacoesPosOperatorias;
    private LocalDate dataEfetiva;
    private LocalTime horarioEfetivo;
    private StatusProcedimento status = StatusProcedimento.AGENDADO;

    public ProcedimentoCirurgico() {}

    public ProcedimentoCirurgico(String id, Paciente paciente, LocalDate data, LocalTime horario,
                                 String observacoes, Cirurgiao cirurgiao, String descricao,
                                 TipoCirurgia tipoCirurgia, String observacoesPreOperatorias,
                                 String sala, LocalTime horarioFim) {
        this.id = id;
        this.pacienteId = paciente == null ? null : paciente.getId();
        this.data = data;
        this.horario = horario;
        this.observacoes = observacoes;
        this.cirurgiao = cirurgiao;
        this.cirurgiaoId = cirurgiao == null ? null : cirurgiao.getId();
        this.descricao = descricao;
        this.tipoCirurgia = tipoCirurgia;
        this.observacoesPreOperatorias = observacoesPreOperatorias;
        this.sala = normalizarSala(sala);
        this.horarioFim = horarioFim;
        validarDadosObrigatorios();
        validarReserva();
    }

    /** "sala 1" e " Sala 1 " são a mesma sala. */
    public static String normalizarSala(String sala) {
        return sala == null ? null : sala.trim().toUpperCase(java.util.Locale.ROOT);
    }

    /** Registros gravados antes de existir o intervalo usam a duração padrão. */
    @Override
    public int getDuracaoMinutos() {
        return horarioFim == null ? super.getDuracaoMinutos() : (int) Duration.between(horario, horarioFim).toMinutes();
    }

    // Só na criação, para não travar procedimentos antigos que não têm sala.
    private void validarReserva() {
        if (estaVazio(sala)) throw new RegraNegocioException("Sala é obrigatória");
        if (horarioFim == null || !horarioFim.isAfter(horario)) {
            throw new RegraNegocioException("Horário final deve ser posterior ao inicial, no mesmo dia");
        }
    }

    // ---------- transições ----------

    public void iniciar() {
        validarTransicao(StatusProcedimento.EM_ANDAMENTO);
        validarCondicoes();
        if (cirurgiao.possuiAtendimentoEmAndamento(id)) {
            throw new RegraNegocioException("Cirurgião já está em outro atendimento");
        }
        if (tipoCirurgia.exigePreOperatorio() && estaVazio(observacoesPreOperatorias)) {
            throw new RegraNegocioException(
                    "Cirurgia " + tipoCirurgia + " exige observações pré-operatórias para iniciar");
        }
        this.status = StatusProcedimento.EM_ANDAMENTO;
        this.dataEfetiva = LocalDate.now();
        this.horarioEfetivo = LocalTime.now();
    }

    /** Só conclui se o procedimento foi iniciado (EM_ANDAMENTO); a transição é validada primeiro. */
    public void concluir() {
        validarTransicao(StatusProcedimento.CONCLUIDO);
        if (estaVazio(observacoesPosOperatorias)) {
            throw new RegraNegocioException("Registre as observações pós-operatórias antes de concluir");
        }
        this.status = StatusProcedimento.CONCLUIDO;
    }

    public void cancelar() {
        validarTransicao(StatusProcedimento.CANCELADO);
        this.status = StatusProcedimento.CANCELADO;
    }

    // ---------- observações (só no momento certo) ----------

    public void registrarObservacoesPreOperatorias(String obs) {
        if (status != StatusProcedimento.AGENDADO) {
            throw new RegraNegocioException("Observações pré-operatórias só podem ser alteradas enquanto AGENDADO");
        }
        this.observacoesPreOperatorias = obs;
    }

    public void registrarObservacoesPosOperatorias(String obs) {
        if (status != StatusProcedimento.EM_ANDAMENTO) {
            throw new RegraNegocioException("Observações pós-operatórias só podem ser registradas EM_ANDAMENTO");
        }
        this.observacoesPosOperatorias = obs;
    }

    // ---------- validações ----------

    /**
     * Dados mínimos + agenda do cirurgião.
     * - Conflito de horário vale para TODOS os tipos (regra 3: nenhum profissional em dois atendimentos no mesmo horário).
     * - Disponibilidade de expediente é ignorada só na EMERGENCIAL (cirurgia imediata, fora da grade de horários).
     */
    @Override
    public void validarCondicoes() {
        validarDadosObrigatorios();
        if (tipoCirurgia != TipoCirurgia.EMERGENCIAL && !cirurgiao.estaDisponivel(data, horario, getDuracaoMinutos())) {
            throw new AtendimentoIndisponivelException("Cirurgião indisponível em " + data + " " + horario);
        }
        if (cirurgiao.possuiConflito(data, horario, getDuracaoMinutos(), id)) {
            throw new AtendimentoIndisponivelException("Cirurgião já possui compromisso em " + data + " " + horario);
        }
    }

    private void validarDadosObrigatorios() {
        if (pacienteId == null || pacienteId.isBlank()) throw new RegraNegocioException("Paciente é obrigatório");
        if (cirurgiao == null) throw new RegraNegocioException("Cirurgião é obrigatório");
        if (!cirurgiao.estaHabilitado()) {
            throw new ProfissionalIncompativelException("Cirurgião não habilitado: é preciso estar ativo e ter CIRURGIA_GERAL");
        }
        if (tipoCirurgia == null) throw new RegraNegocioException("Tipo de cirurgia é obrigatório");
        if (estaVazio(descricao)) throw new RegraNegocioException("Descrição é obrigatória");
        if (data == null || horario == null) throw new RegraNegocioException("Data/horário são obrigatórios");
        if (!tipoCirurgia.permiteAgendamentoFuturo() && LocalDateTime.of(data, horario).isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("Cirurgia " + tipoCirurgia + " não pode ser agendada para o futuro");
        }
    }

    private void validarTransicao(StatusProcedimento novo) {
        if (!status.podeTransicionarPara(novo)) {
            throw new TransicaoInvalidaException("Transição inválida de procedimento: " + status + " -> " + novo);
        }
    }

    private static boolean estaVazio(String s) {
        return s == null || s.isBlank();
    }

    @Override
    public ProfissionalSaude getResponsavel() {
        return cirurgiao;
    }

    @Override
    public String getResponsavelId() { return cirurgiaoId; }
    public void carregarCirurgiao(Cirurgiao cirurgiao) {
        if (!java.util.Objects.equals(cirurgiaoId, cirurgiao.getId())) throw new IllegalArgumentException("Cirurgião incorreto");
        this.cirurgiao = cirurgiao;
    }

    public Cirurgiao getCirurgiao() { return cirurgiao; }
    public String getDescricao() { return descricao; }
    public String getSala() { return sala; }
    public LocalTime getHorarioFim() { return horarioFim; }
    public TipoCirurgia getTipoCirurgia() { return tipoCirurgia; }
    public StatusProcedimento getStatus() { return status; }
    public String getObservacoesPreOperatorias() { return observacoesPreOperatorias; }
    public String getObservacoesPosOperatorias() { return observacoesPosOperatorias; }
    public LocalDate getDataEfetiva() { return dataEfetiva; }
    public LocalTime getHorarioEfetivo() { return horarioEfetivo; }
}
