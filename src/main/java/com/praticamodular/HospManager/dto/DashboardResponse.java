package com.praticamodular.HospManager.dto;

import java.util.List;
import java.util.Map;

public record DashboardResponse(long pacientesAtivos, long profissionaisAtivos, long internacoesAtivas,
        long consultasRealizadas, Map<Modalidade, Long> atendimentosPorModalidade,
        List<AtendimentosProfissional> atendimentosPorProfissional, Ocupacao quartos) {

    public enum Modalidade {
        CONSULTA, EMERGENCIA, PROCEDIMENTO_CIRURGICO
    }

    public record AtendimentosProfissional(String profissionalId, String nome, long total) {}

    public record Ocupacao(long disponiveis, long ocupados, long leitosDisponiveis, long leitosOcupados) {}
}
