package com.pauloroberto.personal.service;

import com.pauloroberto.personal.service.exception.LimiteExcedidoException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Bloqueia o login de um e-mail depois de várias senhas erradas seguidas.
 * A chave é o e-mail (e não o IP) porque a API recebe tudo pelo proxy do Next.
 */
@Component
public class LoginRateLimiter {

    static final int MAX_FALHAS = 5;
    static final Duration JANELA = Duration.ofMinutes(15);
    private static final int MAX_CHAVES = 10_000;

    private final Map<String, Deque<Instant>> falhas = new ConcurrentHashMap<>();
    private final Clock relogio;

    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    LoginRateLimiter(Clock relogio) {
        this.relogio = relogio;
    }

    public void verificar(String email) {
        Deque<Instant> fila = falhas.get(chave(email));
        if (fila == null) {
            return;
        }
        synchronized (fila) {
            limparAntigas(fila);
            if (fila.size() >= MAX_FALHAS) {
                throw new LimiteExcedidoException("Muitas tentativas de login. Aguarde 15 minutos e tente de novo.");
            }
        }
    }

    public void registrarFalha(String email) {
        if (falhas.size() > MAX_CHAVES) {
            falhas.entrySet().removeIf(entrada -> {
                synchronized (entrada.getValue()) {
                    limparAntigas(entrada.getValue());
                    return entrada.getValue().isEmpty();
                }
            });
        }
        Deque<Instant> fila = falhas.computeIfAbsent(chave(email), k -> new ArrayDeque<>());
        synchronized (fila) {
            limparAntigas(fila);
            fila.addLast(relogio.instant());
        }
    }

    public void limpar(String email) {
        falhas.remove(chave(email));
    }

    private void limparAntigas(Deque<Instant> fila) {
        Instant limite = relogio.instant().minus(JANELA);
        while (!fila.isEmpty() && fila.peekFirst().isBefore(limite)) {
            fila.removeFirst();
        }
    }

    private String chave(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
