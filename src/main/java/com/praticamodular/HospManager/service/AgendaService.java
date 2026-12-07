package com.praticamodular.HospManager.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import com.praticamodular.HospManager.exception.AtendimentoIndisponivelException;
import com.praticamodular.HospManager.model.*;
import com.praticamodular.HospManager.repository.*;

/** Coordena as alterações de agenda nesta instância e consulta todas as modalidades persistidas. */
@Service
public class AgendaService {
    private final ConsultaRepository consultas;
    private final ProcedimentoRepository procedimentos;
    private final EmergenciaRepository emergencias;

    public AgendaService(ConsultaRepository consultas, ProcedimentoRepository procedimentos, EmergenciaRepository emergencias) {
        this.consultas = consultas;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
    }

    public synchronized <T> T executar(Supplier<T> operacao) { return operacao.get(); }

    public void carregar(ProfissionalSaude profissional) {
        List<Atendimento> agenda = new ArrayList<>(consultas.findByMedicoId(profissional.getId()));
        agenda.addAll(procedimentos.findByCirurgiaoId(profissional.getId()));
        agenda.addAll(emergencias.findByMedicoId(profissional.getId()));
        profissional.carregarAgenda(agenda);
    }

    public List<Atendimento> porPaciente(String pacienteId) {
        List<Atendimento> atendimentos = new ArrayList<>(consultas.findByPacienteIdOrderByDataDescHorarioDesc(pacienteId));
        atendimentos.addAll(procedimentos.findByPacienteId(pacienteId));
        atendimentos.addAll(emergencias.findByPacienteId(pacienteId));
        return atendimentos;
    }

    public void validarPacienteEmAtendimento(String pacienteId, String ignorarId) {
        if (porPaciente(pacienteId).stream().filter(a -> !Objects.equals(a.getId(), ignorarId))
                .anyMatch(Atendimento::estaEmAndamento)) {
            throw new AtendimentoIndisponivelException("Paciente já está em outro atendimento");
        }
    }

    public void validarPaciente(String pacienteId, LocalDate data, LocalTime horario, String ignorarId) {
        validarPaciente(pacienteId, data, horario, Atendimento.DURACAO_PADRAO_MINUTOS, ignorarId);
    }

    public void validarPaciente(String pacienteId, LocalDate data, LocalTime horario, int duracaoMinutos,
            String ignorarId) {
        boolean conflito = porPaciente(pacienteId).stream().filter(a -> !Objects.equals(a.getId(), ignorarId))
                .anyMatch(a -> a.ocupa(data, horario, duracaoMinutos));
        if (conflito) throw new AtendimentoIndisponivelException("Paciente já possui atendimento neste horário");
    }

    public void validarSala(ProcedimentoCirurgico novo) {
        boolean ocupada = procedimentos.findBySala(novo.getSala()).stream()
                .filter(p -> !Objects.equals(p.getId(), novo.getId()))
                .anyMatch(p -> p.ocupa(novo.getData(), novo.getHorario(), novo.getDuracaoMinutos()));
        if (ocupada) throw new AtendimentoIndisponivelException("Sala " + novo.getSala() + " já reservada neste intervalo");
    }
}
