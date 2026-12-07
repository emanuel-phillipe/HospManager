package com.praticamodular.HospManager.mapper;
import org.springframework.stereotype.Component;
import com.praticamodular.HospManager.dto.ConsultaRequest;
import com.praticamodular.HospManager.dto.ConsultaResponse;
import com.praticamodular.HospManager.exception.ProfissionalIncompativelException;
import com.praticamodular.HospManager.model.enums.Especialidade;
import com.praticamodular.HospManager.model.*;

@Component
public class ConsultaMapper {
    public Consulta nova(ConsultaRequest dados) {
        Consulta consulta;
        switch (dados.tipo()) {
            case ROTINA -> {
                // Rotina não grava especialidade: recusa em vez de descartar o que foi pedido.
                if (dados.especialidade() != null && dados.especialidade() != Especialidade.CLINICA_GERAL) {
                    throw new ProfissionalIncompativelException(
                            "Consulta de rotina é de clínica geral; para " + dados.especialidade() + " use ESPECIALIZADA");
                }
                consulta = new ConsultaRotina();
            }
            case ESPECIALIZADA -> {
                ConsultaEspecializada especializada = new ConsultaEspecializada();
                especializada.setEspecialidade(dados.especialidade());
                consulta = especializada;
            }
            default -> throw new IllegalArgumentException("Tipo de consulta desconhecido");
        }
        consulta.setPacienteId(dados.pacienteId());
        consulta.setData(dados.data());
        consulta.setHorario(dados.horario());
        consulta.setMotivo(dados.motivo().trim());
        return consulta;
    }

    public ConsultaResponse resposta(Consulta c) {
        return new ConsultaResponse(c.getId(), c.getTipo(), c.getPacienteId(), c.getResponsavelId(),
                c.getData(), c.getHorario(), c.getMotivo(),
                c instanceof ConsultaEspecializada e ? e.getEspecialidade() : null,
                c.getStatus(), c.getObservacoes());
    }
}
