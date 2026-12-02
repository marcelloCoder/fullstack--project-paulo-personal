package com.pauloroberto.personal.service;

import com.pauloroberto.personal.dto.CadastroRequest;
import com.pauloroberto.personal.dto.LoginRequest;
import com.pauloroberto.personal.dto.PerfilAtualizacaoRequest;
import com.pauloroberto.personal.dto.SenhaAtualizacaoRequest;
import com.pauloroberto.personal.dto.UsuarioResponse;
import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.exception.CredenciaisInvalidasException;
import com.pauloroberto.personal.service.exception.DadosInvalidosException;
import com.pauloroberto.personal.service.exception.EmailEmUsoException;
import com.pauloroberto.personal.service.exception.NaoAutenticadoException;
import com.pauloroberto.personal.service.exception.SenhaAtualIncorretaException;
import com.pauloroberto.personal.util.Medidas;
import com.pauloroberto.personal.util.Textos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UsuarioResponse cadastrar(CadastroRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new EmailEmUsoException();
        }
        Usuario usuario = new Usuario();
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setTelefone(Textos.limpar(request.telefone()));
        usuario.setIdade(request.idade());
        usuario.setProfissao(Textos.limpar(request.profissao()));
        usuario.setAlturaM(Medidas.normalizarAltura(request.alturaM()));
        usuario.setPesoKg(Medidas.normalizarPeso(request.pesoKg()));
        usuario.setObjetivo(Textos.limpar(request.objetivo()));
        usuario.setProblemasSaude(Textos.limpar(request.problemasSaude()));
        usuario.setTempoTreino(Textos.limpar(request.tempoTreino()));
        usuario.setLesao(Textos.limpar(request.lesao()));
        usuario.setMovimentosLimitados(Textos.limpar(request.movimentosLimitados()));
        usuario.setPapel(Papel.ALUNO);
        usuario.setAtivo(false);
        Usuario salvo = usuarioRepository.save(usuario);
        logger.info("Aluno cadastrado: {}", salvo.getEmail());
        return UsuarioResponse.de(salvo);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse autenticar(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException());
        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new CredenciaisInvalidasException();
        }
        logger.info("Login de {}", usuario.getEmail());
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(Long id, PerfilAtualizacaoRequest request) {
        Usuario usuario = carregar(id);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        usuarioRepository.findByEmailIgnoreCase(email).ifPresent(outro -> {
            if (!outro.getId().equals(usuario.getId())) {
                throw new EmailEmUsoException();
            }
        });
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        if (usuario.getPapel() == Papel.ALUNO) {
            exigirDadosDoAluno(request);
            usuario.setTelefone(Textos.limpar(request.telefone()));
            usuario.setObjetivo(Textos.limpar(request.objetivo()));
            usuario.setProblemasSaude(Textos.limpar(request.problemasSaude()));
            usuario.setTempoTreino(Textos.limpar(request.tempoTreino()));
            usuario.setLesao(Textos.limpar(request.lesao()));
            usuario.setMovimentosLimitados(Textos.limpar(request.movimentosLimitados()));
            usuario.setIdade(request.idade());
            usuario.setProfissao(Textos.limpar(request.profissao()));
            usuario.setAlturaM(Medidas.normalizarAltura(request.alturaM()));
            usuario.setPesoKg(Medidas.normalizarPeso(request.pesoKg()));
        } else {
            usuario.setTelefone(Textos.limpar(request.telefone()));
        }
        logger.info("Perfil atualizado: {}", usuario.getId());
        return UsuarioResponse.de(usuario);
    }

    @Transactional(readOnly = true)
    public int versaoSessao(Long id) {
        return carregar(id).getSessaoVersao();
    }

    /** Invalida todos os tokens já emitidos para o usuário (logout em todos os aparelhos). */
    @Transactional
    public void encerrarSessoes(Long id) {
        usuarioRepository.findById(id).ifPresent(usuario -> {
            usuario.setSessaoVersao(usuario.getSessaoVersao() + 1);
            logger.info("Sessões encerradas: {}", usuario.getId());
        });
    }

    /** Troca a senha, derruba as sessões antigas e devolve a nova versão de sessão. */
    @Transactional
    public int alterarSenha(Long id, SenhaAtualizacaoRequest request) {
        Usuario usuario = carregar(id);
        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new SenhaAtualIncorretaException();
        }
        usuario.setSenhaHash(passwordEncoder.encode(request.senhaNova()));
        usuario.setSessaoVersao(usuario.getSessaoVersao() + 1);
        logger.info("Senha alterada: {}", usuario.getId());
        return usuario.getSessaoVersao();
    }

    private void exigirDadosDoAluno(PerfilAtualizacaoRequest request) {
        if (Textos.limpar(request.telefone()) == null) {
            throw new DadosInvalidosException("Informe o telefone.");
        }
        if (request.idade() == null) {
            throw new DadosInvalidosException("Informe a idade.");
        }
        if (Textos.limpar(request.profissao()) == null) {
            throw new DadosInvalidosException("Informe a profissão.");
        }
        if (request.alturaM() == null) {
            throw new DadosInvalidosException("Informe a altura.");
        }
        if (request.pesoKg() == null) {
            throw new DadosInvalidosException("Informe o peso.");
        }
        if (Textos.limpar(request.objetivo()) == null) {
            throw new DadosInvalidosException("Informe o objetivo.");
        }
        if (Textos.limpar(request.problemasSaude()) == null) {
            throw new DadosInvalidosException("Informe os problemas de saúde.");
        }
        if (Textos.limpar(request.tempoTreino()) == null) {
            throw new DadosInvalidosException("Informe há quanto tempo treina.");
        }
        if (Textos.limpar(request.lesao()) == null) {
            throw new DadosInvalidosException("Informe a lesão.");
        }
        if (Textos.limpar(request.movimentosLimitados()) == null) {
            throw new DadosInvalidosException("Informe os movimentos limitados.");
        }
    }

    private Usuario carregar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NaoAutenticadoException());
    }
}
