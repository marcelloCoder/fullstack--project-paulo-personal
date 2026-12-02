package com.pauloroberto.personal.custom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Erro de validação: além da mensagem geral, lista o problema de cada campo. */
public class ErroValidacao extends ErroCustomizado {

    private final List<CampoMensagem> campos = new ArrayList<>();

    public ErroValidacao(int status, String codigo, String mensagem, String caminho) {
        super(status, codigo, mensagem, caminho);
    }

    public void adicionar(String campo, String mensagem) {
        boolean repetido = campos.stream()
                .anyMatch(item -> item.campo().equals(campo) && item.mensagem().equals(mensagem));
        if (!repetido) {
            campos.add(new CampoMensagem(campo, mensagem));
        }
    }

    public List<CampoMensagem> getCampos() {
        return Collections.unmodifiableList(campos);
    }

    @Override
    public List<String> getErros() {
        return campos.stream().map(CampoMensagem::mensagem).distinct().toList();
    }
}
