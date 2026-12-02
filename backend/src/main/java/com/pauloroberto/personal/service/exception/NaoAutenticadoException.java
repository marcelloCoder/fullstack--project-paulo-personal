package com.pauloroberto.personal.service.exception;

/**
 * A operação exige login e não há sessão válida. Vira HTTP 401.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class NaoAutenticadoException extends RuntimeException {

    public NaoAutenticadoException() {
        super("Sua sessão expirou ou você não entrou. Faça login para continuar.");
    }

    public NaoAutenticadoException(String mensagem) {
        super(mensagem);
    }
}
