package com.praticamodular.HospManager.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import com.praticamodular.HospManager.dto.*;
import com.praticamodular.HospManager.exception.*;
import com.praticamodular.HospManager.model.*;
import com.praticamodular.HospManager.model.enums.*;
import com.praticamodular.HospManager.repository.*;

@Service
public class ModalidadeAtendimentoService {
    private final AgendaService agenda;
    private final ProcedimentoRepository procedimentos;
    private final EmergenciaRepository emergencias;
    private final ProfissionalRepository profissionais;
    private final PacienteRepository pacientes;
    private final HistoricoMedicoRepository historicos;

    public ModalidadeAtendimentoService(AgendaService agenda, ProcedimentoRepository procedimentos,
            EmergenciaRepository emergencias, ProfissionalRepository profissionais,
            PacienteRepository pacientes, HistoricoMedicoRepository historicos) {
        this.agenda = agenda;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
        this.profissionais = profissionais;
        this.pacientes = pacientes;
        this.historicos = historicos;
    }

    public AtendimentoResumoResponse agendar(ProcedimentoRequest dados) {
        return agenda.executar(() -> {
            Paciente paciente = paciente(dados.pacienteId());
            ProfissionalSaude profissional = profissional(dados.cirurgiaoId());
            if (!(profissional instanceof Cirurgiao cirurgiao)) throw new ProfissionalIncompativelException("Responsável deve ser cirurgião");
            agenda.carregar(cirurgiao);
            if (dados.tipoCirurgia() != TipoCirurgia.EMERGENCIAL
                    && !LocalDateTime.of(dados.data(), dados.horario()).isAfter(LocalDateTime.now())) {
                throw new RegraNegocioException("Cirurgia eletiva ou urgente deve ser agendada no futuro");
            }
            ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(UUID.randomUUID().toString(), paciente,
                    dados.data(), dados.horario(), dados.observacoes(), cirurgiao, dados.descricao(),
                    dados.tipoCirurgia(), dados.observacoesPreOperatorias(), dados.sala(), dados.horarioFim());
            procedimento.validarCondicoes();
            agenda.validarPaciente(paciente.getId(), procedimento.getData(), procedimento.getHorario(),
                    procedimento.getDuracaoMinutos(), null);
            agenda.validarSala(procedimento);
            // O relacionamento é consultado pelo cirurgiaoId, sem duas gravações dependentes.
            return AtendimentoResumoResponse.de(procedimentos.insert(procedimento));
        });
    }

    public List<AtendimentoResumoResponse> listarProcedimentos() {
        return procedimentos.findAll().stream().map(AtendimentoResumoResponse::de).toList();
    }

    public AtendimentoResumoResponse buscarProcedimento(String id) { return AtendimentoResumoResponse.de(procedimento(id)); }

    public AtendimentoResumoResponse iniciarProcedimento(String id) {
        return alterarProcedimento(id, p -> {
            ProfissionalSaude profissional = profissional(p.getResponsavelId());
            if (!(profissional instanceof Cirurgiao cirurgiao)) throw new ProfissionalIncompativelException("Responsável deve ser cirurgião");
            agenda.carregar(cirurgiao);
            p.carregarCirurgiao(cirurgiao);
            agenda.validarPaciente(p.getPacienteId(), p.getData(), p.getHorario(), p.getDuracaoMinutos(), p.getId());
            agenda.validarPacienteEmAtendimento(p.getPacienteId(), p.getId());
            p.iniciar();
        });
    }

    public AtendimentoResumoResponse cancelarProcedimento(String id) { return alterarProcedimento(id, ProcedimentoCirurgico::cancelar); }
    public AtendimentoResumoResponse preOperatorio(String id, String obs) {
        return alterarProcedimento(id, p -> p.registrarObservacoesPreOperatorias(obs));
    }
    public AtendimentoResumoResponse concluirProcedimento(String id, String obs) {
        return agenda.executar(() -> {
            ProcedimentoCirurgico p = procedimento(id);
            HistoricoMedico historico = historico(p.getPacienteId());
            p.registrarObservacoesPosOperatorias(obs);
            p.concluir();
            p.setObservacoes(obs);
            registrar(historico, p, obs);
            return AtendimentoResumoResponse.de(procedimentos.save(p));
        });
    }

