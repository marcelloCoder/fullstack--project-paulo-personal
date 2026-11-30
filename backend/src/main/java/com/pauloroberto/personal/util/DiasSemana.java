package com.pauloroberto.personal.util;

import java.util.List;

public final class DiasSemana {

    static final List<String> NOMES = List.of(
            "domingo",
            "segunda-feira",
            "terça-feira",
            "quarta-feira",
            "quinta-feira",
            "sexta-feira",
            "sábado"
    );

    private DiasSemana() {
    }

    public static String nome(int dia) {
        if (dia < 0 || dia > 6) {
            return "dia inválido";
        }
        return NOMES.get(dia);
    }
}
