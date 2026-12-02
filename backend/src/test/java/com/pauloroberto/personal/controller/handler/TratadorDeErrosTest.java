package com.pauloroberto.personal.controller.handler;

import com.pauloroberto.personal.dto.FichaRequest;
import com.pauloroberto.personal.service.exception.ArquivoInvalidoException;
import com.pauloroberto.personal.service.exception.CredenciaisInvalidasException;
import com.pauloroberto.personal.service.exception.DadosInvalidosException;
import com.pauloroberto.personal.service.exception.EmailEmUsoException;
import com.pauloroberto.personal.service.exception.FalhaServicoExternoException;
import com.pauloroberto.personal.service.exception.LimiteExcedidoException;
import com.pauloroberto.personal.service.exception.NaoAutenticadoException;
import com.pauloroberto.personal.service.exception.RecursoNaoEncontradoException;
import com.pauloroberto.personal.service.exception.RegraNegocioException;
import com.pauloroberto.personal.service.exception.SenhaAtualIncorretaException;
import com.pauloroberto.personal.service.exception.ServicoIndisponivelException;

import jakarta.validation.Valid;

import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TratadorDeErrosTest {

    /** Controller de mentira que lança a exceção pedida pelo nome. */
    @RestController
    static class ControllerFalso {

        @GetMapping("/falha/{tipo}")
        String falhar(@PathVariable String tipo) {
            Supplier<RuntimeException> excecao = switch (tipo) {
                case "nao-encontrado" -> () -> new RecursoNaoEncontradoException("Não encontramos este aluno.");
                case "credenciais" -> CredenciaisInvalidasException::new;
                case "sem-login" -> NaoAutenticadoException::new;
                case "email" -> EmailEmUsoException::new;
                case "senha" -> SenhaAtualIncorretaException::new;
                case "dados" -> () -> new DadosInvalidosException("Informe o telefone.");
                case "regra" -> () -> new RegraNegocioException("Cadastre uma ficha para ativar este aluno.");
                case "arquivo" -> () -> new ArquivoInvalidoException("Envie um arquivo para importar.");
                case "limite" -> () -> new LimiteExcedidoException("Muitas tentativas.");
                case "indisponivel" -> ServicoIndisponivelException::new;
                case "externo" -> FalhaServicoExternoException::new;
                case "banco" -> () -> new DataIntegrityViolationException("unique violation on usuario(email)");
                default -> () -> new IllegalStateException("NullPointer em algum lugar interno");
            };
            throw excecao.get();
        }

        @GetMapping("/alunos/{id}")
        String aluno(@PathVariable Long id) {
            return "ok";
        }

        @PostMapping("/fichas")
        String ficha(@Valid @RequestBody FichaRequest ficha) {
            return "ok";
        }
    }

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ControllerFalso())
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    @ParameterizedTest(name = "{0} -> {1} {2}")
    @CsvSource({
            "nao-encontrado, 404, RECURSO_NAO_ENCONTRADO",
            "credenciais,    401, CREDENCIAIS_INVALIDAS",
            "sem-login,      401, NAO_AUTENTICADO",
            "email,          409, EMAIL_EM_USO",
            "senha,          400, SENHA_ATUAL_INCORRETA",
            "dados,          400, DADOS_INVALIDOS",
            "regra,          422, REGRA_DE_NEGOCIO",
            "arquivo,        400, ARQUIVO_INVALIDO",
            "limite,         429, LIMITE_EXCEDIDO",
            "indisponivel,   503, SERVICO_INDISPONIVEL",
            "externo,        502, FALHA_SERVICO_EXTERNO",
            "banco,          409, EMAIL_EM_USO",
            "inesperado,     500, ERRO_INTERNO",
    })
    void cadaExcecaoTemSeuStatusECodigo(String tipo, int status, String codigo) throws Exception {
        mockMvc.perform(get("/falha/" + tipo))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.mensagem").isNotEmpty())
                .andExpect(jsonPath("$.caminho").value("/falha/" + tipo))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.erros").isArray());
    }

    @Test
    void erroInesperadoNaoVazaDetalheTecnico() throws Exception {
        mockMvc.perform(get("/falha/inesperado"))
                .andExpect(jsonPath("$.mensagem", not(containsString("NullPointer"))))
                .andExpect(jsonPath("$.mensagem", containsString("Tente de novo")));
    }

    @Test
    void emailEmUsoNaoRepeteAMensagemNaLista() throws Exception {
        mockMvc.perform(get("/falha/email"))
                .andExpect(jsonPath("$.mensagem", containsString("e-mail já está em uso")))
                .andExpect(jsonPath("$.erros").isEmpty());
    }

    @Test
    void validacaoMostraContextoSemCaminhoTecnico() throws Exception {
        String ficha = """
                {"titulo":"", "inicio":"2026-12-01",
                 "treinos":[{"nome":"A","diasSemana":[1],
                   "exercicios":[{"nome":"","series":3,"repeticoes":10,"cargaKg":10,"descansoSegundos":60}]}]}
                """;

        mockMvc.perform(post("/fichas").contentType(MediaType.APPLICATION_JSON).content(ficha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.erros", hasItem("Informe o título da ficha.")))
                .andExpect(jsonPath("$.erros", hasItem("Treino 1, exercício 1: Informe o nome do exercício.")))
                .andExpect(jsonPath("$.erros[*]", not(hasItem(containsString("treinos[")))))
                .andExpect(jsonPath("$.campos[*].campo", hasItem("treinos[0].exercicios[0].nome")));
    }

    @Test
    void dataEmFormatoErradoViraMensagemAmigavel() throws Exception {
        String ficha = """
                {"titulo":"Ficha", "inicio":"31/12/2026", "treinos":[]}
                """;

        mockMvc.perform(post("/fichas").contentType(MediaType.APPLICATION_JSON).content(ficha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("FORMATO_INVALIDO"))
                .andExpect(jsonPath("$.erros", contains("Informe uma data válida.")));
    }

    @Test
    void jsonQuebradoNaoMostraErroDoParser() throws Exception {
        mockMvc.perform(post("/fichas").contentType(MediaType.APPLICATION_JSON).content("{titulo:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CORPO_ILEGIVEL"))
                .andExpect(jsonPath("$.mensagem", not(containsString("JSON"))));
    }

    @Test
    void idNaoNumericoViraMensagemAmigavel() throws Exception {
        mockMvc.perform(get("/alunos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
                .andExpect(jsonPath("$.mensagem", containsString("código do registro")));
    }

    @Test
    void metodoNaoPermitidoResponde405() throws Exception {
        mockMvc.perform(post("/alunos/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value("OPERACAO_NAO_PERMITIDA"));
    }
}
