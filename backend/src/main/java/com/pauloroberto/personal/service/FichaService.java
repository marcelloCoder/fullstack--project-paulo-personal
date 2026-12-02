package com.pauloroberto.personal.service;

import java.time.LocalDate;
import com.pauloroberto.personal.dto.ExercicioRequest;
import com.pauloroberto.personal.dto.ExercicioResponse;
import com.pauloroberto.personal.dto.FichaRequest;
import com.pauloroberto.personal.dto.FichaResponse;
import com.pauloroberto.personal.dto.TreinoRequest;
import com.pauloroberto.personal.dto.TreinoResponse;
import com.pauloroberto.personal.model.Exercicio;
import com.pauloroberto.personal.model.Ficha;
import com.pauloroberto.personal.model.Papel;
import com.pauloroberto.personal.model.Treino;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.repository.FichaRepository;
import com.pauloroberto.personal.repository.UsuarioRepository;
import com.pauloroberto.personal.service.exception.DadosInvalidosException;
import com.pauloroberto.personal.service.exception.RecursoNaoEncontradoException;
import com.pauloroberto.personal.service.exception.RegraNegocioException;
import com.pauloroberto.personal.util.DiasSemana;
import com.pauloroberto.personal.util.Textos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FichaService {

    private static final Logger logger = LoggerFactory.getLogger(FichaService.class);
    public static final int LIMITE_FICHAS_POR_ALUNO = 20;
    private static final String SEM_FICHA = "Você ainda não tem uma ficha ativa. Fale com o Paulo.";

    private final FichaRepository fichaRepository;
    private final UsuarioRepository usuarioRepository;

    public FichaService(FichaRepository fichaRepository, UsuarioRepository usuarioRepository) {
        this.fichaRepository = fichaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public FichaResponse buscarAtiva(Long alunoId) {
        return fichaRepository.findByAlunoIdAndAtivaTrue(alunoId)
                .map(this::mapear)
                .orElseThrow(() -> new RecursoNaoEncontradoException(SEM_FICHA));
    }

    @Transactional(readOnly = true)
    public List<FichaResponse> listarDoAluno(Long alunoId) {
        garantirAluno(alunoId);
        return fichaRepository.findByAlunoIdOrderByInicioDesc(alunoId).stream()
                .map(this::mapear)
                .toList();
    }

    @Transactional
    public FichaResponse criar(Long alunoId, FichaRequest request) {
        Usuario aluno = garantirAluno(alunoId);
        if (fichaRepository.countByAlunoId(alunoId) >= LIMITE_FICHAS_POR_ALUNO) {
            throw new RegraNegocioException("Este aluno já tem " + LIMITE_FICHAS_POR_ALUNO
                    + " fichas. Exclua uma ficha antiga antes de criar outra.");
        }
        Ficha ficha = new Ficha();
        ficha.setAluno(aluno);
        ficha.setAtiva(false);
        aplicar(ficha, request);
        if (!fichaRepository.existsByAlunoIdAndAtivaTrue(alunoId)) {
            ficha.setAtiva(true);
        }
        Ficha salva = fichaRepository.saveAndFlush(ficha);
        if (!aluno.isAtivo()) {
            aluno.setAtivo(true);
            logger.info("Aluno {} ativado após cadastro de ficha", alunoId);
        }
        logger.info("Ficha {} criada para o aluno {}", salva.getId(), alunoId);
        return mapear(salva);
    }

    @Transactional
    public FichaResponse atualizar(Long id, FichaRequest request) {
        Ficha ficha = carregar(id);
        aplicar(ficha, request);
        Ficha salva = fichaRepository.saveAndFlush(ficha);
        logger.info("Ficha {} atualizada", salva.getId());
        return mapear(salva);
    }

    @Transactional
    public FichaResponse ativar(Long id) {
        Ficha escolhida = carregar(id);
        List<Ficha> fichas = fichaRepository.findByAlunoIdOrderByInicioDesc(escolhida.getAluno().getId());
        fichas.forEach(ficha -> ficha.setAtiva(false));
        fichaRepository.flush();
        escolhida.setAtiva(true);
        logger.info("Ficha {} ativada para o aluno {}", escolhida.getId(), escolhida.getAluno().getId());
        return mapear(escolhida);
    }

    @Transactional
    public void excluir(Long id) {
        Ficha ficha = carregar(id);
        Usuario aluno = ficha.getAluno();
        Long alunoId = aluno.getId();
        boolean eraAtiva = ficha.isAtiva();
        fichaRepository.delete(ficha);
        fichaRepository.flush();
        if (eraAtiva) {
            List<Ficha> restantes = fichaRepository.findByAlunoIdOrderByInicioDesc(alunoId);
            if (!restantes.isEmpty()) {
                restantes.getFirst().setAtiva(true);
                logger.info("Ficha {} ativada após exclusão da ficha ativa do aluno {}", restantes.getFirst().getId(), alunoId);
            }
        }
        boolean temFicha = fichaRepository.existsByAlunoId(alunoId);
        if (aluno.isAtivo() != temFicha) {
            aluno.setAtivo(temFicha);
            logger.info("Aluno {} {} após exclusão de ficha", alunoId, temFicha ? "ativado" : "desativado");
        }
        logger.info("Ficha {} excluída do aluno {}", id, alunoId);
    }

    private Usuario garantirAluno(Long alunoId) {
        return usuarioRepository.findByIdAndPapel(alunoId, Papel.ALUNO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Não encontramos este aluno. Ele pode ter sido excluído; atualize a lista."));
    }

    private Ficha carregar(Long id) {
        return fichaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Não encontramos esta ficha. Ela pode ter sido removida; atualize a página."));
    }

    private void aplicar(Ficha ficha, FichaRequest request) {
        ficha.setTitulo(request.titulo().trim());
        ficha.setObjetivo(Textos.limpar(request.objetivo()));
        ficha.setObservacao(Textos.limpar(request.observacao()));
        validarInicio(request.inicio());
        ficha.setInicio(request.inicio());
        ficha.limparTreinos();
        List<TreinoRequest> treinos = request.treinos();
        validarDiasUnicos(treinos);
        for (int i = 0; i < treinos.size(); i++) {
            TreinoRequest treinoRequest = treinos.get(i);
            Treino treino = new Treino();
            treino.setNome(treinoRequest.nome().trim());
            treino.setOrdem(i);
            treino.setObservacao(Textos.limpar(treinoRequest.observacao()));
            treino.setDiasSemana(normalizarDias(treinoRequest.diasSemana()));
            List<ExercicioRequest> exercicios = treinoRequest.exercicios();
            for (int j = 0; j < exercicios.size(); j++) {
                ExercicioRequest exercicioRequest = exercicios.get(j);
                Exercicio exercicio = new Exercicio();
                exercicio.setOrdem(j);
                exercicio.setNome(exercicioRequest.nome().trim());
                exercicio.setSeries(exercicioRequest.series());
                exercicio.setRepeticoes(exercicioRequest.repeticoes());
                exercicio.setCargaKg(normalizarCargaKg(exercicioRequest.cargaKg()));
                exercicio.setDescansoSegundos(exercicioRequest.descansoSegundos());
                exercicio.setObservacao(Textos.limpar(exercicioRequest.observacao()));
                treino.adicionarExercicio(exercicio);
            }
            ficha.adicionarTreino(treino);
        }
    }

    private void validarInicio(LocalDate inicio) {
        LocalDate hoje = LocalDate.now();
        if (inicio.isBefore(hoje.minusYears(10)) || inicio.isAfter(hoje.plusYears(1))) {
            throw new RegraNegocioException("A data de início precisa estar entre 10 anos atrás e 1 ano à frente.");
        }
    }

    private void validarDiasUnicos(List<TreinoRequest> treinos) {
        Set<Integer> usados = new HashSet<>();
        for (TreinoRequest treino : treinos) {
            List<Integer> dias = treino.diasSemana() == null ? List.of() : treino.diasSemana();
            for (Integer dia : dias) {
                if (dia == null || dia < 0 || dia > 6) {
                    throw new DadosInvalidosException("Dia da semana inválido.");
                }
                if (!usados.add(dia)) {
                    throw new RegraNegocioException("O dia " + DiasSemana.nome(dia) + " já está atribuído a outro treino."
                    );
                }
            }
        }
    }

    private Set<Integer> normalizarDias(List<Integer> dias) {
        if (dias == null || dias.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return dias.stream().sorted().collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private BigDecimal normalizarCargaKg(BigDecimal cargaKg) {
        if (cargaKg == null) {
            throw new DadosInvalidosException("Informe a carga em kg.");
        }
        if (cargaKg.compareTo(BigDecimal.ZERO) < 0) {
            throw new DadosInvalidosException("A carga em kg não pode ser negativa.");
        }
        return cargaKg.setScale(2, RoundingMode.HALF_UP);
    }

    private FichaResponse mapear(Ficha ficha) {
        List<TreinoResponse> treinos = ficha.getTreinos().stream()
                .map(treino -> new TreinoResponse(
                        treino.getId(),
                        treino.getNome(),
                        treino.getOrdem(),
                        treino.getObservacao(),
                        treino.getDiasSemana().stream().sorted().toList(),
                        treino.getExercicios().stream()
                                .map(exercicio -> new ExercicioResponse(
                                        exercicio.getId(),
                                        exercicio.getOrdem(),
                                        exercicio.getNome(),
                                        exercicio.getSeries(),
                                        exercicio.getRepeticoes(),
                                        exercicio.getCargaKg(),
                                        exercicio.getDescansoSegundos(),
                                        exercicio.getObservacao()
                                ))
                                .toList()
                ))
                .toList();
        return new FichaResponse(
                ficha.getId(),
                ficha.getAluno().getId(),
                ficha.getTitulo(),
                ficha.getObjetivo(),
                ficha.getObservacao(),
                ficha.getInicio(),
                ficha.isAtiva(),
                treinos
        );
    }
}
