package com.pauloroberto.personal.controller;

import com.pauloroberto.personal.config.CorsProperties;
import com.pauloroberto.personal.config.JwtFiltro;
import com.pauloroberto.personal.config.SecurityConfig;
import com.pauloroberto.personal.config.SegurancaProperties;
import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.CookieService;
import com.pauloroberto.personal.service.ImportacaoService;
import com.pauloroberto.personal.service.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.Cookie;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ImportacaoController.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({SecurityConfig.class, JwtFiltro.class, JwtService.class, CookieService.class})
@EnableConfigurationProperties({SegurancaProperties.class, CorsProperties.class})
class ImportacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ImportacaoService importacaoService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void alunoComumNaoAcessaImportacao() throws Exception {
        Usuario aluno = new Usuario();
        aluno.setId(4L);
        aluno.setNome("Bia");
        aluno.setEmail("bia@teste.local");
        aluno.setPapel(Papel.ALUNO);
        aluno.setAtivo(true);
        aluno.setSenhaHash("hash");
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(aluno));
        String token = jwtService.gerar(4L);
        Cookie sessao = new Cookie("sessao", token);

        mockMvc.perform(multipart("/api/admin/importacoes/previa")
                        .file(new MockMultipartFile(
                                "arquivo",
                                "alunos.csv",
                                "text/csv",
                                "nome\nBia".getBytes(StandardCharsets.UTF_8)
                        ))
                        .cookie(sessao))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para acessar esta área. Se acha que deveria ter, fale com o Paulo."));

        mockMvc.perform(post("/api/admin/importacoes/confirmar")
                        .cookie(sessao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunoId\":null,\"itens\":[]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para acessar esta área. Se acha que deveria ter, fale com o Paulo."));

        verify(importacaoService, never()).previa(any(), any(), any(), any());
        verify(importacaoService, never()).confirmar(any());
    }
}
