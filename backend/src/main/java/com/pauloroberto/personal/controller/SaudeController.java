package com.pauloroberto.personal.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Health check usado pelo Render e pelo ping que mantém o serviço acordado.
 * Não acessa o banco, para que o Neon possa hibernar entre os acessos reais.
 */
@RestController
@RequestMapping("/api/saude")
public class SaudeController {

    @GetMapping
    public Map<String, String> verificar() {
        return Map.of("status", "ok");
    }
}
