package com.pauloroberto.personal.dto;

public record ImportacaoResultadoItem(
        boolean gravado,
        String motivo,
        Long alunoId,
        String nome,
        String email,
        String senhaTemporaria,
        int fichasCriadas
) {
}
