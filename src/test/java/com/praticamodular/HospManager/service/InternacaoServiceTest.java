
package com.praticamodular.HospManager.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.praticamodular.HospManager.dto.AltaRequest;
import com.praticamodular.HospManager.dto.InternacaoRequest;
import com.praticamodular.HospManager.dto.InternacaoResponse;
import com.praticamodular.HospManager.exception.ConflitoException;
import com.praticamodular.HospManager.exception.QuartoSemVagasException;
import com.praticamodular.HospManager.model.Internacao;
import com.praticamodular.HospManager.model.Paciente;
import com.praticamodular.HospManager.model.ProfissionalSaude;
import com.praticamodular.HospManager.model.Quarto;
import com.praticamodular.HospManager.model.enums.StatusInternacao;
import com.praticamodular.HospManager.repository.InternacaoRepository;
import com.praticamodular.HospManager.repository.PacienteRepository;
import com.praticamodular.HospManager.repository.ProfissionalRepository;
import com.praticamodular.HospManager.repository.QuartoRepository;

class InternacaoServiceTest {

    private InternacaoRepository internacoes;
    private PacienteRepository pacientes;
    private QuartoRepository quartos;
    private ProfissionalRepository profissionais;
    private QuartoService quartoService;
    private InternacaoService service;

    private Quarto quarto;
    private InternacaoRequest dados;

