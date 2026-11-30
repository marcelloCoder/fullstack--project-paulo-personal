package com.pauloroberto.personal.dto;

public record HorarioAgendaResponse(
        int diaSemana,
        String horario,
        boolean disponivel
) {
}
