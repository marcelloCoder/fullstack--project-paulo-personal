package com.pauloroberto.personal.service.exception;

/**
 * Na troca de senha, a senha atual digitada não confere. Vira HTTP 400.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class SenhaAtualIncorretaException extends RuntimeException {

    public SenhaAtualIncorretaException() {
        super("A senha atual não confere. Confira e tente de novo.");
    }

    public SenhaAtualIncorretaException(String mensagem) {
        super(mensagem);
    }
}
