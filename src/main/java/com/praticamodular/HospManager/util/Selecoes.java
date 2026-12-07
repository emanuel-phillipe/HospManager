package com.praticamodular.HospManager.util;

import java.time.LocalDate;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Selecoes {
    private Selecoes() {}

    public static <T> Predicate<T> noPeriodo(Function<T, LocalDate> data, LocalDate inicio, LocalDate fim) {
        return item -> {
            LocalDate dia = data.apply(item);
            return dia != null && (inicio == null || !dia.isBefore(inicio))
                    && (fim == null || !dia.isAfter(fim));
        };
    }

    public static <T, K> Map<K, Long> contarPor(Stream<T> itens, Function<T, K> chave) {
        return itens.map(chave).filter(valor -> valor != null)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }
}
