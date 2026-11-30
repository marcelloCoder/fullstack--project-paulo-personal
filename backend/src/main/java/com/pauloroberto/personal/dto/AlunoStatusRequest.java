package com.pauloroberto.personal.dto;

import jakarta.validation.constraints.NotNull;

public record AlunoStatusRequest(
        @NotNull(message = "Informe se o aluno está ativo.")
        Boolean ativo
) {
}
