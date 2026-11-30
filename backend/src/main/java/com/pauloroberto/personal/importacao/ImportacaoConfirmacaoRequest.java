package com.pauloroberto.personal.importacao;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ImportacaoConfirmacaoRequest(
        Long alunoId,
        @NotNull(message = "Não há dados para importar.") List<ImportacaoItemRequest> itens
) {
}
