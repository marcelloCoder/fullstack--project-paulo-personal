package com.pauloroberto.personal.controller.handler;

import com.pauloroberto.personal.custom.ErroCustomizado;
import com.pauloroberto.personal.service.exception.NaoAutenticadoException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import tools.jackson.databind.json.JsonMapper;

/**
 * Responde os erros barrados pelo Spring Security (antes de chegar aos controllers)
 * no mesmo formato de {@link ErroCustomizado} usado pelo {@link TratadorDeErros}.
 */
public class RespostaDeErroSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String MENSAGEM_ACESSO_NEGADO =
            "Você não tem permissão para acessar esta área. Se acha que deveria ter, fale com o Paulo.";

    private final JsonMapper jsonMapper;

    public RespostaDeErroSeguranca(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        escrever(request, response, 401, "NAO_AUTENTICADO", new NaoAutenticadoException().getMessage());
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        escrever(request, response, 403, "ACESSO_NEGADO", MENSAGEM_ACESSO_NEGADO);
    }

    private void escrever(HttpServletRequest request, HttpServletResponse response, int status, String codigo,
                          String mensagem) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getWriter(), new ErroCustomizado(status, codigo, mensagem, request.getRequestURI()));
    }
}
