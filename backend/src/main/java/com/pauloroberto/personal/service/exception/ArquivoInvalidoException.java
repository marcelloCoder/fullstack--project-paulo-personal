package com.pauloroberto.personal.service.exception;

/**
 * Arquivo ou áudio enviado não pôde ser usado (vazio, grande, formato errado, ilegível). Vira HTTP 400.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class ArquivoInvalidoException extends RuntimeException {

    public ArquivoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
