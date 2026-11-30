package com.pauloroberto.personal.importacao;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LeitorDocumentoTest {

    private final LeitorDocumento leitor = new LeitorDocumento();

    @Test
    void lePdfPelaAssinatura() {
        LeitorDocumento.Conteudo conteudo = leitor.ler("ficha.pdf", "%PDF-1.4\n".getBytes(StandardCharsets.UTF_8));

        assertThat(conteudo.texto()).isNull();
        assertThat(conteudo.mimeType()).isEqualTo("application/pdf");
        assertThat(conteudo.dados()).isNotEmpty();
    }

    @Test
    void lePlanilha() throws IOException {
        byte[] arquivo;
        try (XSSFWorkbook pasta = new XSSFWorkbook(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            pasta.createSheet("Alunos").createRow(0).createCell(0).setCellValue("Bia");
            pasta.write(saida);
            arquivo = saida.toByteArray();
        }

        assertThat(leitor.ler("alunos.xlsx", arquivo).texto()).contains("Bia");
    }

    @Test
    void leWord() throws IOException {
        byte[] arquivo;
        try (XWPFDocument documento = new XWPFDocument(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            documento.createParagraph().createRun().setText("Bia treina");
            documento.write(saida);
            arquivo = saida.toByteArray();
        }

        assertThat(leitor.ler("ficha.docx", arquivo).texto()).contains("Bia treina");
    }

    @Test
    void recusaPdfSemAssinatura() {
        assertThatThrownBy(() -> leitor.ler("ficha.pdf", "nao e pdf".getBytes(StandardCharsets.UTF_8)))
                .hasMessage("O arquivo não é um PDF válido.");
    }
}
