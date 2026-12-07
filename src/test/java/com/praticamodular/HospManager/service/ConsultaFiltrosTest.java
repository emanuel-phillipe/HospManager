package com.praticamodular.HospManager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.praticamodular.HospManager.model.Consulta;
import com.praticamodular.HospManager.model.enums.StatusConsulta;
import com.praticamodular.HospManager.util.ConsultaFiltros;

class ConsultaFiltrosTest {
    private Consulta consulta(String paciente, String profissional, StatusConsulta status,
            LocalDate data, LocalTime horario) {
        Consulta consulta = mock(Consulta.class);
        when(consulta.getPacienteId()).thenReturn(paciente);
        when(consulta.getResponsavelId()).thenReturn(profissional);
        when(consulta.getStatus()).thenReturn(status);
        when(consulta.getData()).thenReturn(data);
        when(consulta.getHorario()).thenReturn(horario);
        return consulta;
    }

    @Test
    void filtraPorPaciente() {
        Consulta c1 = consulta("p1", "m1", StatusConsulta.AGENDADA, LocalDate.now(), LocalTime.NOON);
        Consulta c2 = consulta("p2", "m1", StatusConsulta.AGENDADA, LocalDate.now(), LocalTime.NOON);
        assertEquals(List.of(c1), ConsultaFiltros.aplicar(List.of(c1, c2), "p1", null, null, null));
    }

    @Test
    void filtraPorProfissional() {
        Consulta c1 = consulta("p1", "m1", StatusConsulta.AGENDADA, LocalDate.now(), LocalTime.NOON);
        Consulta c2 = consulta("p1", "m2", StatusConsulta.AGENDADA, LocalDate.now(), LocalTime.NOON);
        assertEquals(List.of(c2), ConsultaFiltros.aplicar(List.of(c1, c2), null, "m2", null, null));
    }

    @Test
    void filtraPorStatus() {
        Consulta agendada = consulta("p1", "m1", StatusConsulta.AGENDADA, LocalDate.now(), LocalTime.NOON);
        Consulta concluida = consulta("p1", "m1", StatusConsulta.CONCLUIDA, LocalDate.now(), LocalTime.NOON);
        assertEquals(List.of(concluida), ConsultaFiltros.aplicar(List.of(agendada, concluida), null, null, StatusConsulta.CONCLUIDA, null));
    }

    @Test
    void filtraPorData() {
        LocalDate hoje = LocalDate.now();
        Consulta hojeConsulta = consulta("p1", "m1", StatusConsulta.AGENDADA, hoje, LocalTime.NOON);
        Consulta outraData = consulta("p1", "m1", StatusConsulta.AGENDADA, hoje.minusDays(1), LocalTime.NOON);
        assertEquals(List.of(hojeConsulta), ConsultaFiltros.aplicar(
                List.of(hojeConsulta, outraData), null, null, null, hoje));
    }

    @Test
    void combinaFiltrosEOrdenaMaisRecentesPrimeiro() {
        LocalDate hoje = LocalDate.now();
        Consulta antiga = consulta("p1", "m1", StatusConsulta.AGENDADA, hoje.minusDays(1), LocalTime.NOON);
        Consulta recente = consulta("p1", "m1", StatusConsulta.AGENDADA, hoje, LocalTime.of(9, 0));
        Consulta outroProfissional = consulta("p1", "m2", StatusConsulta.AGENDADA, hoje, LocalTime.NOON);
        assertEquals(List.of(recente, antiga), ConsultaFiltros.aplicar(
                List.of(antiga, outroProfissional, recente), "p1", "m1", StatusConsulta.AGENDADA, null));
    }

    @Test
    void retornaListaVaziaQuandoNenhumRegistroAtendeAoFiltro() {
        Consulta c = consulta("p1", "m1", StatusConsulta.AGENDADA, LocalDate.now(), LocalTime.NOON);
        assertTrue(ConsultaFiltros.aplicar(List.of(c), "p2", null, null, null).isEmpty());
        assertTrue(ConsultaFiltros.aplicar(List.of(), null, null, null, null).isEmpty());
    }
}
