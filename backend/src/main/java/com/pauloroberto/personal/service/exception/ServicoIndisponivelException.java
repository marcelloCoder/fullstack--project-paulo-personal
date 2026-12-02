package com.pauloroberto.personal.service.exception;

/**
 * Um recurso do servidor está desligado ou sem configuração. Vira HTTP 503.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class ServicoIndisponivelException extends RuntimeException {

    public ServicoIndisponivelException() {
        super("Este recurso está indisponível no momento. Tente de novo mais tarde.");
    }

    public ServicoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
