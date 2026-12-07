package com.praticamodular.HospManager;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.praticamodular.HospManager.exception.AtendimentoIndisponivelException;
import com.praticamodular.HospManager.exception.ProfissionalIncompativelException;
import com.praticamodular.HospManager.model.*;
import com.praticamodular.HospManager.model.enums.Especialidade;
import com.praticamodular.HospManager.repository.*;
import com.praticamodular.HospManager.service.AgendaService;

class AgendaCompatibilidadeTest {

    private static final LocalDate SEGUNDA = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    private static final LocalTime DEZ_HORAS = LocalTime.of(10, 0);

    @Test
    void agendamentoValido() {
        Consulta consulta = rotina("c1", DEZ_HORAS);
        consulta.definirMedico(disponivelNaSegunda(new MedicoClinicoGeral()));

        assertDoesNotThrow(consulta::validarCondicoes);
    }

    @Test
    void recusaHorarioForaDaDisponibilidade() {
        Consulta consulta = rotina("c1", LocalTime.of(20, 0));
        consulta.definirMedico(disponivelNaSegunda(new MedicoClinicoGeral()));

        assertThrows(AtendimentoIndisponivelException.class, consulta::validarCondicoes);
    }

    @Test
    void recusaConflitoDoProfissional() {
        ProfissionalSaude medico = disponivelNaSegunda(new MedicoClinicoGeral());
        medico.registrarAtendimento(rotina("ocupado", DEZ_HORAS));
        Consulta consulta = rotina("c1", DEZ_HORAS);
        consulta.definirMedico(medico);

        assertThrows(AtendimentoIndisponivelException.class, consulta::validarCondicoes);
    }

    @Test
    void recusaConflitoDoPaciente() {
        ConsultaRepository consultas = mock(ConsultaRepository.class);
        when(consultas.findByPacienteIdOrderByDataDescHorarioDesc("p1"))
                .thenReturn(List.of(rotina("ocupado", DEZ_HORAS)));
        AgendaService agenda = new AgendaService(consultas, mock(ProcedimentoRepository.class),
                mock(EmergenciaRepository.class));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarPaciente("p1", SEGUNDA, DEZ_HORAS, null));
    }

    @Test
    void recusaEspecialidadeDiferenteDaSolicitada() {
        ConsultaEspecializada consulta = new ConsultaEspecializada();
        consulta.setPacienteId("p1");
        consulta.setData(SEGUNDA);
        consulta.setHorario(DEZ_HORAS);
        consulta.setMotivo("Dor no peito");
        consulta.setEspecialidade(Especialidade.CARDIOLOGIA);
        consulta.definirMedico(disponivelNaSegunda(new MedicoEspecialista(Especialidade.ORTOPEDIA)));

        assertThrows(ProfissionalIncompativelException.class, consulta::validarCondicoes);
    }

    @Test
    void recusaProfissionalDeOutraCategoria() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ConsultaRotina().definirMedico(new Cirurgiao()));
    }

    private static ConsultaRotina rotina(String id, LocalTime horario) {
        ConsultaRotina consulta = new ConsultaRotina();
        consulta.setId(id);
        consulta.setPacienteId("p1");
        consulta.setData(SEGUNDA);
        consulta.setHorario(horario);
        consulta.setMotivo("Check-up");
        return consulta;
    }

    private static <T extends ProfissionalSaude> T disponivelNaSegunda(T profissional) {
        Disponibilidade expediente = new Disponibilidade();
        expediente.setDiaSemana(DayOfWeek.MONDAY);
        expediente.setHoraInicio(LocalTime.of(8, 0));
        expediente.setHoraFim(LocalTime.of(18, 0));
        profissional.setId("m1");
        profissional.setDisponibilidades(List.of(expediente));
        return profissional;
    }
}
