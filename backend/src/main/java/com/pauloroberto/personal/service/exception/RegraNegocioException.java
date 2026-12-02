package com.pauloroberto.personal.service.exception;

/**
 * Os dados estão bem formados, mas a operação fere uma regra do negócio (ex.: dia repetido na ficha). Vira HTTP 422.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
