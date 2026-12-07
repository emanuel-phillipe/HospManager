
package com.praticamodular.HospManager.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.praticamodular.HospManager.exception.ConflitoException;
import com.praticamodular.HospManager.mapper.PacienteMapper;
import com.praticamodular.HospManager.model.Paciente;
import com.praticamodular.HospManager.model.enums.StatusInternacao;
import com.praticamodular.HospManager.repository.HistoricoMedicoRepository;
import com.praticamodular.HospManager.repository.InternacaoRepository;
import com.praticamodular.HospManager.repository.PacienteRepository;

class PacienteServiceTest {

    private PacienteRepository pacientes;
    private HistoricoMedicoRepository historicos;
    private InternacaoRepository internacoes;
    private PacienteService service;
    private Paciente paciente;

    @BeforeEach
    void configurar() {

        pacientes = mock(PacienteRepository.class);
        historicos = mock(HistoricoMedicoRepository.class);
        internacoes = mock(InternacaoRepository.class);

        service = new PacienteService(
                pacientes,
                historicos,
                mock(PacienteMapper.class),
                mock(AtendimentoHistoricoProvider.class),
                mock(InternacaoHistoricoProvider.class),
                mock(AgendaService.class),
                internacoes
        );

        paciente = new Paciente();
        paciente.setId("paciente-1");
        paciente.setAtivo(true);

        when(pacientes.findById("paciente-1"))
                .thenReturn(Optional.of(paciente));
    }

    @Test
    void deveImpedirDesativacaoComInternacaoAtiva() {

        when(internacoes.existsByPacienteIdAndStatus(
                "paciente-1", StatusInternacao.ATIVA))
                .thenReturn(true);

        assertThrows(
                ConflitoException.class,
                () -> service.excluir("paciente-1")
        );

        assertTrue(paciente.isAtivo());

        verify(pacientes, never()).save(any(Paciente.class));
        verify(pacientes, never()).deleteById("paciente-1");
        verifyNoInteractions(historicos);
    }

    @Test
    void deveDesativarPacienteSemInternacaoAtiva() {

        when(internacoes.existsByPacienteIdAndStatus(
                "paciente-1", StatusInternacao.ATIVA))
                .thenReturn(false);

        service.excluir("paciente-1");

        assertFalse(paciente.isAtivo());

        verify(pacientes).save(paciente);
        verify(pacientes, never()).deleteById("paciente-1");
        verifyNoInteractions(historicos);
    }
}
