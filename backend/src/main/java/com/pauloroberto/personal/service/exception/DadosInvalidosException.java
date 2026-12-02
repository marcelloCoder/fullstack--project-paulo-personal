package com.pauloroberto.personal.service.exception;

/**
 * Um dado enviado está faltando ou com formato errado e não foi pego pela validação do DTO. Vira HTTP 400.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class DadosInvalidosException extends RuntimeException {

    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
