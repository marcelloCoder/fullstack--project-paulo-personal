package com.pauloroberto.personal.custom;

/**
 * Erro de um campo específico do formulário.
 *
 * @param campo    caminho do campo no corpo enviado (ex.: {@code treinos[0].exercicios[1].nome}),
 *                 para o frontend saber qual input destacar. Não é para exibir ao usuário.
 * @param mensagem texto pronto para o usuário, já com o contexto (ex.: "Treino 1, exercício 2: Informe o nome.").
 */
public record CampoMensagem(String campo, String mensagem) {
}
