package com.pauloroberto.personal.dto;

public record AssistenteChatResponse(
        String resposta,
        AssistenteAcao acao,
        RascunhoAlunoResponse rascunhoAluno,
        RascunhoFichaResponse rascunhoFicha,
        String transcricao
) {
}
