package com.praticamodular.HospManager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.praticamodular.HospManager.dto.DashboardResponse.AtendimentosProfissional;
import com.praticamodular.HospManager.dto.DashboardResponse.Modalidade;
import com.praticamodular.HospManager.dto.DashboardResponse.Ocupacao;
import com.praticamodular.HospManager.dto.QuartoResponse;
import com.praticamodular.HospManager.exception.RegraNegocioException;
import com.praticamodular.HospManager.model.Atendimento;
import com.praticamodular.HospManager.model.AtendimentoEmergencia;
import com.praticamodular.HospManager.model.ConsultaRotina;
import com.praticamodular.HospManager.model.MedicoClinicoGeral;
import com.praticamodular.HospManager.model.ProcedimentoCirurgico;
import com.praticamodular.HospManager.model.enums.SituacaoQuarto;
import com.praticamodular.HospManager.model.enums.StatusConsulta;
import com.praticamodular.HospManager.model.enums.StatusEmergencia;
import com.praticamodular.HospManager.model.enums.StatusInternacao;
import com.praticamodular.HospManager.model.enums.StatusProcedimento;
import com.praticamodular.HospManager.model.enums.TipoQuarto;
import com.praticamodular.HospManager.repository.ConsultaRepository;
import com.praticamodular.HospManager.repository.EmergenciaRepository;
import com.praticamodular.HospManager.repository.InternacaoRepository;
import com.praticamodular.HospManager.repository.PacienteRepository;
import com.praticamodular.HospManager.repository.ProcedimentoRepository;
import com.praticamodular.HospManager.repository.ProfissionalRepository;

class DashboardServiceTest {
    private static final LocalDate INICIO = LocalDate.of(2026, 10, 1);
    private static final LocalDate FIM = LocalDate.of(2026, 10, 31);

    private final ConsultaRepository consultas = mock(ConsultaRepository.class);
    private final EmergenciaRepository emergencias = mock(EmergenciaRepository.class);
    private final ProcedimentoRepository procedimentos = mock(ProcedimentoRepository.class);
    private final ProfissionalRepository profissionais = mock(ProfissionalRepository.class);
    private final PacienteRepository pacientes = mock(PacienteRepository.class);
    private final InternacaoRepository internacoes = mock(InternacaoRepository.class);
    private final QuartoService quartos = mock(QuartoService.class);
    private final DashboardService dashboard =
            new DashboardService(consultas, emergencias, procedimentos, profissionais, pacientes, internacoes, quartos);

    @Test
    void agregaModalidadesProfissionaisEQuartosComDadosConhecidos() {
        doReturn(List.of(
                atendimento(ConsultaRotina.class, INICIO, "ana"),
                atendimento(ConsultaRotina.class, FIM, "ana"),
                atendimento(ConsultaRotina.class, INICIO.minusDays(1), "ana"),
                atendimento(ConsultaRotina.class, FIM.plusDays(1), "ana")))
                .when(consultas).findByStatus(StatusConsulta.CONCLUIDA);
        doReturn(List.of(
                atendimento(AtendimentoEmergencia.class, INICIO, "ana"),
                atendimento(AtendimentoEmergencia.class, FIM, null)))
                .when(emergencias).findByStatus(StatusEmergencia.CONCLUIDO);
        doReturn(List.of(atendimento(ProcedimentoCirurgico.class, FIM, "bia")))
                .when(procedimentos).findByStatus(StatusProcedimento.CONCLUIDO);
        MedicoClinicoGeral ana = new MedicoClinicoGeral();
        ana.setId("ana");
        ana.setNome("Ana");
        when(profissionais.findAllById(Set.of("ana", "bia"))).thenReturn(List.of(ana));
        when(profissionais.countByAtivoTrue()).thenReturn(1L);
        when(pacientes.countByAtivoTrue()).thenReturn(8L);
        when(internacoes.countByStatus(StatusInternacao.ATIVA)).thenReturn(2L);
        when(quartos.listar()).thenReturn(List.of(
                new QuartoResponse("q1", 10, 1, 2, 1, 1, TipoQuarto.ENFERMARIA, SituacaoQuarto.DISPONIVEL),
                new QuartoResponse("q2", 11, 1, 1, 1, 0, TipoQuarto.APARTAMENTO, SituacaoQuarto.OCUPADO)));

        var resumo = dashboard.resumir(INICIO, FIM);

        assertThat(resumo.consultasRealizadas()).isEqualTo(2);
        assertThat(resumo.pacientesAtivos()).isEqualTo(8);
        assertThat(resumo.profissionaisAtivos()).isEqualTo(1);
        assertThat(resumo.internacoesAtivas()).isEqualTo(2);
        assertThat(resumo.atendimentosPorModalidade()).containsEntry(Modalidade.CONSULTA, 2L)
                .containsEntry(Modalidade.EMERGENCIA, 2L)
                .containsEntry(Modalidade.PROCEDIMENTO_CIRURGICO, 1L);
        assertThat(resumo.atendimentosPorProfissional()).containsExactly(
                new AtendimentosProfissional("ana", "Ana", 3),
                new AtendimentosProfissional("bia", "Profissional não localizado", 1));
        assertThat(resumo.quartos()).isEqualTo(new Ocupacao(1, 1, 1, 2));
    }

    @Test
    void aceitaUmDiaLimitesOpcionaisEIgnoraRegistrosSemData() {
        doReturn(List.of(
                atendimento(ConsultaRotina.class, INICIO.minusDays(1), null),
                atendimento(ConsultaRotina.class, INICIO, null),
                atendimento(ConsultaRotina.class, INICIO.plusDays(1), null),
                atendimento(ConsultaRotina.class, null, null)))
                .when(consultas).findByStatus(StatusConsulta.CONCLUIDA);

        assertThat(dashboard.resumir(INICIO, INICIO).consultasRealizadas()).isEqualTo(1);
        assertThat(dashboard.resumir(null, INICIO).consultasRealizadas()).isEqualTo(2);
        assertThat(dashboard.resumir(INICIO, null).consultasRealizadas()).isEqualTo(2);
        assertThat(dashboard.resumir(null, null).consultasRealizadas()).isEqualTo(3);
    }

    @Test
    void retornaZerosEListaVazia() {
        var resumo = dashboard.resumir(INICIO, FIM);

        assertThat(resumo.consultasRealizadas()).isZero();
        assertThat(resumo.atendimentosPorModalidade()).hasSize(3).allSatisfy((chave, valor) -> assertThat(valor).isZero());
        assertThat(resumo.atendimentosPorProfissional()).isEmpty();
        assertThat(resumo.quartos()).isEqualTo(new Ocupacao(0, 0, 0, 0));
    }

    @Test
    void rejeitaPeriodoInvertidoAntesDeConsultarOsRepositorios() {
        assertThatThrownBy(() -> dashboard.resumir(FIM, INICIO)).isInstanceOf(RegraNegocioException.class)
                .hasMessage("A data inicial deve ser anterior ou igual à data final");
        verifyNoInteractions(consultas, emergencias, procedimentos, profissionais, pacientes, internacoes, quartos);
    }

    private <T extends Atendimento> T atendimento(Class<T> tipo, LocalDate data, String profissional) {
        T item = mock(tipo);
        when(item.getData()).thenReturn(data);
        when(item.getResponsavelId()).thenReturn(profissional);
        return item;
    }
}
