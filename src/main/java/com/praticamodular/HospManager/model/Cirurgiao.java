
package com.praticamodular.HospManager.model;

import java.util.ArrayList;
import java.util.List;

import com.praticamodular.HospManager.model.enums.Especialidade;

public class Cirurgiao extends ProfissionalSaude {
    @Override
    public void setEspecialidade(Especialidade especialidade) {
        if (especialidade != Especialidade.CIRURGIA_GERAL) throw new com.praticamodular.HospManager.exception.RegraNegocioException("Cirurgião exige CIRURGIA_GERAL");
        super.setEspecialidade(especialidade);
    }

    @Override
    public String getAtuacao() { return "Cirurgia"; }


    private List<String> procedimentosIds = new ArrayList<>();

    public Cirurgiao() {
        setEspecialidade(Especialidade.CIRURGIA_GERAL);
    }

    public Especialidade getEspecialidadeCirurgica() { return getEspecialidade(); }

    public boolean estaHabilitado() {
        return isAtivo() && getEspecialidadeCirurgica() == Especialidade.CIRURGIA_GERAL;
    }

    public List<ProcedimentoCirurgico> listarProcedimentos() {
        return getAtendimentos().stream().filter(ProcedimentoCirurgico.class::isInstance)
                .map(ProcedimentoCirurgico.class::cast).toList();
    }

    public List<String> getProcedimentosIds() {
        return procedimentosIds;
    }

    public void setProcedimentosIds(List<String> procedimentosIds) {
        this.procedimentosIds = procedimentosIds;
    }

    public void registrarProcedimento(ProcedimentoCirurgico procedimento) {
        if (procedimento == null) throw new IllegalArgumentException("Procedimento é obrigatório");
        registrarProcedimento(procedimento.getId());
        registrarAtendimento(procedimento);
    }

    public void registrarProcedimento(String procedimentoId) {
        if (procedimentoId == null || procedimentoId.isBlank()) {
            throw new IllegalArgumentException(
                "O ID do procedimento é obrigatório"
            );
        }

        if (procedimentosIds == null) {
            procedimentosIds = new ArrayList<>();
        }

        if (!procedimentosIds.contains(procedimentoId)) {
            procedimentosIds.add(procedimentoId);
        }
    }
}
