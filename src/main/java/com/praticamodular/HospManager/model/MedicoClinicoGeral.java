
package com.praticamodular.HospManager.model;

import com.praticamodular.HospManager.model.enums.Especialidade;

public class MedicoClinicoGeral extends ProfissionalSaude {
    @Override
    public void setEspecialidade(Especialidade especialidade) {
        if (especialidade != Especialidade.CLINICA_GERAL) throw new com.praticamodular.HospManager.exception.RegraNegocioException("Clínico geral exige CLINICA_GERAL");
        super.setEspecialidade(especialidade);
    }

    @Override
    public String getAtuacao() { return "Clínica geral"; }


    public void encaminhar(Paciente paciente, Especialidade especialidade) {
        if (!isAtivo() || paciente == null || !paciente.isAtivo()
                || especialidade == null || especialidade == Especialidade.CLINICA_GERAL) {
            throw new com.praticamodular.HospManager.exception.RegraNegocioException("Encaminhamento exige médico e paciente ativos e especialidade de destino");
        }
        RegistroAtendimento registro = new RegistroAtendimento();
        registro.setId(java.util.UUID.randomUUID().toString());
        registro.setDataHora(java.time.LocalDateTime.now());
        registro.setTipo(com.praticamodular.HospManager.model.enums.TipoRegistro.OUTRO);
        registro.setDescricao("Encaminhamento para " + especialidade + " por " + getId());
        paciente.obterHistorico().getRegistros().add(registro);
    }

    public void registrarConsulta(Consulta consulta, String observacoes) {
        if (!isAtivo() || !(consulta instanceof ConsultaRotina) || getId() == null
                || !getId().equals(consulta.getResponsavelId())) {
            throw new com.praticamodular.HospManager.exception.RegraNegocioException("Consulta não pertence a este clínico geral ativo");
        }
        consulta.concluir(observacoes);
    }

    public MedicoClinicoGeral() {
        setEspecialidade(Especialidade.CLINICA_GERAL);
    }
}
