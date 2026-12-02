package com.pauloroberto.personal.service;

import com.pauloroberto.personal.dto.ExercicioRequest;
import com.pauloroberto.personal.dto.FichaRequest;
import com.pauloroberto.personal.dto.ImportacaoItemRequest;
import com.pauloroberto.personal.dto.TreinoRequest;
import com.pauloroberto.personal.exception.RegraNegocioException;
import com.pauloroberto.personal.util.Medidas;
import com.pauloroberto.personal.util.Textos;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class ImportacaoInterpretador {

    private static final int LIMITE_ALUNOS = 100;
    private static final DateTimeFormatter DATA_BARRA = DateTimeFormatter.ofPattern("d/M/uuuu");
    private static final DateTimeFormatter DATA_TRACO = DateTimeFormatter.ofPattern("d-M-uuuu");

    private final JsonMapper jsonMapper;

    public ImportacaoInterpretador(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public List<ImportacaoItemRequest> interpretar(String json) {
        String limpo = limparCerca(json);
        JsonNode raiz;
        try {
            raiz = jsonMapper.readTree(limpo);
        } catch (JacksonException ex) {
            throw naoConseguiu();
        }
        JsonNode alunos = alunos(raiz);
        if (alunos == null) {
            throw naoConseguiu();
        }
        List<ImportacaoItemRequest> itens = new ArrayList<>();
        for (JsonNode no : alunos) {
            ImportacaoItemRequest item = aluno(no);
            if (!vazio(item)) {
                itens.add(item);
            }
        }
        if (itens.isEmpty()) {
            throw new RegraNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "Não encontrei alunos, fichas ou treinos neste arquivo."
            );
        }
        if (itens.size() > LIMITE_ALUNOS) {
            throw new RegraNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "O arquivo tem alunos demais. Divida em arquivos menores."
            );
        }
        return List.copyOf(itens);
    }

    private JsonNode alunos(JsonNode raiz) {
        if (raiz == null || raiz.isNull()) {
            return null;
        }
        if (raiz.isArray()) {
            return raiz;
        }
        if (raiz.path("alunos").isArray()) {
            return raiz.path("alunos");
        }
        if (raiz.has("nome") || raiz.has("email") || raiz.has("fichas")) {
            ArrayNode unico = jsonMapper.createArrayNode();
            unico.add(raiz);
            return unico;
        }
        return null;
    }

    private ImportacaoItemRequest aluno(JsonNode no) {
        List<FichaRequest> fichas = new ArrayList<>();
        JsonNode nosFichas = no.get("fichas");
        if (nosFichas != null && nosFichas.isArray()) {
            for (JsonNode noFicha : nosFichas) {
                FichaRequest ficha = ficha(noFicha);
                if (!fichaVazia(ficha)) {
                    fichas.add(ficha);
                }
            }
        }
        return new ImportacaoItemRequest(
                Textos.limpar(texto(no, "nome")),
                Textos.limpar(texto(no, "email")),
                Textos.limpar(texto(no, "telefone")),
                inteiro(no, "idade"),
                Textos.limpar(texto(no, "profissao")),
                Medidas.normalizarAltura(altura(no)),
                Medidas.normalizarPeso(numero(no, "pesoKg")),
                Textos.limpar(texto(no, "objetivo")),
                Textos.limpar(texto(no, "problemasSaude")),
                Textos.limpar(texto(no, "tempoTreino")),
                Textos.limpar(texto(no, "lesao")),
                Textos.limpar(texto(no, "movimentosLimitados")),
                Textos.limpar(texto(no, "observacao")),
                List.copyOf(fichas)
        );
    }

    private FichaRequest ficha(JsonNode no) {
        List<TreinoRequest> treinos = new ArrayList<>();
        JsonNode nosTreinos = no.get("treinos");
        if (nosTreinos != null && nosTreinos.isArray()) {
            for (JsonNode noTreino : nosTreinos) {
                TreinoRequest treino = treino(noTreino);
                if (!treinoVazio(treino)) {
                    treinos.add(treino);
                }
            }
        }
        return new FichaRequest(
                Textos.limpar(texto(no, "titulo")),
                Textos.limpar(texto(no, "objetivo")),
                Textos.limpar(texto(no, "observacao")),
                data(no),
                List.copyOf(treinos)
        );
    }

    private TreinoRequest treino(JsonNode no) {
        List<ExercicioRequest> exercicios = new ArrayList<>();
        JsonNode nosExercicios = no.get("exercicios");
        if (nosExercicios != null && nosExercicios.isArray()) {
            for (JsonNode noExercicio : nosExercicios) {
                ExercicioRequest exercicio = exercicio(noExercicio);
                if (!exercicioVazio(exercicio)) {
                    exercicios.add(exercicio);
                }
            }
        }
        return new TreinoRequest(
                Textos.limpar(texto(no, "nome")),
                Textos.limpar(texto(no, "observacao")),
                dias(no),
                List.copyOf(exercicios)
        );
    }

    private ExercicioRequest exercicio(JsonNode no) {
        BigDecimal carga = numero(no, "cargaKg");
        if (carga != null) {
            carga = carga.setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return new ExercicioRequest(
                Textos.limpar(texto(no, "nome")),
                inteiro(no, "series"),
                inteiro(no, "repeticoes"),
                carga,
                inteiro(no, "descansoSegundos"),
                Textos.limpar(texto(no, "observacao"))
        );
    }

    private List<Integer> dias(JsonNode no) {
        JsonNode valor = no.get("diasSemana");
        if (valor == null || valor.isNull()) {
            return List.of();
        }
        if (!valor.isArray()) {
            Integer dia = dia(valor);
            return List.of(dia == null ? -1 : dia);
        }
        List<Integer> dias = new ArrayList<>();
        for (JsonNode item : valor) {
            Integer dia = dia(item);
            dias.add(dia == null ? -1 : dia);
        }
        return List.copyOf(dias);
    }

    private Integer dia(JsonNode item) {
        if (item == null || item.isNull()) {
            return null;
        }
        if (item.isNumber()) {
            return inteiroExato(item.decimalValue());
        }
        if (item.isTextual()) {
            return diaDeTexto(item.asText());
        }
        return null;
    }

    private Integer diaDeTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String normal = texto.trim().toLowerCase(Locale.ROOT)
                .replace("á", "a")
                .replace("ã", "a")
                .replace("â", "a")
                .replace("é", "e")
                .replace("ê", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ô", "o")
                .replace("ú", "u")
                .replace("-feira", "");
        return switch (normal) {
            case "0", "dom", "domingo" -> 0;
            case "1", "seg", "segunda" -> 1;
            case "2", "ter", "terca" -> 2;
            case "3", "qua", "quarta" -> 3;
            case "4", "qui", "quinta" -> 4;
            case "5", "sex", "sexta" -> 5;
            case "6", "sab", "sabado" -> 6;
            default -> null;
        };
    }

    private LocalDate data(JsonNode no) {
        String valor = texto(no, "inicio");
        if (valor == null) {
            return null;
        }
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ignorado) {
            try {
                return LocalDate.parse(valor, DATA_BARRA);
            } catch (DateTimeParseException ignoradoDeNovo) {
                try {
                    return LocalDate.parse(valor, DATA_TRACO);
                } catch (DateTimeParseException ex) {
                    return null;
                }
            }
        }
    }

    private BigDecimal altura(JsonNode no) {
        BigDecimal valor = numero(no, "alturaM");
        if (valor == null) {
            return null;
        }
        if (valor.compareTo(new BigDecimal("3")) > 0 && valor.compareTo(new BigDecimal("250")) <= 0) {
            valor = valor.movePointLeft(2);
        }
        return valor;
    }

    private String texto(JsonNode no, String campo) {
        if (no == null || no.isNull()) {
            return null;
        }
        JsonNode valor = no.get(campo);
        if (valor == null || valor.isNull() || !valor.isValueNode()) {
            return null;
        }
        String texto = valor.asText().trim();
        if (texto.isEmpty() || "null".equalsIgnoreCase(texto)) {
            return null;
        }
        return texto;
    }

    private BigDecimal numero(JsonNode no, String campo) {
        if (no == null || no.isNull()) {
            return null;
        }
        JsonNode valor = no.get(campo);
        if (valor == null || valor.isNull()) {
            return null;
        }
        if (valor.isNumber()) {
            return valor.decimalValue();
        }
        if (!valor.isTextual()) {
            return null;
        }
        String texto = valor.asText().trim().replace(" ", "").replace(',', '.');
        if (texto.isEmpty() || "null".equalsIgnoreCase(texto)) {
            return null;
        }
        try {
            return new BigDecimal(texto);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer inteiro(JsonNode no, String campo) {
        return inteiroExato(numero(no, campo));
    }

    private Integer inteiroExato(BigDecimal numero) {
        if (numero == null) {
            return null;
        }
        if (numero.stripTrailingZeros().scale() > 0) {
            return null;
        }
        try {
            return numero.intValueExact();
        } catch (ArithmeticException ex) {
            return null;
        }
    }

    private boolean vazio(ImportacaoItemRequest item) {
        return item.nome() == null
                && item.email() == null
                && item.telefone() == null
                && item.idade() == null
                && item.profissao() == null
                && item.alturaM() == null
                && item.pesoKg() == null
                && item.objetivo() == null
                && item.problemasSaude() == null
                && item.tempoTreino() == null
                && item.lesao() == null
                && item.movimentosLimitados() == null
                && item.observacao() == null
                && item.fichas().isEmpty();
    }

    private boolean fichaVazia(FichaRequest ficha) {
        return ficha.titulo() == null
                && ficha.objetivo() == null
                && ficha.observacao() == null
                && ficha.inicio() == null
                && ficha.treinos().isEmpty();
    }

    private boolean treinoVazio(TreinoRequest treino) {
        return treino.nome() == null
                && treino.observacao() == null
                && treino.diasSemana().isEmpty()
                && treino.exercicios().isEmpty();
    }

    private boolean exercicioVazio(ExercicioRequest exercicio) {
        return exercicio.nome() == null
                && exercicio.series() == null
                && exercicio.repeticoes() == null
                && exercicio.cargaKg() == null
                && exercicio.descansoSegundos() == null
                && exercicio.observacao() == null;
    }

    private String limparCerca(String json) {
        if (json == null) {
            throw naoConseguiu();
        }
        String limpo = json.trim();
        if (limpo.startsWith("```")) {
            int inicio = limpo.indexOf('\n');
            int fim = limpo.lastIndexOf("```");
            if (inicio >= 0 && fim > inicio) {
                limpo = limpo.substring(inicio + 1, fim).trim();
            }
        }
        return limpo;
    }

    private RegraNegocioException naoConseguiu() {
        return new RegraNegocioException(
                HttpStatus.BAD_REQUEST,
                "Não consegui ler os dados deste arquivo. Tente outro arquivo ou um texto mais claro."
        );
    }
}
