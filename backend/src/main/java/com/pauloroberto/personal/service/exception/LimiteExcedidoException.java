package com.pauloroberto.personal.service.exception;

/**
 * Muitas tentativas em pouco tempo (login, assistente, cota do Gemini). Vira HTTP 429.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class LimiteExcedidoException extends RuntimeException {

    public LimiteExcedidoException(String mensagem) {
        super(mensagem);
    }
}
