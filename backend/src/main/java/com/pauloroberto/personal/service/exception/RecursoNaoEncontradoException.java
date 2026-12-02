package com.pauloroberto.personal.service.exception;

/**
 * Algo que a operação precisa não existe mais (aluno, ficha etc.). Vira HTTP 404.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
