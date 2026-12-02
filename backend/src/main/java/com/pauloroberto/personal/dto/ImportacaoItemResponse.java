package com.pauloroberto.personal.dto;

import java.math.BigDecimal;
import java.util.List;

public record ImportacaoItemResponse(
        boolean aceito,
        String motivo,
        String nome,
        String email,
        String telefone,
        Integer idade,
        String profissao,
        BigDecimal alturaM,
        BigDecimal pesoKg,
        String objetivo,
        String problemasSaude,
        String tempoTreino,
        String lesao,
        String movimentosLimitados,
        String observacao,
        List<FichaRequest> fichas
) {
}
