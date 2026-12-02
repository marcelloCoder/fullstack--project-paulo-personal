package com.pauloroberto.personal.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FichaRequestValidacaoTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private ExercicioRequest exercicio(String carga) {
        return new ExercicioRequest("Agachamento", 3, 10, new BigDecimal(carga), 60, null);
    }

    private TreinoRequest treino(List<ExercicioRequest> exercicios) {
        return new TreinoRequest("A", null, List.of(1), exercicios);
    }

    private FichaRequest ficha(List<TreinoRequest> treinos) {
        return new FichaRequest("Ficha", "Força", null, LocalDate.of(2026, 12, 1), treinos);
    }

    private List<String> erros(Object alvo) {
        return validator.validate(alvo).stream().map(ConstraintViolation::getMessage).toList();
    }

    @Test
    void fichaValidaPassa() {
        assertThat(erros(ficha(List.of(treino(List.of(exercicio("80"))))))).isEmpty();
    }

    @Test
    void recusaFichaSemTreinos() {
        assertThat(erros(ficha(List.of()))).contains("A ficha precisa ter de 1 a 7 treinos.");
    }

    @Test
    void recusaMaisDeSeteTreinos() {
        List<TreinoRequest> treinos = Collections.nCopies(8,
                new TreinoRequest("A", null, List.of(), List.of(exercicio("10"))));
        assertThat(erros(ficha(treinos))).contains("A ficha precisa ter de 1 a 7 treinos.");
    }

    @Test
    void recusaTreinoSemExercicioOuComExerciciosDemais() {
        assertThat(erros(ficha(List.of(treino(List.of())))))
                .contains("Cada treino precisa ter de 1 a 30 exercícios.");
        assertThat(erros(ficha(List.of(treino(Collections.nCopies(31, exercicio("10")))))))
                .contains("Cada treino precisa ter de 1 a 30 exercícios.");
    }

    @Test
    void recusaCargaAbsurda() {
        assertThat(erros(exercicio("1000000000000000"))).contains("A carga pode ser de no máximo 999,99 kg.");
        assertThat(erros(exercicio("999.99"))).isEmpty();
    }
}
