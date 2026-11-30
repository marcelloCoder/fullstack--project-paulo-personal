package com.pauloroberto.personal.dto;

import java.math.BigDecimal;

public record RascunhoExercicioResponse(
        String nome,
        Integer series,
        Integer repeticoes,
        BigDecimal cargaKg,
        Integer descansoSegundos,
        String observacao
) {
}
