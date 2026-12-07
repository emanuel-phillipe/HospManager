package com.praticamodular.HospManager.service;
import java.util.List;
import java.util.Comparator;
import org.springframework.stereotype.Service;
import com.praticamodular.HospManager.dto.AtendimentoResumoResponse;
import com.praticamodular.HospManager.model.Atendimento;
@Service
public class HistoricoAtendimentosService implements AtendimentoHistoricoProvider {
    private final AgendaService agenda;
    private final com.praticamodular.HospManager.mapper.ConsultaMapper mapper;
    public HistoricoAtendimentosService(AgendaService agenda, com.praticamodular.HospManager.mapper.ConsultaMapper mapper) { this.agenda = agenda; this.mapper = mapper; }
    @Override
    public List<?> listarPorPaciente(String id) {
        return agenda.porPaciente(id).stream().sorted(Comparator.comparing(Atendimento::getData)
                .thenComparing(Atendimento::getHorario).reversed()).map(a -> a instanceof com.praticamodular.HospManager.model.Consulta c ? mapper.resposta(c) : AtendimentoResumoResponse.de(a)).toList();
    }
}
