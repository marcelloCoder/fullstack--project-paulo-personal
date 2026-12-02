package com.pauloroberto.personal.dto;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ValidacaoPadroesTest {

    @ParameterizedTest
    @ValueSource(strings = {"(35) 99999-9999", "(35)99999-9999", "35999999999", "(11) 3333-4444", "1133334444", "(21) 98888 7777"})
    void aceitaTelefonesComDddValido(String telefone) {
        assertThat(telefone).matches(ValidacaoPadroes.TELEFONE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2392389293", "(23) 99999-9999", "99999-9999", "3599999999", "(35) 1234-5678", "123", "(00) 99999-9999", "359999999999"})
    void recusaTelefonesInvalidos(String telefone) {
        assertThat(telefone).doesNotMatch(ValidacaoPadroes.TELEFONE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nome@gmail.com", "aluno@exemplo.com.br", "a.b@email.com"})
    void aceitaEmailsComDominio(String email) {
        assertThat(email).matches(ValidacaoPadroes.EMAIL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nome@gmail", "nome@", "@gmail.com", "nome gmail.com"})
    void recusaEmailsSemDominio(String email) {
        assertThat(email).doesNotMatch(ValidacaoPadroes.EMAIL);
    }
}
