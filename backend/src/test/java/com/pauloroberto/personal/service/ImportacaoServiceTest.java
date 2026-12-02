package com.pauloroberto.personal.service;

import com.pauloroberto.personal.client.GeminiClient;
import com.pauloroberto.personal.dto.AlunoCadastroRequest;
import com.pauloroberto.personal.dto.AlunoResponse;
import com.pauloroberto.personal.dto.FichaResponse;
import com.pauloroberto.personal.dto.ImportacaoConfirmacaoRequest;
import com.pauloroberto.personal.dto.ImportacaoItemRequest;
import com.pauloroberto.personal.dto.ImportacaoItemResponse;
import com.pauloroberto.personal.dto.ImportacaoPreviaResponse;
import com.pauloroberto.personal.dto.ImportacaoResultadoResponse;
import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.exception.ArquivoInvalidoException;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportacaoServiceTest {

    private static final byte[] CSV = "aluno,Bia\n".getBytes(StandardCharsets.UTF_8);

    @Mock
    private GeminiClient geminiClient;

    @Mock
    private AssistenteRateLimiter limitador;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AlunoService alunoService;

    @Mock
    private FichaService fichaService;

    private ImportacaoService service;

    @BeforeEach
    void preparar() {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        service = new ImportacaoService(
                new LeitorDocumento(),
                geminiClient,
                limitador,
                new ImportacaoInterpretador(jsonMapper),
                new ImportacaoAvaliador(validator, usuarioRepository),
                new ImportacaoGravacao(alunoService, fichaService)
        );
    }

    @Test
    void arquivoValidoCriaAlunoEFicha() {
        when(geminiClient.lerDocumento(anyString(), anyString(), isNull(), isNull())).thenReturn(json("Bia", "bia@teste.local", 3));
        when(usuarioRepository.findByEmailIgnoreCase("bia@teste.local")).thenReturn(Optional.empty());
        when(alunoService.cadastrar(any())).thenAnswer(invocacao -> resposta(invocacao.getArgument(0)));
        when(fichaService.criar(eq(9L), any())).thenReturn(ficha(9L));

        ImportacaoPreviaResponse previa = service.previa(1L, "alunos.csv", CSV, null);

        assertThat(previa.itens()).hasSize(1);
        assertThat(previa.itens().getFirst().aceito()).isTrue();

        ImportacaoResultadoResponse resultado = service.confirmar(
                new ImportacaoConfirmacaoRequest(null, List.of(pedido(previa.itens().getFirst())))
        );

        assertThat(resultado.itens()).hasSize(1);
        assertThat(resultado.itens().getFirst().gravado()).isTrue();
        assertThat(resultado.itens().getFirst().alunoId()).isEqualTo(9L);
        assertThat(resultado.itens().getFirst().fichasCriadas()).isEqualTo(1);
        ArgumentCaptor<AlunoCadastroRequest> captor = ArgumentCaptor.forClass(AlunoCadastroRequest.class);
        verify(alunoService).cadastrar(captor.capture());
        assertThat(captor.getValue().email()).isEqualTo("bia@teste.local");
        assertThat(captor.getValue().senha()).hasSize(12);
        assertThat(resultado.itens().getFirst().senhaTemporaria()).isEqualTo(captor.getValue().senha());
        verify(fichaService).criar(eq(9L), any());
        verify(limitador).verificar(eq(1L), anyString());
    }

    @Test
    void emailExistenteNaoGravaEsseAluno() {
        when(geminiClient.lerDocumento(anyString(), anyString(), isNull(), isNull()))
                .thenReturn(jsonDuplo());
        when(usuarioRepository.findByEmailIgnoreCase("ana@teste.local")).thenReturn(Optional.of(new Usuario()));
        when(usuarioRepository.findByEmailIgnoreCase("bia@teste.local")).thenReturn(Optional.empty());
        when(alunoService.cadastrar(any())).thenAnswer(invocacao -> resposta(invocacao.getArgument(0)));
        when(fichaService.criar(eq(9L), any())).thenReturn(ficha(9L));

        ImportacaoPreviaResponse previa = service.previa(1L, "alunos.csv", CSV, null);
        ImportacaoResultadoResponse resultado = service.confirmar(new ImportacaoConfirmacaoRequest(
                null,
                previa.itens().stream().map(this::pedido).toList()
        ));

        assertThat(resultado.itens()).hasSize(2);
        assertThat(resultado.itens().getFirst().gravado()).isFalse();
        assertThat(resultado.itens().getFirst().motivo()).contains("já está em uso");
        assertThat(resultado.itens().get(1).gravado()).isTrue();
        assertThat(resultado.itens().get(1).email()).isEqualTo("bia@teste.local");
        verify(alunoService, times(1)).cadastrar(any());
        verify(fichaService, times(1)).criar(anyLong(), any());
    }

    @Test
    void fichaInvalidaRecusaOAlunoInteiro() {
        when(geminiClient.lerDocumento(anyString(), anyString(), isNull(), isNull()))
                .thenReturn(json("Bia", "bia@teste.local", 0));
        when(usuarioRepository.findByEmailIgnoreCase("bia@teste.local")).thenReturn(Optional.empty());

        ImportacaoPreviaResponse previa = service.previa(1L, "alunos.csv", CSV, null);

        assertThat(previa.itens().getFirst().aceito()).isFalse();
        assertThat(previa.itens().getFirst().motivo()).contains("séries");

        ImportacaoResultadoResponse resultado = service.confirmar(
                new ImportacaoConfirmacaoRequest(null, List.of(pedido(previa.itens().getFirst())))
        );

        assertThat(resultado.itens().getFirst().gravado()).isFalse();
        verify(alunoService, never()).cadastrar(any());
        verify(fichaService, never()).criar(anyLong(), any());
    }

    @Test
    void emailDeOutraPessoaNaTelaDoAlunoRecusaTudo() {
        when(usuarioRepository.findByIdAndPapel(2L, Papel.ALUNO)).thenReturn(Optional.of(aluno(2L, "Ana", "ana@teste.local")));
        when(geminiClient.lerDocumento(anyString(), anyString(), isNull(), isNull()))
                .thenReturn(json("Bia", "bia@teste.local", 3));

        ImportacaoPreviaResponse previa = service.previa(1L, "ficha.csv", CSV, 2L);

        assertThat(previa.itens()).allMatch(item -> !item.aceito());
        assertThat(previa.itens().getFirst().motivo()).contains("outro aluno");

        ImportacaoResultadoResponse resultado = service.confirmar(
                new ImportacaoConfirmacaoRequest(2L, List.of(pedido(previa.itens().getFirst())))
        );

        assertThat(resultado.itens()).allMatch(item -> !item.gravado());
        verify(alunoService, never()).cadastrar(any());
        verify(alunoService, never()).atualizar(any(), any());
        verify(fichaService, never()).criar(anyLong(), any());
    }

    @Test
    void emailIgualNaTelaDoAlunoSoCriaFicha() {
        when(usuarioRepository.findByIdAndPapel(2L, Papel.ALUNO)).thenReturn(Optional.of(aluno(2L, "Ana", "ana@teste.local")));
        when(geminiClient.lerDocumento(anyString(), anyString(), isNull(), isNull()))
                .thenReturn(json("Ana", "ana@teste.local", 3));
        when(fichaService.criar(eq(2L), any())).thenReturn(ficha(2L));

        ImportacaoPreviaResponse previa = service.previa(1L, "ficha.csv", CSV, 2L);

        assertThat(previa.itens().getFirst().aceito()).isTrue();

        ImportacaoResultadoResponse resultado = service.confirmar(
                new ImportacaoConfirmacaoRequest(2L, List.of(pedido(previa.itens().getFirst())))
        );

        assertThat(resultado.itens().getFirst().gravado()).isTrue();
        assertThat(resultado.itens().getFirst().senhaTemporaria()).isNull();
        assertThat(resultado.itens().getFirst().fichasCriadas()).isEqualTo(1);
        assertThat(resultado.itens().getFirst().alunoId()).isEqualTo(2L);
        verify(fichaService).criar(eq(2L), any());
        verify(alunoService, never()).cadastrar(any());
        verify(alunoService, never()).atualizar(any(), any());
    }

    @Test
    void arquivoSemEmailNaTelaDoAlunoSoCriaFicha() {
        when(usuarioRepository.findByIdAndPapel(2L, Papel.ALUNO)).thenReturn(Optional.of(aluno(2L, "Ana", "ana@teste.local")));
        when(geminiClient.lerDocumento(anyString(), anyString(), isNull(), isNull()))
                .thenReturn(json("Ana", null, 3));
        when(fichaService.criar(eq(2L), any())).thenReturn(ficha(2L));

        ImportacaoResultadoResponse resultado = service.confirmar(new ImportacaoConfirmacaoRequest(
                2L,
                List.of(pedido(service.previa(1L, "ficha.csv", CSV, 2L).itens().getFirst()))
        ));

        assertThat(resultado.itens().getFirst().gravado()).isTrue();
        assertThat(resultado.itens().getFirst().fichasCriadas()).isEqualTo(1);
        verify(alunoService, never()).cadastrar(any());
        verify(alunoService, never()).atualizar(any(), any());
    }

    @Test
    void rejeitaArquivoDeTipoNaoPermitidoAntesDeChamarOAssistente() {
        assertThatThrownBy(() -> service.previa(1L, "virus.exe", new byte[]{1, 2, 3, 4}, null))
                .isInstanceOf(ArquivoInvalidoException.class);
        verify(geminiClient, never()).lerDocumento(anyString(), any(), any(), any());
        verify(limitador, never()).verificar(anyLong(), anyString());
    }

    private ImportacaoItemRequest pedido(ImportacaoItemResponse item) {
        return new ImportacaoItemRequest(
                item.nome(),
                item.email(),
                item.telefone(),
                item.idade(),
                item.profissao(),
                item.alturaM(),
                item.pesoKg(),
                item.objetivo(),
                item.problemasSaude(),
                item.tempoTreino(),
                item.lesao(),
                item.movimentosLimitados(),
                item.observacao(),
                item.fichas()
        );
    }

    private AlunoResponse resposta(AlunoCadastroRequest pedido) {
        return new AlunoResponse(
                9L,
                pedido.nome(),
                pedido.email().trim().toLowerCase(Locale.ROOT),
                pedido.telefone(),
                false,
                pedido.objetivo(),
                pedido.problemasSaude(),
                pedido.tempoTreino(),
                pedido.lesao(),
                pedido.movimentosLimitados(),
                pedido.observacao(),
                pedido.idade(),
                pedido.profissao(),
                pedido.alturaM(),
                pedido.pesoKg(),
                Instant.now()
        );
    }

    private FichaResponse ficha(Long alunoId) {
        return new FichaResponse(
                20L,
                alunoId,
                "Hipertrofia",
                "Ganho",
                null,
                LocalDate.parse("2026-11-30"),
                true,
                List.of()
        );
    }

    private Usuario aluno(Long id, String nome, String email) {
        Usuario aluno = new Usuario();
        aluno.setId(id);
        aluno.setNome(nome);
        aluno.setEmail(email);
        aluno.setPapel(Papel.ALUNO);
        aluno.setAtivo(true);
        return aluno;
    }

    private String json(String nome, String email, int series) {
        String emailJson = email == null ? "null" : "\"" + email + "\"";
        return """
                {"alunos":[{"nome":"%s","email":%s,"telefone":"35999999999","idade":32,"profissao":"Enfermeira","alturaM":1.68,"pesoKg":65.5,"objetivo":"Condicionamento","observacao":null,"fichas":[{"titulo":"Hipertrofia","objetivo":"Ganho","observacao":null,"inicio":"2026-11-30","treinos":[{"nome":"Treino A","observacao":null,"diasSemana":[1],"exercicios":[{"nome":"Supino","series":%d,"repeticoes":10,"cargaKg":20,"descansoSegundos":60,"observacao":null}]}]}]}]}
                """.formatted(nome, emailJson, series);
    }

    private String jsonDuplo() {
        return """
                {"alunos":[
                  {"nome":"Ana","email":"ana@teste.local","telefone":"35988888888","idade":30,"profissao":"Professora","alturaM":1.65,"pesoKg":60.0,"objetivo":"Força","observacao":null,"fichas":[{"titulo":"Força","objetivo":null,"observacao":null,"inicio":"2026-11-30","treinos":[{"nome":"A","observacao":null,"diasSemana":[1],"exercicios":[{"nome":"Agachamento","series":3,"repeticoes":8,"cargaKg":40,"descansoSegundos":90,"observacao":null}]}]}]},
                  {"nome":"Bia","email":"bia@teste.local","telefone":"35999999999","idade":32,"profissao":"Enfermeira","alturaM":1.68,"pesoKg":65.5,"objetivo":"Condicionamento","observacao":null,"fichas":[{"titulo":"Hipertrofia","objetivo":"Ganho","observacao":null,"inicio":"2026-11-30","treinos":[{"nome":"Treino A","observacao":null,"diasSemana":[1],"exercicios":[{"nome":"Supino","series":3,"repeticoes":10,"cargaKg":20,"descansoSegundos":60,"observacao":null}]}]}]}
                ]}
                """;
    }
}
