package com.praticamodular.HospManager.dto;
import java.time.LocalDate;
import java.time.LocalTime;
import com.praticamodular.HospManager.model.*;
public record AtendimentoResumoResponse(String id, String modalidade, String pacienteId, String profissionalId,
        LocalDate data, LocalTime horario, String status, String observacoes,
        com.praticamodular.HospManager.model.enums.TipoCirurgia tipoCirurgia,
        String descricao, String observacoesPreOperatorias, String observacoesPosOperatorias,
        LocalDate dataEfetiva, LocalTime horarioEfetivo,
        com.praticamodular.HospManager.model.enums.PrioridadeEmergencia prioridade,
        String sala, LocalTime horarioFim) {
    public static AtendimentoResumoResponse de(Atendimento a) {
        String status = switch (a) {
            case Consulta c -> c.getStatus().name();
            case ProcedimentoCirurgico p -> p.getStatus().name();
            case AtendimentoEmergencia e -> e.getStatus().name();
            default -> "";
        };
        return new AtendimentoResumoResponse(a.getId(), a.getClass().getSimpleName(), a.getPacienteId(),
                a.getResponsavelId(), a.getData(), a.getHorario(), status, a.getObservacoes(),
                a instanceof ProcedimentoCirurgico p ? p.getTipoCirurgia() : null,
                a instanceof ProcedimentoCirurgico p ? p.getDescricao() : null,
                a instanceof ProcedimentoCirurgico p ? p.getObservacoesPreOperatorias() : null,
                a instanceof ProcedimentoCirurgico p ? p.getObservacoesPosOperatorias() : null,
                a instanceof ProcedimentoCirurgico p ? p.getDataEfetiva() : null,
                a instanceof ProcedimentoCirurgico p ? p.getHorarioEfetivo() : null,
                a instanceof AtendimentoEmergencia e ? e.getPrioridade() : null,
                a instanceof ProcedimentoCirurgico p ? p.getSala() : null,
                a instanceof ProcedimentoCirurgico p ? p.getHorarioFim() : null);
    }
}
