package com.pauloroberto.personal.controller.handler;

import com.pauloroberto.personal.custom.ErroCustomizado;
import com.pauloroberto.personal.custom.ErroValidacao;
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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.Temporal;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Converte cada exceção em uma resposta HTTP com mensagem pensada para o usuário final.
 * As exceções de domínio ({@code service.exception}) não conhecem HTTP: o status de cada uma é decidido aqui.
 * Detalhes técnicos vão só para o log.
 */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger logger = LoggerFactory.getLogger(TratadorDeErros.class);

    // ---------- Exceções de domínio ----------

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroCustomizado> recursoNaoEncontrado(RecursoNaoEncontradoException ex, HttpServletRequest req) {
        return erro(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", ex.getMessage(), req);
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroCustomizado> credenciaisInvalidas(CredenciaisInvalidasException ex, HttpServletRequest req) {
        return erro(HttpStatus.UNAUTHORIZED, "CREDENCIAIS_INVALIDAS", ex.getMessage(), req);
    }

    @ExceptionHandler(NaoAutenticadoException.class)
    public ResponseEntity<ErroCustomizado> naoAutenticado(NaoAutenticadoException ex, HttpServletRequest req) {
        return erro(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", ex.getMessage(), req);
    }

    @ExceptionHandler(EmailEmUsoException.class)
    public ResponseEntity<ErroCustomizado> emailEmUso(EmailEmUsoException ex, HttpServletRequest req) {
        return erro(HttpStatus.CONFLICT, "EMAIL_EM_USO", ex.getMessage(), req);
    }

    @ExceptionHandler(SenhaAtualIncorretaException.class)
    public ResponseEntity<ErroCustomizado> senhaAtualIncorreta(SenhaAtualIncorretaException ex, HttpServletRequest req) {
        return erro(HttpStatus.BAD_REQUEST, "SENHA_ATUAL_INCORRETA", ex.getMessage(), req);
    }

    @ExceptionHandler(DadosInvalidosException.class)
    public ResponseEntity<ErroCustomizado> dadosInvalidos(DadosInvalidosException ex, HttpServletRequest req) {
        return erro(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", ex.getMessage(), req);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroCustomizado> regraNegocio(RegraNegocioException ex, HttpServletRequest req) {
        return erro(HttpStatus.UNPROCESSABLE_CONTENT, "REGRA_DE_NEGOCIO", ex.getMessage(), req);
    }

    @ExceptionHandler(ArquivoInvalidoException.class)
    public ResponseEntity<ErroCustomizado> arquivoInvalido(ArquivoInvalidoException ex, HttpServletRequest req) {
        return erro(HttpStatus.BAD_REQUEST, "ARQUIVO_INVALIDO", ex.getMessage(), req);
    }

    @ExceptionHandler(LimiteExcedidoException.class)
    public ResponseEntity<ErroCustomizado> limiteExcedido(LimiteExcedidoException ex, HttpServletRequest req) {
        return erro(HttpStatus.TOO_MANY_REQUESTS, "LIMITE_EXCEDIDO", ex.getMessage(), req);
    }

    @ExceptionHandler(ServicoIndisponivelException.class)
    public ResponseEntity<ErroCustomizado> servicoIndisponivel(ServicoIndisponivelException ex, HttpServletRequest req) {
        logger.warn("Recurso indisponível em {}: {}", req.getRequestURI(), ex.getMessage());
        return erro(HttpStatus.SERVICE_UNAVAILABLE, "SERVICO_INDISPONIVEL", ex.getMessage(), req);
    }

    @ExceptionHandler(FalhaServicoExternoException.class)
    public ResponseEntity<ErroCustomizado> falhaServicoExterno(FalhaServicoExternoException ex, HttpServletRequest req) {
        logger.warn("Falha no serviço externo em {}: {}", req.getRequestURI(), ex.getMessage());
        return erro(HttpStatus.BAD_GATEWAY, "FALHA_SERVICO_EXTERNO", ex.getMessage(), req);
    }

    // ---------- Validação dos dados enviados ----------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroCustomizado> validacao(MethodArgumentNotValidException ex, HttpServletRequest req) {
        ErroValidacao corpo = validacao(req);
        for (FieldError campo : ex.getBindingResult().getFieldErrors()) {
            corpo.adicionar(campo.getField(), RotuloDeCampo.mensagem(campo.getField(), campo.getDefaultMessage()));
        }
        ex.getBindingResult().getGlobalErrors()
                .forEach(global -> corpo.adicionar(global.getObjectName(), global.getDefaultMessage()));
        return ResponseEntity.badRequest().body(corpo);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErroCustomizado> validacaoDeParametro(HandlerMethodValidationException ex, HttpServletRequest req) {
        ErroValidacao corpo = validacao(req);
        ex.getParameterValidationResults().forEach(resultado -> {
            String nome = resultado.getMethodParameter().getParameterName();
            for (MessageSourceResolvable erro : resultado.getResolvableErrors()) {
                corpo.adicionar(nome == null ? "" : nome, erro.getDefaultMessage());
            }
        });
        return ResponseEntity.badRequest().body(corpo);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErroCustomizado> violacao(ConstraintViolationException ex, HttpServletRequest req) {
        ErroValidacao corpo = validacao(req);
        ex.getConstraintViolations().forEach(violacao -> {
            String caminho = violacao.getPropertyPath().toString();
            corpo.adicionar(caminho, RotuloDeCampo.mensagem(caminho, violacao.getMessage()));
        });
        return ResponseEntity.badRequest().body(corpo);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroCustomizado> corpoIlegivel(HttpMessageNotReadableException ex, HttpServletRequest req) {
        logger.debug("Corpo da requisição ilegível em {}: {}", req.getRequestURI(), ex.getMessage());
        if (ex.getCause() instanceof MismatchedInputException formato && !formato.getPath().isEmpty()) {
            String caminho = caminho(formato);
            String mensagem = RotuloDeCampo.mensagem(caminho, mensagemDeFormato(formato.getTargetType()));
            ErroValidacao corpo = new ErroValidacao(400, "FORMATO_INVALIDO",
                    "Um dos valores enviados está em formato inválido.", req.getRequestURI());
            corpo.adicionar(caminho, mensagem);
            return ResponseEntity.badRequest().body(corpo);
        }
        return erro(HttpStatus.BAD_REQUEST, "CORPO_ILEGIVEL",
                "Não conseguimos ler os dados enviados. Recarregue a página e tente de novo.", req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroCustomizado> parametroInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        String nome = ex.getName().toLowerCase(Locale.ROOT);
        String mensagem = nome.endsWith("id")
                ? "O código do registro no endereço não é válido. Volte e abra o item pela lista."
                : "Um dos filtros do endereço tem um valor inválido.";
        return erro(HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO", mensagem, req);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroCustomizado> parametroAusente(MissingServletRequestParameterException ex, HttpServletRequest req) {
        return erro(HttpStatus.BAD_REQUEST, "PARAMETRO_AUSENTE",
                "Falta uma informação obrigatória para concluir a ação.", req);
    }

    // ---------- Arquivos ----------

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErroCustomizado> arquivoAusente(MissingServletRequestPartException ex, HttpServletRequest req) {
        return erro(HttpStatus.BAD_REQUEST, "ARQUIVO_AUSENTE", "Selecione um arquivo antes de enviar.", req);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErroCustomizado> arquivoGrande(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return erro(HttpStatus.CONTENT_TOO_LARGE, "ARQUIVO_GRANDE_DEMAIS",
                "O arquivo passou de 10 MB. Envie um arquivo menor ou divida o conteúdo.", req);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErroCustomizado> formatoNaoSuportado(HttpMediaTypeNotSupportedException ex, HttpServletRequest req) {
        return erro(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "FORMATO_NAO_SUPORTADO",
                "Este tipo de envio não é aceito aqui. Recarregue a página e tente de novo.", req);
    }

    // ---------- Rotas e acesso ----------

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroCustomizado> rotaInexistente(NoResourceFoundException ex, HttpServletRequest req) {
        return erro(HttpStatus.NOT_FOUND, "ENDERECO_NAO_ENCONTRADO",
                "Este endereço não existe. Confira o link ou volte para o início.", req);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroCustomizado> metodo(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        return erro(HttpStatus.METHOD_NOT_ALLOWED, "OPERACAO_NAO_PERMITIDA",
                "Esta operação não é permitida neste endereço.", req);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErroCustomizado> autenticacao(AuthenticationException ex, HttpServletRequest req) {
        return erro(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", new NaoAutenticadoException().getMessage(), req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroCustomizado> acessoNegado(AccessDeniedException ex, HttpServletRequest req) {
        return erro(HttpStatus.FORBIDDEN, "ACESSO_NEGADO", RespostaDeErroSeguranca.MENSAGEM_ACESSO_NEGADO, req);
    }

    // ---------- Banco e falhas inesperadas ----------

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroCustomizado> conflito(DataIntegrityViolationException ex, HttpServletRequest req) {
        logger.warn("Conflito ao gravar em {}: {}", req.getRequestURI(), ex.getMostSpecificCause().getMessage());
        String detalhe = String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
        if (detalhe.contains("email")) {
            return emailEmUso(new EmailEmUsoException(), req);
        }
        return erro(HttpStatus.CONFLICT, "CONFLITO_DE_DADOS",
                "Não foi possível salvar porque estes dados entram em conflito com outro registro. "
                        + "Recarregue a página e tente de novo.", req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroCustomizado> inesperado(Exception ex, HttpServletRequest req) {
        logger.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), ex);
        return erro(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO",
                "Algo deu errado do nosso lado. Tente de novo em instantes; se continuar, avise o Paulo.", req);
    }

    // ---------- Apoio ----------

    private ResponseEntity<ErroCustomizado> erro(HttpStatus status, String codigo, String mensagem, HttpServletRequest req) {
        return ResponseEntity.status(status).body(new ErroCustomizado(status.value(), codigo, mensagem, req.getRequestURI()));
    }

    private ErroValidacao validacao(HttpServletRequest req) {
        return new ErroValidacao(400, "DADOS_INVALIDOS",
                "Alguns campos precisam de ajuste. Confira os itens abaixo.", req.getRequestURI());
    }

    private String caminho(MismatchedInputException ex) {
        StringBuilder caminho = new StringBuilder();
        for (JacksonException.Reference referencia : ex.getPath()) {
            if (referencia.getPropertyName() != null) {
                if (!caminho.isEmpty()) {
                    caminho.append('.');
                }
                caminho.append(referencia.getPropertyName());
            } else if (referencia.getIndex() >= 0) {
                caminho.append('[').append(referencia.getIndex()).append(']');
            }
        }
        return caminho.toString();
    }

    private String mensagemDeFormato(Class<?> tipo) {
        if (tipo == null) {
            return "Valor em formato inválido.";
        }
        if (LocalDate.class.isAssignableFrom(tipo)) {
            return "Informe uma data válida.";
        }
        if (LocalTime.class.isAssignableFrom(tipo)) {
            return "Informe um horário válido, ex.: 07:30.";
        }
        if (Temporal.class.isAssignableFrom(tipo)) {
            return "Informe uma data e hora válidas.";
        }
        if (tipo == Integer.class || tipo == int.class || tipo == Long.class || tipo == long.class
                || tipo == BigInteger.class) {
            return "Use apenas números inteiros.";
        }
        if (Number.class.isAssignableFrom(tipo) || tipo == BigDecimal.class || tipo == double.class) {
            return "Use apenas números, com vírgula ou ponto para decimais.";
        }
        if (tipo == Boolean.class || tipo == boolean.class) {
            return "Escolha sim ou não.";
        }
        if (tipo.isEnum()) {
            return "Escolha uma das opções disponíveis.";
        }
        return "Valor em formato inválido.";
    }
}
