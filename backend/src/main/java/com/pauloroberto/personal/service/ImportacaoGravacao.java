package com.pauloroberto.personal.service;

import com.pauloroberto.personal.dto.AlunoCadastroRequest;
import com.pauloroberto.personal.dto.AlunoResponse;
import com.pauloroberto.personal.dto.FichaRequest;
import com.pauloroberto.personal.dto.ImportacaoItemResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
public class ImportacaoGravacao {

    private static final Logger logger = LoggerFactory.getLogger(ImportacaoGravacao.class);
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private final AlunoService alunoService;
    private final FichaService fichaService;
    private final SecureRandom aleatorio = new SecureRandom();

    public ImportacaoGravacao(AlunoService alunoService, FichaService fichaService) {
        this.alunoService = alunoService;
        this.fichaService = fichaService;
    }

    @Transactional
    public AlunoImportado gravarNovo(ImportacaoItemResponse item) {
        String senha = senhaTemporaria();
        AlunoResponse aluno = alunoService.cadastrar(new AlunoCadastroRequest(
                item.nome(),
                item.email(),
                senha,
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
        ));
        int fichas = gravarFichasDoAluno(aluno.id(), item.fichas());
        logger.info("Importação gravou o aluno {} com {} ficha(s)", aluno.id(), fichas);
        return new AlunoImportado(aluno, senha, fichas);
    }

    @Transactional
    public int gravarFichas(Long alunoId, List<FichaRequest> fichas) {
        int quantidade = gravarFichasDoAluno(alunoId, fichas);
        logger.info("Importação gravou {} ficha(s) no aluno {}", quantidade, alunoId);
        return quantidade;
    }

    private int gravarFichasDoAluno(Long alunoId, List<FichaRequest> fichas) {
        if (fichas == null || fichas.isEmpty()) {
            return 0;
        }
        for (FichaRequest ficha : fichas) {
            fichaService.criar(alunoId, ficha);
        }
        return fichas.size();
    }

    private String senhaTemporaria() {
        StringBuilder senha = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            senha.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
        }
        return senha.toString();
    }
}

record AlunoImportado(AlunoResponse aluno, String senhaTemporaria, int fichasCriadas) {
}
