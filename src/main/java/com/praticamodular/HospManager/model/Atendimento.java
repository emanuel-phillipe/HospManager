package com.praticamodular.HospManager.model;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import org.springframework.data.annotation.Id;
import com.praticamodular.HospManager.exception.RegraNegocioException;

public abstract class Atendimento {
    @Id protected String id;
    protected String pacienteId;
    protected LocalDate data;
    protected LocalTime horario;
    protected String observacoes;

    public abstract ProfissionalSaude getResponsavel();

    public abstract void validarCondicoes();

    public String getResponsavelId() {
        ProfissionalSaude responsavel = getResponsavel();
        return responsavel == null ? null : responsavel.getId();
    }

    public boolean estaEmAndamento() {
        return switch (this) {
            case Consulta c -> c.getStatus() == com.praticamodular.HospManager.model.enums.StatusConsulta.EM_ATENDIMENTO;
            case ProcedimentoCirurgico p -> p.getStatus() == com.praticamodular.HospManager.model.enums.StatusProcedimento.EM_ANDAMENTO;
            case AtendimentoEmergencia e -> e.getStatus() == com.praticamodular.HospManager.model.enums.StatusEmergencia.EM_ATENDIMENTO;
            default -> false;
        };
    }

    public static final int DURACAO_PADRAO_MINUTOS = 30;

    public int getDuracaoMinutos() { return DURACAO_PADRAO_MINUTOS; }

    /**
     * Regra única de sobreposição de agenda, válida para todas as modalidades.
     * Atendimentos encerrados não ocupam agenda; emergência em curso não tem fim previsto e ocupa qualquer horário.
     * Intervalos que apenas se encostam (10:00-10:30 e 10:30-11:00) não conflitam.
     */
    public boolean ocupa(LocalDate outraData, LocalTime outroHorario, int duracaoMinutos) {
        boolean encerrado = switch (this) {
            case Consulta c -> c.getStatus().isFinal();
            case ProcedimentoCirurgico p -> p.getStatus().isFinal();
            case AtendimentoEmergencia e -> e.getStatus().isFinal();
            default -> false;
        };
        if (encerrado) return false;
        if (this instanceof AtendimentoEmergencia && estaEmAndamento()) return true;
        if (data == null || horario == null || outraData == null || outroHorario == null) return false;

        LocalDateTime inicio = LocalDateTime.of(data, horario).truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime outroInicio = LocalDateTime.of(outraData, outroHorario).truncatedTo(ChronoUnit.MINUTES);
        return inicio.isBefore(outroInicio.plusMinutes(duracaoMinutos))
                && outroInicio.isBefore(inicio.plusMinutes(getDuracaoMinutos()));
    }

    protected void exigirDataHoraFutura() {
        if (data == null || horario == null) {
            throw new RegraNegocioException("Data e horário são obrigatórios");
        }
        if (!LocalDateTime.of(data, horario).isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("Data e horário do atendimento devem estar no futuro");
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPacienteId() { return pacienteId; }
    public void setPacienteId(String pacienteId) { this.pacienteId = pacienteId; }
    public LocalDate getData() { return data; }
    public void setData(LocalDate data) { this.data = data; }
    public LocalTime getHorario() { return horario; }
    public void setHorario(LocalTime horario) { this.horario = horario; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
}
