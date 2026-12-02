package com.pauloroberto.personal.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EnvArquivoPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final Logger logger = LoggerFactory.getLogger(EnvArquivoPostProcessor.class);
    private static final int NIVEIS = 8;

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (emTesteAutomatizado()) {
            return;
        }
        Path arquivo = localizar();
        if (arquivo == null) {
            return;
        }
        aplicar(environment, arquivo);
    }

    void aplicar(ConfigurableEnvironment environment, Path arquivo) {
        Map<String, Object> preenchidos = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entrada : ler(arquivo).entrySet()) {
            String valor = String.valueOf(entrada.getValue()).trim();
            if (valor.isEmpty() || jaDefinido(environment, entrada.getKey())) {
                continue;
            }
            preenchidos.put(entrada.getKey(), valor);
        }
        if (preenchidos.isEmpty()) {
            return;
        }
        environment.getPropertySources().addFirst(new MapPropertySource("arquivoEnv", preenchidos));
        logger.info("Variáveis carregadas de {}", arquivo.toAbsolutePath());
    }

    static Path subir(Path inicio) {
        Path atual = inicio == null ? null : inicio.toAbsolutePath().normalize();
        for (int nivel = 0; nivel < NIVEIS && atual != null; nivel++) {
            Path candidato = atual.resolve(".env");
            if (Files.isRegularFile(candidato)) {
                return candidato;
            }
            atual = atual.getParent();
        }
        return null;
    }

    private boolean emTesteAutomatizado() {
        return System.getProperty("surefire.test.class.path") != null
                || System.getProperty("failsafe.test.class.path") != null;
    }

    private Path localizar() {
        Path peloDiretorio = subir(Path.of(System.getProperty("user.dir", ".")));
        if (peloDiretorio != null) {
            return peloDiretorio;
        }
        return subir(caminhoDoCodigo());
    }

    private Path caminhoDoCodigo() {
        try {
            var origem = EnvArquivoPostProcessor.class.getProtectionDomain().getCodeSource();
            if (origem == null || origem.getLocation() == null) {
                return null;
            }
            Path caminho = Path.of(origem.getLocation().toURI());
            return Files.isRegularFile(caminho) ? caminho.getParent() : caminho;
        } catch (URISyntaxException | IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean jaDefinido(ConfigurableEnvironment environment, String nome) {
        for (PropertySource<?> fonte : environment.getPropertySources()) {
            if ("arquivoEnv".equals(fonte.getName())) {
                continue;
            }
            Object valor = fonte.getProperty(nome);
            if (valor != null && !String.valueOf(valor).isBlank()) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Object> ler(Path arquivo) {
        Map<String, Object> valores = new LinkedHashMap<>();
        List<String> linhas;
        try {
            linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            logger.warn("Não foi possível ler {}: {}", arquivo.toAbsolutePath(), ex.getMessage());
            return valores;
        }
        boolean primeira = true;
        for (String bruta : linhas) {
            String linha = bruta;
            if (primeira) {
                linha = linha.replace("\uFEFF", "");
                primeira = false;
            }
            linha = linha.trim();
            if (linha.isEmpty() || linha.startsWith("#")) {
                continue;
            }
            int separador = linha.indexOf('=');
            if (separador <= 0) {
                continue;
            }
            String nome = linha.substring(0, separador).trim();
            String valor = linha.substring(separador + 1).trim();
            if (valor.length() >= 2 && ((valor.startsWith("\"") && valor.endsWith("\"")) || (valor.startsWith("'") && valor.endsWith("'")))) {
                valor = valor.substring(1, valor.length() - 1);
            }
            valores.put(nome, valor);
        }
        return valores;
    }
}
