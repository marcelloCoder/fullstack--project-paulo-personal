package com.pauloroberto.personal.controller;

import com.pauloroberto.personal.dto.CadastroRequest;
import com.pauloroberto.personal.dto.LoginRequest;
import com.pauloroberto.personal.dto.PerfilAtualizacaoRequest;
import com.pauloroberto.personal.dto.SenhaAtualizacaoRequest;
import com.pauloroberto.personal.dto.UsuarioResponse;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.service.AuthService;
import com.pauloroberto.personal.service.CookieService;
import com.pauloroberto.personal.service.JwtService;
import com.pauloroberto.personal.service.LoginRateLimiter;
import com.pauloroberto.personal.service.exception.CredenciaisInvalidasException;
import com.pauloroberto.personal.service.exception.NaoAutenticadoException;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final CookieService cookieService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            CookieService cookieService,
            LoginRateLimiter loginRateLimiter
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> cadastrar(
            @Valid @RequestBody CadastroRequest request,
            HttpServletResponse response
    ) {
        UsuarioResponse usuario = authService.cadastrar(request);
        escreverCookie(response, jwtService.gerar(usuario.id(), 0));
        return ResponseEntity.status(HttpStatus.CREATED).body(usuario);
    }

    @PostMapping("/login")
    public UsuarioResponse entrar(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        loginRateLimiter.verificar(request.email());
        UsuarioResponse usuario;
        try {
            usuario = authService.autenticar(request);
        } catch (CredenciaisInvalidasException ex) {
            loginRateLimiter.registrarFalha(request.email());
            throw ex;
        }
        loginRateLimiter.limpar(request.email());
        escreverCookie(response, jwtService.gerar(usuario.id(), authService.versaoSessao(usuario.id())));
        return usuario;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> sair(Authentication authentication, HttpServletResponse response) {
        if (authentication != null && authentication.getPrincipal() instanceof Usuario usuario) {
            authService.encerrarSessoes(usuario.getId());
        }
        response.addHeader(HttpHeaders.SET_COOKIE, cookieService.limpar().toString());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UsuarioResponse eu(Authentication authentication) {
        return UsuarioResponse.de(atual(authentication));
    }

    @PutMapping("/me")
    public UsuarioResponse atualizar(
            @Valid @RequestBody PerfilAtualizacaoRequest request,
            Authentication authentication
    ) {
        return authService.atualizarPerfil(atual(authentication).getId(), request);
    }

    @PutMapping("/me/senha")
    public ResponseEntity<Void> alterarSenha(
            @Valid @RequestBody SenhaAtualizacaoRequest request,
            Authentication authentication,
            HttpServletResponse response
    ) {
        Long id = atual(authentication).getId();
        int versao = authService.alterarSenha(id, request);
        escreverCookie(response, jwtService.gerar(id, versao));
        return ResponseEntity.noContent().build();
    }

    private void escreverCookie(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookieService.criar(token).toString());
    }

    private Usuario atual(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        throw new NaoAutenticadoException();
    }
}