    @BeforeEach
    void configurar() {

        internacoes = mock(InternacaoRepository.class);
        pacientes = mock(PacienteRepository.class);
        quartos = mock(QuartoRepository.class);
        profissionais = mock(ProfissionalRepository.class);

        quartoService = new QuartoService(quartos, internacoes);

        service = new InternacaoService(
                internacoes, pacientes, quartos,
                quartoService, profissionais);

        Paciente paciente = mock(Paciente.class);
        when(paciente.isAtivo()).thenReturn(true);
        when(paciente.getNome()).thenReturn("Paciente Teste");

        ProfissionalSaude profissional = mock(ProfissionalSaude.class);
        when(profissional.isAtivo()).thenReturn(true);

        quarto = new Quarto();
        quarto.setId("quarto1");
        quarto.setNumero(101);
        quarto.setCapacidadeMaxima(2);

        when(pacientes.findById("paciente1"))
                .thenReturn(Optional.of(paciente));

        when(profissionais.findById("profissional1"))
                .thenReturn(Optional.of(profissional));

        when(quartos.findById("quarto1"))
                .thenReturn(Optional.of(quarto));

        when(quartos.findAll())
                .thenReturn(List.of(quarto));

        when(internacoes.insert(any(Internacao.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        when(internacoes.save(any(Internacao.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        dados = new InternacaoRequest(
                "paciente1",
                "profissional1",
                "quarto1",
                LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 10),
                "Internação de teste");
    }

    @Test
    void deveInternarPacienteNaUltimaVaga() {

        when(internacoes.countByQuartoIdAndStatus(
                "quarto1", StatusInternacao.ATIVA))
                .thenReturn(1L, 2L);

        InternacaoResponse resposta = service.criar(dados);

        assertNotNull(resposta.id());
        assertEquals(StatusInternacao.ATIVA, resposta.status());
        assertEquals(0, quarto.vagasDisponiveis());

        verify(internacoes).insert(any(Internacao.class));
    }

    @Test
    void deveRecusarInternacaoEmQuartoLotado() {

        when(internacoes.countByQuartoIdAndStatus(
                "quarto1", StatusInternacao.ATIVA))
                .thenReturn(2L);

        QuartoSemVagasException erro = assertThrows(
                QuartoSemVagasException.class,
                () -> service.criar(dados));

        assertEquals("Quarto 101 está lotado", erro.getMessage());

        verify(internacoes, never())
                .insert(any(Internacao.class));
    }

    @Test
    void deveImpedirDuasInternacoesAtivasDoMesmoPaciente() {

        when(internacoes.existsByPacienteIdAndStatus(
                "paciente1", StatusInternacao.ATIVA))
                .thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> service.criar(dados));

        verify(internacoes, never())
                .insert(any(Internacao.class));
    }

    @Test
    void deveImpedirInternacoesSimultaneasDoMesmoPaciente()
            throws Exception {

        AtomicReference<Internacao> registro =
                new AtomicReference<>();

        when(internacoes.existsByPacienteIdAndStatus(
                "paciente1", StatusInternacao.ATIVA))
                .thenAnswer(invocacao -> registro.get() != null);

        when(internacoes.countByQuartoIdAndStatus(
                "quarto1", StatusInternacao.ATIVA))
                .thenAnswer(invocacao ->
                        registro.get() == null ? 0L : 1L);

        when(internacoes.insert(any(Internacao.class)))
                .thenAnswer(invocacao -> {
                    Internacao internacao = invocacao.getArgument(0);
                    registro.set(internacao);
                    return internacao;
                });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch prontas = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);

        try {
            java.util.concurrent.Callable<Boolean> tentativa = () -> {
                prontas.countDown();
                inicio.await();

                try {
                    service.criar(dados);
                    return true;
                } catch (ConflitoException erro) {
                    return false;
                }
            };

            Future<Boolean> primeira = executor.submit(tentativa);
            Future<Boolean> segunda = executor.submit(tentativa);

            assertTrue(prontas.await(5, TimeUnit.SECONDS));
            inicio.countDown();

            boolean resultado1 = primeira.get(5, TimeUnit.SECONDS);
            boolean resultado2 = segunda.get(5, TimeUnit.SECONDS);

            assertNotEquals(resultado1, resultado2);

            verify(internacoes, times(1))
                    .insert(any(Internacao.class));

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void deveLiberarVagaAoRegistrarAlta() {

        Internacao internacao = criarInternacaoTeste();

        when(internacoes.findById("internacao1"))
                .thenReturn(Optional.of(internacao));

        when(internacoes.countByQuartoIdAndStatus(
                "quarto1", StatusInternacao.ATIVA))
                .thenAnswer(invocacao ->
                        internacao.estaAtiva() ? 2L : 1L);

        assertTrue(quartoService.listarDisponiveis().isEmpty());

        LocalDate dataAlta = LocalDate.of(2026, 12, 9);

        InternacaoResponse resposta = service.registrarAlta(
                "internacao1", new AltaRequest(dataAlta));

        assertEquals(StatusInternacao.ENCERRADA, resposta.status());
        assertEquals(dataAlta, resposta.dataEfetivaAlta());
        assertEquals(1, quarto.vagasDisponiveis());

        assertEquals(1, quartoService.listarDisponiveis().size());

        verify(internacoes).save(internacao);
    }

    @Test
    void devePreservarHistoricoDaInternacaoEncerrada() {

        Internacao internacao = criarInternacaoTeste();
        internacao.registrarAlta(LocalDate.of(2026, 12, 9));

        when(internacoes.findById("internacao1"))
                .thenReturn(Optional.of(internacao));

        when(internacoes.findByPacienteIdOrderByDataEntradaDesc(
                "paciente1"))
                .thenReturn(List.of(internacao));

        assertThrows(ConflitoException.class,
                () -> service.excluir("internacao1"));

        verify(internacoes, never())
                .delete(any(Internacao.class));

        InternacaoResponse resposta = service.buscar("internacao1");

        assertEquals(StatusInternacao.ENCERRADA, resposta.status());
        assertEquals("quarto1", resposta.quartoId());
        assertEquals(LocalDate.of(2026, 12, 7), resposta.dataEntrada());
        assertEquals(LocalDate.of(2026, 12, 9), resposta.dataEfetivaAlta());

        assertEquals(1, service.listarPorPaciente("paciente1").size());
    }

    @Test
    void deveImpedirExclusaoDeQuartoComHistorico() {

        when(internacoes.existsByQuartoId("quarto1"))
                .thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> quartoService.excluir("quarto1"));

        verify(quartos, never())
                .delete(any(Quarto.class));
    }

    private Internacao criarInternacaoTeste() {

        Internacao internacao = new Internacao();

        internacao.setId("internacao1");
        internacao.setPacienteId("paciente1");
        internacao.setProfissionalId("profissional1");
        internacao.setQuartoId("quarto1");
        internacao.setDataEntrada(LocalDate.of(2026, 12, 7));
        internacao.setDataPrevistaAlta(LocalDate.of(2026, 12, 10));
        internacao.setStatus(StatusInternacao.ATIVA);

        return internacao;
    }
}
