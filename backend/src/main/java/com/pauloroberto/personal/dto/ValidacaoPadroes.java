package com.pauloroberto.personal.dto;

/**
 * Expressões regulares compartilhadas pelas validações dos DTOs de usuário.
 */
public final class ValidacaoPadroes {

    /** E-mail com domínio e extensão, ex.: nome@gmail.com. */
    public static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}$";

    /** DDDs brasileiros existentes (Anatel). */
    private static final String DDD =
            "(1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])";

    /**
     * Telefone com DDD válido: celular (9 + 8 dígitos) ou fixo (começa com 2 a 5, 8 dígitos).
     * Aceita "(35) 99999-9999", "35999999999", "(35) 3333-4444".
     */
    public static final String TELEFONE =
            "^\\(?" + DDD + "\\)?\\s?(9\\d{4}[\\s-]?\\d{4}|[2-5]\\d{3}[\\s-]?\\d{4})$";

    /** Mesmo padrão de telefone, mas permite vazio (campo opcional). */
    public static final String TELEFONE_OPCIONAL = "^$|" + TELEFONE;

    private ValidacaoPadroes() {
    }
}
