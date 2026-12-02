package com.pauloroberto.personal.service.exception;

/**
 * O e-mail informado já pertence a outra conta. Vira HTTP 409.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class EmailEmUsoException extends RuntimeException {

    public EmailEmUsoException() {
        super("Este e-mail já está em uso por outra conta. Use outro e-mail ou entre com ele.");
    }

    public EmailEmUsoException(String mensagem) {
        super(mensagem);
    }
}
