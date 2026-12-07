package com.praticamodular.HospManager.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.praticamodular.HospManager.model.AtendimentoEmergencia;
import com.praticamodular.HospManager.model.Paciente;
import com.praticamodular.HospManager.model.enums.PrioridadeEmergencia;

class FilaEmergenciaTest {
    private Paciente paciente(String id) {
        Paciente paciente = new Paciente();
        paciente.setId(id);
        return paciente;
    }

    @Test
    void ordenaPorPrioridadeEUsaChegadaComoDesempate() {
        FilaEmergencia fila = new FilaEmergencia();
        LocalDateTime chegada = LocalDateTime.of(2026, 12, 7, 10, 0);
        AtendimentoEmergencia baixa = new AtendimentoEmergencia("3", paciente("p3"), PrioridadeEmergencia.BAIXA, chegada, "");
        AtendimentoEmergencia altaMaisTarde = new AtendimentoEmergencia("2", paciente("p2"), PrioridadeEmergencia.ALTA, chegada.plusMinutes(5), "");
        AtendimentoEmergencia altaPrimeiro = new AtendimentoEmergencia("1", paciente("p1"), PrioridadeEmergencia.ALTA, chegada, "");
        fila.registrar(baixa);
        fila.registrar(altaMaisTarde);
        fila.registrar(altaPrimeiro);
        assertEquals(List.of(altaPrimeiro, altaMaisTarde, baixa), fila.aguardando());
        assertEquals(altaPrimeiro, fila.proximo().orElseThrow());
    }

    @Test
    void filaVaziaNaoPossuiProximoAtendimento() {
        FilaEmergencia fila = new FilaEmergencia();
        assertTrue(fila.aguardando().isEmpty());
        assertTrue(fila.proximo().isEmpty());
        assertEquals(-1, fila.posicao("inexistente"));
    }
}
