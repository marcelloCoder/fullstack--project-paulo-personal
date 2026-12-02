package com.pauloroberto.personal.service;

import com.pauloroberto.personal.dto.AlunoCadastroRequest;
import com.pauloroberto.personal.dto.ExercicioRequest;
import com.pauloroberto.personal.dto.FichaRequest;
import com.pauloroberto.personal.dto.ImportacaoItemRequest;
import com.pauloroberto.personal.dto.ImportacaoItemResponse;
import com.pauloroberto.personal.dto.TreinoRequest;
import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.exception.RecursoNaoEncontradoException;
import com.pauloroberto.personal.util.Medidas;
import com.pauloroberto.personal.util.Textos;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class ImportacaoAvaliador {

    private static final String SENHA_DE_VALIDACAO = "temporaria";
    private static final List<String> NOMES_DIAS = List.of(
            "domingo",
            "segunda-feira",
            "terça-feira",
            "quarta-feira",
            "quinta-feira",
            "sexta-feira",
            "sábado"
    );

    private final Validator validator;
    private final UsuarioRepository usuarioRepository;

    public ImportacaoAvaliador(Validator validator, UsuarioRepository usuarioRepository) {
        this.validator = validator;
        this.usuarioRepository = usuarioRepository;
    }

    public Avaliacao avaliar(List<ImportacaoItemRequest> brutos, Long alunoId) {
        List<ImportacaoItemRequest> itens = new ArrayList<>();
        if (brutos != null) {
            for (ImportacaoItemRequest bruto : brutos) {
                if (bruto != null) {
                    itens.add(normalizar(bruto));
                }
            }
        }
        if (alunoId != null) {
            return avaliarAlunoAberto(itens, alunoId);
        }
        return avaliarNovos(itens);
    }

    private Avaliacao avaliarNovos(List<ImportacaoItemRequest> itens) {
        Map<String, Integer> contagem = new HashMap<>();
        for (ImportacaoItemRequest item : itens) {
            if (item.email() != null) {
                contagem.merge(item.email(), 1, Integer::sum);
            }
        }
        Set<String> existentes = new HashSet<>();
        for (String email : contagem.keySet()) {
            if (usuarioRepository.findByEmailIgnoreCase(email).isPresent()) {
                existentes.add(email);
            }
        }
        List<ImportacaoItemResponse> respostas = new ArrayList<>();
        for (ImportacaoItemRequest item : itens) {
            List<String> erros = new ArrayList<>(validarAluno(item));
            if (item.email() != null && contagem.getOrDefault(item.email(), 0) > 1) {
                erros.add("E-mail repetido no arquivo.");
            }
            if (item.email() != null && existentes.contains(item.email())) {
                erros.add("Este e-mail já está em uso.");
            }
            erros.addAll(errosDasFichas(item.fichas()));
            respostas.add(resposta(item, erros));
        }
        return new Avaliacao(List.copyOf(respostas), List.of(), null, null, null);
    }

    private Avaliacao avaliarAlunoAberto(List<ImportacaoItemRequest> itens, Long alunoId) {
        Usuario aluno = usuarioRepository.findByIdAndPapel(alunoId, Papel.ALUNO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Não encontramos este aluno. Ele pode ter sido excluído; atualize a lista."));
        String emailAluno = aluno.getEmail().trim().toLowerCase(Locale.ROOT);
        List<String> citados = itens.stream()
                .map(ImportacaoItemRequest::email)
                .filter(email -> email != null && !email.equals(emailAluno))
                .distinct()
                .toList();
        List<FichaRequest> fichas = new ArrayList<>();
        for (ImportacaoItemRequest item : itens) {
            fichas.addAll(item.fichas());
        }
        if (!citados.isEmpty()) {
            String motivo = "O arquivo cita outro aluno (" + String.join(", ", citados) + "). Nada foi importado.";
            return new Avaliacao(
                    List.of(resposta(resumo(aluno, fichas, citados.getFirst()), List.of(motivo))),
                    List.of(),
                    aluno.getId(),
                    aluno.getNome(),
                    emailAluno
            );
        }
        List<String> erros = new ArrayList<>();
        if (fichas.isEmpty()) {
            erros.add("O arquivo não trouxe fichas nem treinos.");
        } else {
            erros.addAll(errosDasFichas(fichas));
        }
        ImportacaoItemRequest resumo = resumo(aluno, fichas, emailAluno);
        return new Avaliacao(
                List.of(resposta(resumo, erros)),
                erros.isEmpty() ? List.copyOf(fichas) : List.of(),
                aluno.getId(),
                aluno.getNome(),
                emailAluno
        );
    }

    private ImportacaoItemRequest resumo(Usuario aluno, List<FichaRequest> fichas, String emailExibido) {
        return new ImportacaoItemRequest(
                aluno.getNome(),
                emailExibido,
                aluno.getTelefone(),
                aluno.getIdade(),
                aluno.getProfissao(),
                aluno.getAlturaM(),
                aluno.getPesoKg(),
                aluno.getObjetivo(),
                aluno.getProblemasSaude(),
                aluno.getTempoTreino(),
                aluno.getLesao(),
                aluno.getMovimentosLimitados(),
                aluno.getObservacao(),
                fichas
        );
    }

    private ImportacaoItemResponse resposta(ImportacaoItemRequest item, List<String> erros) {
        List<String> unicos = erros.stream().distinct().toList();
        boolean aceito = unicos.isEmpty();
        return new ImportacaoItemResponse(
                aceito,
                aceito ? null : String.join(" ", unicos),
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

    private List<String> validarAluno(ImportacaoItemRequest item) {
        AlunoCadastroRequest pedido = new AlunoCadastroRequest(
                item.nome(),
                item.email(),
                SENHA_DE_VALIDACAO,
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
                item.observacao()
        );
        return validator.validate(pedido).stream().map(ConstraintViolation::getMessage).toList();
    }

    private List<String> errosDasFichas(List<FichaRequest> fichas) {
        List<String> erros = new ArrayList<>();
        for (int i = 0; i < fichas.size(); i++) {
            FichaRequest ficha = fichas.get(i);
            String prefixo = "Ficha " + (i + 1) + ": ";
            if (ficha == null) {
                erros.add(prefixo + "Informe os dados da ficha.");
                continue;
            }
            for (ConstraintViolation<FichaRequest> violacao : validator.validate(ficha)) {
                erros.add(prefixo + violacao.getMessage());
            }
            if (ficha.treinos() != null && ficha.treinos().isEmpty()) {
                erros.add(prefixo + "Informe os treinos.");
            }
            if (ficha.treinos() != null) {
                erros.addAll(validarTreinos(ficha.treinos(), prefixo));
            }
        }
        return erros;
    }

    private List<String> validarTreinos(List<TreinoRequest> treinos, String prefixo) {
        List<String> erros = new ArrayList<>();
        Set<Integer> usados = new HashSet<>();
        for (TreinoRequest treino : treinos) {
            if (treino == null) {
                continue;
            }
            if (treino.exercicios() != null && treino.exercicios().isEmpty()) {
                erros.add(prefixo + "Informe os exercícios do treino.");
            }
            List<Integer> dias = treino.diasSemana() == null ? List.of() : treino.diasSemana();
            for (Integer dia : dias) {
                if (dia == null || dia < 0 || dia > 6) {
                    continue;
                }
                if (!usados.add(dia)) {
                    erros.add(prefixo + "O dia " + NOMES_DIAS.get(dia) + " já está atribuído a outro treino.");
                }
            }
        }
        return erros;
    }

    private ImportacaoItemRequest normalizar(ImportacaoItemRequest item) {
        String email = Textos.limpar(item.email());
        if (email != null) {
            email = email.toLowerCase(Locale.ROOT);
        }
        List<FichaRequest> fichas = new ArrayList<>();
        if (item.fichas() != null) {
            for (FichaRequest ficha : item.fichas()) {
                if (ficha != null) {
                    fichas.add(normalizarFicha(ficha));
                }
            }
        }
        return new ImportacaoItemRequest(
                Textos.limpar(item.nome()),
                email,
                Textos.limpar(item.telefone()),
                item.idade(),
                Textos.limpar(item.profissao()),
                Medidas.normalizarAltura(item.alturaM()),
                Medidas.normalizarPeso(item.pesoKg()),
                Textos.limpar(item.objetivo()),
                Textos.limpar(item.problemasSaude()),
                Textos.limpar(item.tempoTreino()),
                Textos.limpar(item.lesao()),
                Textos.limpar(item.movimentosLimitados()),
                Textos.limpar(item.observacao()),
                List.copyOf(fichas)
        );
    }

    private FichaRequest normalizarFicha(FichaRequest ficha) {
        List<TreinoRequest> treinos = new ArrayList<>();
        if (ficha.treinos() != null) {
            for (TreinoRequest treino : ficha.treinos()) {
                if (treino != null) {
                    treinos.add(normalizarTreino(treino));
                }
            }
        }
        return new FichaRequest(
                Textos.limpar(ficha.titulo()),
                Textos.limpar(ficha.objetivo()),
                Textos.limpar(ficha.observacao()),
                ficha.inicio(),
                List.copyOf(treinos)
        );
    }

    private TreinoRequest normalizarTreino(TreinoRequest treino) {
        List<ExercicioRequest> exercicios = new ArrayList<>();
        if (treino.exercicios() != null) {
            for (ExercicioRequest exercicio : treino.exercicios()) {
                if (exercicio != null) {
                    exercicios.add(normalizarExercicio(exercicio));
                }
            }
        }
        List<Integer> dias = treino.diasSemana() == null ? List.of() : new ArrayList<>(treino.diasSemana());
        return new TreinoRequest(
                Textos.limpar(treino.nome()),
                Textos.limpar(treino.observacao()),
                dias,
                List.copyOf(exercicios)
        );
    }

    private ExercicioRequest normalizarExercicio(ExercicioRequest exercicio) {
        BigDecimal carga = exercicio.cargaKg();
        if (carga != null) {
            carga = carga.setScale(2, RoundingMode.HALF_UP);
        }
        return new ExercicioRequest(
                Textos.limpar(exercicio.nome()),
                exercicio.series(),
                exercicio.repeticoes(),
                carga,
                exercicio.descansoSegundos(),
                Textos.limpar(exercicio.observacao())
        );
    }
}

record Avaliacao(
        List<ImportacaoItemResponse> itens,
        List<com.pauloroberto.personal.dto.FichaRequest> fichasDoAlunoAberto,
        Long alunoAbertoId,
        String nomeAlunoAberto,
        String emailAlunoAberto
) {
}
