package com.pauloroberto.personal.importacao;

import com.pauloroberto.personal.ficha.FichaRequest;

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
        String observacao,
        List<FichaRequest> fichas
) {
}
