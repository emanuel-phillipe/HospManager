
package com.praticamodular.HospManager.model;

import com.praticamodular.HospManager.model.enums.Especialidade;

public class MedicoEspecialista extends ProfissionalSaude {
    @Override
    public void setEspecialidade(Especialidade especialidade) {
        if (especialidade == null || especialidade == Especialidade.CLINICA_GERAL) throw new com.praticamodular.HospManager.exception.RegraNegocioException("Especialista exige especialidade específica");
        super.setEspecialidade(especialidade);
    }

    @Override
    public String getAtuacao() { return "Especialista"; }


    public boolean atendeEspecialidade(Especialidade especialidade) {
        return especialidade != null && getEspecialidade() == especialidade;
    }

    public MedicoEspecialista() {
    }

    public MedicoEspecialista(Especialidade especialidade) {
        setEspecialidade(especialidade);
    }
}
