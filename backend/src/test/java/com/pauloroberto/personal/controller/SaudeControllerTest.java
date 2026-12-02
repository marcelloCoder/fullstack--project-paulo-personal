package com.pauloroberto.personal.controller;

import com.pauloroberto.personal.config.CorsProperties;
import com.pauloroberto.personal.config.JwtFiltro;
import com.pauloroberto.personal.config.SecurityConfig;
import com.pauloroberto.personal.config.SegurancaProperties;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SaudeController.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({SecurityConfig.class, JwtFiltro.class, JwtService.class})
@EnableConfigurationProperties({SegurancaProperties.class, CorsProperties.class})
class SaudeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void respondeOkSemLoginESemTocarNoBanco() throws Exception {
        mockMvc.perform(get("/api/saude"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        verifyNoInteractions(usuarioRepository);
    }
}
