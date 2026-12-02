package com.pauloroberto.personal.custom;

import java.time.Instant;
import java.util.List;

/**
 * Corpo padrão de toda resposta de erro da API.
 * Os campos {@code status}, {@code mensagem} e {@code erros} são os que o frontend já lê.
 */
public class ErroCustomizado {

    private final Instant timestamp;
    private final int status;
    private final String codigo;
    private final String mensagem;
    private final String caminho;

    public ErroCustomizado(int status, String codigo, String mensagem, String caminho) {
        this.timestamp = Instant.now();
        this.status = status;
        this.codigo = codigo;
        this.mensagem = mensagem;
        this.caminho = caminho;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    /** Identificador estável do tipo de erro, para o frontend decidir o que fazer sem comparar textos. */
    public String getCodigo() {
        return codigo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getCaminho() {
        return caminho;
    }

    /** Lista de detalhes legíveis. Vazia nos erros que não são de validação. */
    public List<String> getErros() {
        return List.of();
    }
}
