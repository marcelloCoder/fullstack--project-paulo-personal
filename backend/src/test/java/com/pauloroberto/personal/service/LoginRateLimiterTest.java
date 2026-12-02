package com.pauloroberto.personal.service;

import com.pauloroberto.personal.service.exception.LimiteExcedidoException;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimiterTest {

    private static final Instant AGORA = Instant.parse("2026-12-02T12:00:00Z");

    /** Relógio que o teste consegue adiantar. */
    private static final class RelogioAjustavel extends Clock {
        private Instant instante = AGORA;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }

    @Test
    void bloqueiaDepoisDeCincoSenhasErradas() {
        LoginRateLimiter limitador = new LoginRateLimiter(new RelogioAjustavel());
        for (int i = 0; i < LoginRateLimiter.MAX_FALHAS; i++) {
            limitador.verificar("Ana@Test.local");
            limitador.registrarFalha("ana@test.local ");
        }

        assertThatThrownBy(() -> limitador.verificar("ana@test.local"))
                .isInstanceOf(LimiteExcedidoException.class)
                .hasMessageContaining("Muitas tentativas");
        assertThatCode(() -> limitador.verificar("outro@test.local")).doesNotThrowAnyException();
    }

    @Test
    void liberaDepoisDaJanela() {
        RelogioAjustavel relogio = new RelogioAjustavel();
        LoginRateLimiter limitador = new LoginRateLimiter(relogio);
        for (int i = 0; i < LoginRateLimiter.MAX_FALHAS; i++) {
            limitador.registrarFalha("ana@test.local");
        }
        relogio.instante = AGORA.plus(LoginRateLimiter.JANELA).plus(Duration.ofSeconds(1));

        assertThatCode(() -> limitador.verificar("ana@test.local")).doesNotThrowAnyException();
    }

    @Test
    void loginCertoZeraAsFalhas() {
        LoginRateLimiter limitador = new LoginRateLimiter(new RelogioAjustavel());
        for (int i = 0; i < LoginRateLimiter.MAX_FALHAS; i++) {
            limitador.registrarFalha("ana@test.local");
        }
        limitador.limpar("ana@test.local");

        assertThatCode(() -> limitador.verificar("ana@test.local")).doesNotThrowAnyException();
    }
}
