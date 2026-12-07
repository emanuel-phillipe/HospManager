package com.praticamodular.HospManager;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.praticamodular.HospManager.dto.ConsultaRequest;
import com.praticamodular.HospManager.exception.AtendimentoIndisponivelException;
import com.praticamodular.HospManager.exception.ProfissionalIncompativelException;
import com.praticamodular.HospManager.exception.RegraNegocioException;
import com.praticamodular.HospManager.mapper.ConsultaMapper;
import com.praticamodular.HospManager.model.*;
import com.praticamodular.HospManager.model.enums.Especialidade;
import com.praticamodular.HospManager.model.enums.TipoCirurgia;
import com.praticamodular.HospManager.model.enums.TipoConsulta;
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
    void recusaIntervaloSobrepostoEAceitaHorarioSeguinte() {
        ProfissionalSaude medico = disponivelNaSegunda(new MedicoClinicoGeral());
        medico.registrarAtendimento(rotina("ocupado", DEZ_HORAS));

        assertTrue(medico.possuiConflito(SEGUNDA, LocalTime.of(10, 15)));
        assertTrue(medico.possuiConflito(SEGUNDA, LocalTime.of(9, 45)));
        assertFalse(medico.possuiConflito(SEGUNDA, LocalTime.of(10, 30)));
        assertFalse(medico.possuiConflito(SEGUNDA, LocalTime.of(9, 30)));
    }

    @Test
    void atendimentoCanceladoLiberaHorario() {
        ProfissionalSaude medico = disponivelNaSegunda(new MedicoClinicoGeral());
        Consulta cancelada = rotina("cancelada", DEZ_HORAS);
        cancelada.cancelar();
        medico.registrarAtendimento(cancelada);

        assertFalse(medico.possuiConflito(SEGUNDA, DEZ_HORAS));
    }

    @Test
    void recusaConsultaQueTerminaDepoisDoExpediente() {
        Consulta consulta = rotina("c1", LocalTime.of(17, 45));
        consulta.definirMedico(disponivelNaSegunda(new MedicoClinicoGeral()));

        assertThrows(AtendimentoIndisponivelException.class, consulta::validarCondicoes);
    }

    @Test
    void recusaSalaComReservaSobreposta() {
        ProcedimentoRepository procedimentos = mock(ProcedimentoRepository.class);
        when(procedimentos.findBySala("SALA 1")).thenReturn(List.of(cirurgia("cir1", "Sala 1", DEZ_HORAS)));
        AgendaService agenda = new AgendaService(mock(ConsultaRepository.class), procedimentos,
                mock(EmergenciaRepository.class));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarSala(cirurgia("cir2", " sala 1 ", LocalTime.of(11, 30))));
        assertDoesNotThrow(() -> agenda.validarSala(cirurgia("cir2", "Sala 1", LocalTime.of(12, 0))));
    }

    @Test
    void recusaCirurgiaSemSalaOuComIntervaloInvalido() {
        assertThrows(RegraNegocioException.class, () -> cirurgia("cir1", " ", DEZ_HORAS));
        assertThrows(RegraNegocioException.class, () -> cirurgia("cir1", "Sala 1", LocalTime.of(23, 0)));
    }

    @Test
    void recusaConflitoDoPacienteComCirurgia() {
        ProcedimentoRepository procedimentos = mock(ProcedimentoRepository.class);
        when(procedimentos.findByPacienteId("p1")).thenReturn(List.of(cirurgia("cir1", "Sala 1", DEZ_HORAS)));
        AgendaService agenda = new AgendaService(mock(ConsultaRepository.class), procedimentos,
                mock(EmergenciaRepository.class));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarPaciente("p1", SEGUNDA, LocalTime.of(11, 30), null));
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
    void recusaEspecialidadePedidaEmConsultaDeRotina() {
        ConsultaRequest pedido = new ConsultaRequest(TipoConsulta.ROTINA, "p1", "m1", SEGUNDA, DEZ_HORAS,
                "Dor no peito", Especialidade.CARDIOLOGIA);

        assertThrows(ProfissionalIncompativelException.class, () -> new ConsultaMapper().nova(pedido));
    }

    @Test
    void recusaCirurgiaoNaoHabilitado() {
        Paciente paciente = new Paciente();
        paciente.setId("p1");
        Cirurgiao inativo = disponivelNaSegunda(new Cirurgiao());
        inativo.setAtivo(false);

        assertThrows(ProfissionalIncompativelException.class, () -> new ProcedimentoCirurgico("cir1", paciente,
                SEGUNDA, DEZ_HORAS, null, inativo, "Apendicectomia", TipoCirurgia.ELETIVA, null,
                "Sala 1", LocalTime.of(12, 0)));
    }

    @Test
    void recusaProfissionalDeOutraCategoria() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ConsultaRotina().definirMedico(new Cirurgiao()));
    }

    /** Cirurgia de duas horas a partir do horário informado. */
    private static ProcedimentoCirurgico cirurgia(String id, String sala, LocalTime inicio) {
        Paciente paciente = new Paciente();
        paciente.setId("p1");
        return new ProcedimentoCirurgico(id, paciente, SEGUNDA, inicio, null, disponivelNaSegunda(new Cirurgiao()),
                "Apendicectomia", TipoCirurgia.ELETIVA, null, sala, inicio.plusHours(2));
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
