package com.praticamodular.HospManager.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.praticamodular.HospManager.dto.DashboardResponse;
import com.praticamodular.HospManager.dto.DashboardResponse.AtendimentosProfissional;
import com.praticamodular.HospManager.dto.DashboardResponse.Modalidade;
import com.praticamodular.HospManager.dto.DashboardResponse.Ocupacao;
import com.praticamodular.HospManager.dto.QuartoResponse;
import com.praticamodular.HospManager.exception.RegraNegocioException;
import com.praticamodular.HospManager.model.Atendimento;
import com.praticamodular.HospManager.model.ProfissionalSaude;
import com.praticamodular.HospManager.model.enums.SituacaoQuarto;
import com.praticamodular.HospManager.model.enums.StatusConsulta;
import com.praticamodular.HospManager.model.enums.StatusEmergencia;
import com.praticamodular.HospManager.model.enums.StatusInternacao;
import com.praticamodular.HospManager.model.enums.StatusProcedimento;
import com.praticamodular.HospManager.repository.ConsultaRepository;
import com.praticamodular.HospManager.repository.EmergenciaRepository;
import com.praticamodular.HospManager.repository.InternacaoRepository;
import com.praticamodular.HospManager.repository.PacienteRepository;
import com.praticamodular.HospManager.repository.ProcedimentoRepository;
import com.praticamodular.HospManager.repository.ProfissionalRepository;
import com.praticamodular.HospManager.util.Selecoes;

@Service
public class DashboardService {
    private final ConsultaRepository consultas;
    private final EmergenciaRepository emergencias;
    private final ProcedimentoRepository procedimentos;
    private final ProfissionalRepository profissionais;
    private final PacienteRepository pacientes;
    private final InternacaoRepository internacoes;
    private final QuartoService quartos;

    public DashboardService(ConsultaRepository consultas, EmergenciaRepository emergencias,
            ProcedimentoRepository procedimentos, ProfissionalRepository profissionais,
            PacienteRepository pacientes, InternacaoRepository internacoes, QuartoService quartos) {
        this.consultas = consultas;
        this.emergencias = emergencias;
        this.procedimentos = procedimentos;
        this.profissionais = profissionais;
        this.pacientes = pacientes;
        this.internacoes = internacoes;
        this.quartos = quartos;
    }

    public DashboardResponse resumir(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à data final");
        }

        Predicate<Atendimento> noPeriodo = Selecoes.noPeriodo(Atendimento::getData, inicio, fim);
        var consultasRealizadas = consultas.findByStatus(StatusConsulta.CONCLUIDA).stream().filter(noPeriodo).toList();
        var emergenciasRealizadas = emergencias.findByStatus(StatusEmergencia.CONCLUIDO).stream().filter(noPeriodo).toList();
        var procedimentosRealizados = procedimentos.findByStatus(StatusProcedimento.CONCLUIDO).stream()
                .filter(noPeriodo).toList();

        var modalidades = new EnumMap<Modalidade, Long>(Modalidade.class);
        modalidades.put(Modalidade.CONSULTA, (long) consultasRealizadas.size());
        modalidades.put(Modalidade.EMERGENCIA, (long) emergenciasRealizadas.size());
        modalidades.put(Modalidade.PROCEDIMENTO_CIRURGICO, (long) procedimentosRealizados.size());

        Stream<Atendimento> realizados = Stream.of(consultasRealizadas, emergenciasRealizadas, procedimentosRealizados)
                .flatMap(List::stream);
        var porId = Selecoes.contarPor(realizados, Atendimento::getResponsavelId);
        var nomes = profissionais.findAllById(porId.keySet()).stream()
                .collect(Collectors.toMap(ProfissionalSaude::getId, ProfissionalSaude::getNome));
        var porProfissional = porId.entrySet().stream()
                .map(item -> new AtendimentosProfissional(item.getKey(),
                        nomes.getOrDefault(item.getKey(), "Profissional não localizado"), item.getValue()))
                .sorted(Comparator.comparingLong(AtendimentosProfissional::total).reversed()
                        .thenComparing(AtendimentosProfissional::nome)
                        .thenComparing(AtendimentosProfissional::profissionalId))
                .toList();

        List<QuartoResponse> quartosAtuais = quartos.listar();
        var porSituacao = Selecoes.contarPor(quartosAtuais.stream(), QuartoResponse::situacao);
        Ocupacao ocupacao = new Ocupacao(porSituacao.getOrDefault(SituacaoQuarto.DISPONIVEL, 0L),
                porSituacao.getOrDefault(SituacaoQuarto.OCUPADO, 0L),
                quartosAtuais.stream().mapToLong(QuartoResponse::vagasDisponiveis).sum(),
                quartosAtuais.stream().mapToLong(QuartoResponse::pacientesInternados).sum());

        return new DashboardResponse(pacientes.countByAtivoTrue(), profissionais.countByAtivoTrue(),
                internacoes.countByStatus(StatusInternacao.ATIVA), consultasRealizadas.size(),
                modalidades, porProfissional, ocupacao);
    }
}
