package com.pauloroberto.personal.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(length = 20)
    private String telefone;

    @Column(name = "peso_kg", precision = 5, scale = 1)
    private BigDecimal pesoKg;

    private Integer idade;

    @Column(length = 120)
    private String profissao;

    @Column(name = "altura_m", precision = 3, scale = 2)
    private BigDecimal alturaM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Papel papel;

    @Column(nullable = false)
    private boolean ativo;

    @Column(length = 200)
    private String objetivo;

    @Column(name = "problemas_saude", length = 500)
    private String problemasSaude;

    @Column(name = "tempo_treino", length = 120)
    private String tempoTreino;

    @Column(length = 500)
    private String lesao;

    @Column(name = "movimentos_limitados", length = 500)
    private String movimentosLimitados;

    @Column(length = 2000)
    private String observacao;

    /** Sobe a cada logout ou troca de senha; tokens com versão menor deixam de valer. */
    @Column(name = "sessao_versao", nullable = false, columnDefinition = "integer default 0 not null")
    private int sessaoVersao;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @PrePersist
    void aoCriar() {
        criadoEm = Instant.now();
    }
}
