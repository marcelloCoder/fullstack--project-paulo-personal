package com.pauloroberto.personal.service.exception;

/**
 * Um serviço de fora (o Gemini) falhou ou respondeu algo inútil. Vira HTTP 502.
 * A exceção não conhece HTTP: o status é decidido em
 * {@link com.pauloroberto.personal.controller.handler.TratadorDeErros}.
 */
public class FalhaServicoExternoException extends RuntimeException {

    public FalhaServicoExternoException() {
        super("O assistente não respondeu como esperado. Tente de novo em instantes.");
    }

    public FalhaServicoExternoException(String mensagem) {
        super(mensagem);
    }
}
