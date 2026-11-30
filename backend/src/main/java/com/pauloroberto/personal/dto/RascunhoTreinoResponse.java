package com.pauloroberto.personal.dto;

import java.util.List;

public record RascunhoTreinoResponse(
        String nome,
        String observacao,
        List<Integer> diasSemana,
        List<RascunhoExercicioResponse> exercicios
) {
}
