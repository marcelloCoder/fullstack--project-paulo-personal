package com.pauloroberto.personal.importacao;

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
