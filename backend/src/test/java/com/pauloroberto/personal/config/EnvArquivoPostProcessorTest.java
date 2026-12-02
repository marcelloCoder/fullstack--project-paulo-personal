package com.pauloroberto.personal.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.DefaultResourceLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvArquivoPostProcessorTest {

    @TempDir
    Path pasta;

    @Test
    void encontraOEnvSubindoAPartirDaPastaDoJar() throws IOException {
        Path raiz = pasta.resolve("projeto");
        Path target = raiz.resolve("backend").resolve("target");
        Files.createDirectories(target);
        Files.writeString(raiz.resolve(".env"), "GEMINI_API_KEY=chave-de-teste\n");

        assertEquals(raiz.resolve(".env"), EnvArquivoPostProcessor.subir(target));
        assertEquals(raiz.resolve(".env"), EnvArquivoPostProcessor.subir(raiz.resolve("backend")));
        assertEquals(raiz.resolve(".env"), EnvArquivoPostProcessor.subir(raiz));
    }

    @Test
    void naoSobeAlemDosNiveisCombinados() throws IOException {
        Path fundo = pasta;
        for (int nivel = 0; nivel < 9; nivel++) {
            fundo = fundo.resolve("nivel" + nivel);
        }
        Files.createDirectories(fundo);
        Files.writeString(pasta.resolve(".env"), "GEMINI_API_KEY=longe\n");

        assertNull(EnvArquivoPostProcessor.subir(fundo));
    }

    @Test
    void perfisDeExecucaoUsamAChaveDoArquivoQuandoAVariavelEstaVazia() throws IOException {
        Path env = arquivoEnv("chave-do-arquivo");
        for (String perfil : new String[]{"dev", "test", "prod"}) {
            ConfigurableEnvironment environment = ambiente(perfil);
            environment.getPropertySources().addFirst(new MapPropertySource(
                    "variavelVazia",
                    Map.of("GEMINI_API_KEY", "  ", "GEMINI_MODEL", "  ")
            ));
            new EnvArquivoPostProcessor().aplicar(environment, env);
            carregarConfiguracao(environment);

            assertEquals("chave-do-arquivo", environment.getProperty("app.gemini.api-key"), perfil);
            assertEquals("gemini-3.5-flash-lite", environment.getProperty("app.gemini.model"), perfil);
        }
    }

    @Test
    void variavelDoSistemaPrevaleceSobreOArquivo() throws IOException {
        Path env = arquivoEnv("chave-do-arquivo");
        for (String perfil : new String[]{"dev", "test", "prod"}) {
            ConfigurableEnvironment environment = ambiente(perfil);
            environment.getPropertySources().addFirst(new MapPropertySource(
                    "variavelDoSistema",
                    Map.of("GEMINI_API_KEY", "chave-do-sistema")
            ));
            new EnvArquivoPostProcessor().aplicar(environment, env);
            carregarConfiguracao(environment);

            assertEquals("chave-do-sistema", environment.getProperty("app.gemini.api-key"), perfil);
        }
    }

    @Test
    void testesAutomatizadosNaoRecebemAChave() throws IOException {
        String automatizado = Files.readString(Path.of("src/test/resources/application-test.yml"));
        String local = Files.readString(Path.of("src/main/resources/application-test.yml"));

        assertFalse(automatizado.contains("${GEMINI_API_KEY"));
        assertTrue(automatizado.contains("api-key:"));
        assertTrue(local.contains("api-key: ${GEMINI_API_KEY:}"));
    }

    private Path arquivoEnv(String chave) throws IOException {
        Path env = pasta.resolve(".env");
        Files.writeString(env, """
                DATABASE_URL=jdbc:h2:mem:verificacao
                DATABASE_USERNAME=sa
                DATABASE_PASSWORD=x
                JWT_SEGREDO=segredo-de-verificacao-com-32-chars
                ADMIN_EMAIL=paulo@test.local
                ADMIN_PASSWORD=senha
                FRONTEND_ORIGIN=http://localhost:3000
                GEMINI_API_KEY=%s
                GEMINI_MODEL=gemini-3.5-flash-lite
                """.formatted(chave));
        return env;
    }

    private ConfigurableEnvironment ambiente(String perfil) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.setActiveProfiles(perfil);
        environment.getPropertySources().addFirst(new MapPropertySource(
                "pastaDaConfiguracao",
                Map.of("spring.config.location", "file:./src/main/resources/")
        ));
        return environment;
    }

    private void carregarConfiguracao(ConfigurableEnvironment environment) {
        ConfigDataEnvironmentPostProcessor.applyTo(
                environment,
                new DefaultResourceLoader(),
                new DefaultBootstrapContext()
        );
    }
}
