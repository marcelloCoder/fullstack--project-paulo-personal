package com.pauloroberto.personal.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TreinoRequest(
        @NotBlank(message = "Informe o nome do treino.")
        @Size(max = 80, message = "O treino pode ter no máximo 80 caracteres.")
        String nome,
        @Size(max = 1000, message = "A observação do treino pode ter no máximo 1000 caracteres.")
        String observacao,
        @NotNull(message = "Informe os dias da semana do treino.")
        @Size(max = 7, message = "Um treino tem no máximo 7 dias da semana.")
        List<@NotNull(message = "Informe o dia da semana.") @Min(value = 0, message = "Dia da semana inválido.") @Max(value = 6, message = "Dia da semana inválido.") Integer> diasSemana,
        @NotNull(message = "Informe os exercícios do treino.")
        @Size(min = 1, max = 30, message = "Cada treino precisa ter de 1 a 30 exercícios.")
        @Valid
        List<ExercicioRequest> exercicios
) {
}
