package com.pauloroberto.personal.controller.handler;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RotuloDeCampoTest {

    @Test
    void campoSimplesNaoGanhaPrefixo() {
        assertThat(RotuloDeCampo.mensagem("email", "Informe o e-mail.")).isEqualTo("Informe o e-mail.");
    }

    @Test
    void camposAninhadosViramContextoLegivel() {
        assertThat(RotuloDeCampo.mensagem("treinos[1].exercicios[2].cargaKg", "Informe a carga."))
                .isEqualTo("Treino 2, exercício 3: Informe a carga.");
        assertThat(RotuloDeCampo.mensagem("itens[0].fichas[1].titulo", "Informe o título."))
                .isEqualTo("Aluno 1, ficha 2: Informe o título.");
        assertThat(RotuloDeCampo.mensagem("horarios[4].horario", "Horário inválido."))
                .isEqualTo("Horário 5: Horário inválido.");
    }

    @Test
    void listaDesconhecidaViraItem() {
        assertThat(RotuloDeCampo.contexto("outros[0].x")).isEqualTo("Item 1");
    }
}
