package com.pauloroberto.personal.controller.handler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduz o caminho técnico de um campo ({@code treinos[0].exercicios[1].nome}) em um contexto
 * que o usuário entende ("Treino 1, exercício 2"). Campos simples não ganham prefixo, porque a
 * própria mensagem do DTO já diz qual é o campo ("Informe o nome.").
 */
final class RotuloDeCampo {

    private static final Pattern ITEM_DE_LISTA = Pattern.compile("([A-Za-z]+)\\[(\\d+)]");

    private static final Map<String, String> NOMES = Map.of(
            "itens", "Aluno",
            "fichas", "Ficha",
            "treinos", "Treino",
            "exercicios", "Exercício",
            "horarios", "Horário",
            "diasSemana", "Dia",
            "historico", "Mensagem"
    );

    private RotuloDeCampo() {
    }

    /** Monta a mensagem final: "Treino 1, exercício 2: Informe o nome do exercício." */
    static String mensagem(String caminho, String mensagem) {
        String contexto = contexto(caminho);
        return contexto.isEmpty() ? mensagem : contexto + ": " + mensagem;
    }

    static String contexto(String caminho) {
        if (caminho == null || caminho.isBlank()) {
            return "";
        }
        List<String> partes = new ArrayList<>();
        Matcher matcher = ITEM_DE_LISTA.matcher(caminho);
        while (matcher.find()) {
            String nome = NOMES.getOrDefault(matcher.group(1), "Item");
            int posicao = Integer.parseInt(matcher.group(2)) + 1;
            String parte = nome + " " + posicao;
            partes.add(partes.isEmpty() ? parte : parte.toLowerCase());
        }
        return String.join(", ", partes);
    }
}
