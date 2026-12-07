package com.praticamodular.HospManager.util;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.praticamodular.HospManager.model.Consulta;
import com.praticamodular.HospManager.model.enums.StatusConsulta;

/** Predicados e ordenações reutilizáveis para consultas. */
public final class ConsultaFiltros {
    private ConsultaFiltros() {}

    public static final Comparator<Consulta> MAIS_RECENTES =
            Comparator.comparing(Consulta::getData, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Consulta::getHorario, Comparator.nullsLast(Comparator.reverseOrder()));

    public static Predicate<Consulta> porPaciente(String pacienteId) {
        return consulta -> vazio(pacienteId) || pacienteId.equals(consulta.getPacienteId());
    }

    public static Predicate<Consulta> porProfissional(String profissionalId) {
        return consulta -> vazio(profissionalId) || profissionalId.equals(consulta.getResponsavelId());
    }

    public static Predicate<Consulta> porStatus(StatusConsulta status) {
        return consulta -> status == null || status == consulta.getStatus();
    }

    public static Predicate<Consulta> porData(LocalDate data) {
        return consulta -> data == null || data.equals(consulta.getData());
    }

    /** Combina todos os filtros informados; filtros nulos ou vazios são ignorados. */
    public static Predicate<Consulta> combinar(String pacienteId, String profissionalId,
            StatusConsulta status, LocalDate data) {
        return porPaciente(pacienteId).and(porProfissional(profissionalId))
                .and(porStatus(status)).and(porData(data));
    }

    public static List<Consulta> aplicar(List<Consulta> consultas, String pacienteId,
            String profissionalId, StatusConsulta status, LocalDate data) {
        return consultas.stream().filter(combinar(pacienteId, profissionalId, status, data))
                .sorted(MAIS_RECENTES).toList();
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