    private AtendimentoResumoResponse alterarProcedimento(String id, Consumer<ProcedimentoCirurgico> acao) {
        return agenda.executar(() -> {
            ProcedimentoCirurgico p = procedimento(id);
            acao.accept(p);
            return AtendimentoResumoResponse.de(procedimentos.save(p));
        });
    }

    public AtendimentoResumoResponse receber(EmergenciaRequest dados) {
        return agenda.executar(() -> {
            Paciente paciente = paciente(dados.pacienteId());
            if (emergencias.findByPacienteId(paciente.getId()).stream().anyMatch(e -> !e.getStatus().isFinal())) {
                throw new ConflitoException("Paciente já está na fila de emergência");
            }
            AtendimentoEmergencia emergencia = new AtendimentoEmergencia(UUID.randomUUID().toString(), paciente,
                    dados.prioridade(), dados.observacoes());
            return AtendimentoResumoResponse.de(emergencias.insert(emergencia));
        });
    }

    public List<AtendimentoResumoResponse> listarEmergencias() {
        return emergencias.findAll().stream().sorted(FilaEmergencia.ORDEM_FILA)
                .map(AtendimentoResumoResponse::de).toList();
    }
    public AtendimentoResumoResponse buscarEmergencia(String id) { return AtendimentoResumoResponse.de(emergencia(id)); }

    public AtendimentoResumoResponse chamarProximo(String profissionalId) {
        return agenda.executar(() -> {
            AtendimentoEmergencia e = emergencias.findAll().stream().filter(AtendimentoEmergencia::estaAguardando)
                    .min(FilaEmergencia.ORDEM_FILA)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Fila de emergência vazia"));
            ProfissionalSaude profissional = profissional(profissionalId);
            agenda.carregar(profissional);
            // Na emergência só bloqueia atendimento em curso: horário marcado não impede socorrer o paciente.
            agenda.validarPacienteEmAtendimento(e.getPacienteId(), e.getId());
            e.iniciarAtendimento(profissional);
            return AtendimentoResumoResponse.de(emergencias.save(e));
        });
    }
    public AtendimentoResumoResponse concluirEmergencia(String id, String obs) {
        return agenda.executar(() -> {
            AtendimentoEmergencia e = emergencia(id);
            HistoricoMedico historico = historico(e.getPacienteId());
            e.concluir(obs);
            registrar(historico, e, obs);
            return AtendimentoResumoResponse.de(emergencias.save(e));
        });
    }

    private void registrar(HistoricoMedico historico, Atendimento a, String obs) {
        // ID determinístico permite repetir a gravação após falha sem duplicar o registro.
        String id = "atendimento-" + a.getId();
        historico.getRegistros().removeIf(r -> id.equals(r.getId()));
        RegistroAtendimento registro = new RegistroAtendimento();
        registro.setId(id);
        registro.setAtendimentoId(a.getId());
        registro.setDataHora(LocalDateTime.now());
        registro.setTipo(TipoRegistro.OUTRO);
        registro.setDescricao(obs);
        historico.getRegistros().add(registro);
        historicos.save(historico);
    }
    private HistoricoMedico historico(String pacienteId) {
        return historicos.findByPacienteId(pacienteId).orElseThrow(() -> new RecursoNaoEncontradoException("Histórico não encontrado"));
    }
    private Paciente paciente(String id) {
        return pacientes.findById(id).filter(Paciente::isAtivo).orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado ou inativo"));
    }
    private ProfissionalSaude profissional(String id) {
        return profissionais.findById(id).filter(ProfissionalSaude::isAtivo).orElseThrow(() -> new RecursoNaoEncontradoException("Profissional não encontrado ou inativo"));
    }
    private ProcedimentoCirurgico procedimento(String id) {
        return procedimentos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Procedimento não encontrado"));
    }
    private AtendimentoEmergencia emergencia(String id) {
        return emergencias.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Emergência não encontrada"));
    }
}
