package com.pauloroberto.personal.dto;

import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Usuario;

import java.math.BigDecimal;
import java.time.Instant;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String telefone,
        Papel papel,
        String objetivo,
        String problemasSaude,
        String tempoTreino,
        String lesao,
        String movimentosLimitados,
        String observacao,
        boolean ativo,
        Integer idade,
        String profissao,
        BigDecimal alturaM,
        BigDecimal pesoKg,
        Instant criadoEm
) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getPapel(),
                usuario.getObjetivo(),
                usuario.getProblemasSaude(),
                usuario.getTempoTreino(),
                usuario.getLesao(),
                usuario.getMovimentosLimitados(),
                usuario.getObservacao(),
                usuario.isAtivo(),
                usuario.getIdade(),
                usuario.getProfissao(),
                usuario.getAlturaM(),
                usuario.getPesoKg(),
                usuario.getCriadoEm()
        );
    }
}
