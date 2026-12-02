package com.pauloroberto.personal.controller;

import com.pauloroberto.personal.config.CorsProperties;
import com.pauloroberto.personal.config.JwtFiltro;
import com.pauloroberto.personal.config.SecurityConfig;
import com.pauloroberto.personal.config.SegurancaProperties;
import com.pauloroberto.personal.dto.UsuarioResponse;
import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.AuthService;
import com.pauloroberto.personal.service.CookieService;
import com.pauloroberto.personal.service.JwtService;
import com.pauloroberto.personal.service.LoginRateLimiter;
import com.pauloroberto.personal.service.exception.CredenciaisInvalidasException;

import jakarta.servlet.http.Cookie;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({SecurityConfig.class, JwtFiltro.class, JwtService.class, CookieService.class, LoginRateLimiter.class})
@EnableConfigurationProperties({SegurancaProperties.class, CorsProperties.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    private Usuario usuario(long id, int versao) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Ana");
        usuario.setEmail("ana@test.local");
        usuario.setPapel(Papel.ALUNO);
        usuario.setAtivo(true);
        usuario.setSessaoVersao(versao);
        return usuario;
    }

    @Test
    void bloqueiaLoginDepoisDeCincoSenhasErradas() throws Exception {
        when(authService.autenticar(any())).thenThrow(new CredenciaisInvalidasException());
        String corpo = "{\"email\":\"bruta@test.local\",\"senha\":\"errada123\"}";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void tokenDeVersaoAntigaNaoAutentica() throws Exception {
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario(7L, 1)));

        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("sessao", jwtService.gerar(7L, 0))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("sessao", jwtService.gerar(7L, 1))))
                .andExpect(status().isOk());
    }

    @Test
    void logoutEncerraAsSessoesDoUsuario() throws Exception {
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario(7L, 0)));

        mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("sessao", jwtService.gerar(7L, 0))))
                .andExpect(status().isNoContent());

        verify(authService).encerrarSessoes(7L);
    }

    @Test
    void rotaInexistenteResponde404() throws Exception {
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario(7L, 0)));

        mockMvc.perform(get("/api/nao-existe").cookie(new Cookie("sessao", jwtService.gerar(7L, 0))))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginGravaCookieHttpOnly() throws Exception {
        when(authService.autenticar(any())).thenReturn(
                new UsuarioResponse(1L, "Ana", "ana@test.local", null, Papel.ALUNO, null, null, null, null, null, null, true, null, null, null, null, null)
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@test.local\",\"senha\":\"senha1234\"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("sessao"))
                .andExpect(cookie().httpOnly("sessao", true))
                .andExpect(jsonPath("$.papel").value("ALUNO"));
    }

    @Test
    void fichaSemLoginResponde401() throws Exception {
        mockMvc.perform(get("/api/me/ficha"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Sua sessão expirou ou você não entrou. Faça login para continuar."));
    }
}
