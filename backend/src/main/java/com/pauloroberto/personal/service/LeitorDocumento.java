package com.pauloroberto.personal.service;

import com.pauloroberto.personal.exception.RegraNegocioException;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Component
public class LeitorDocumento {

    static final int LIMITE_BYTES = 10 * 1024 * 1024;
    private static final int LIMITE_TEXTO = 400_000;
    private static final String FORMATO = "Envie um PDF, uma imagem PNG, JPG ou WEBP, um Word (.docx), uma planilha (.xlsx) ou um CSV.";

    public Conteudo ler(String nomeArquivo, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "Envie um arquivo para importar.");
        }
        if (bytes.length > LIMITE_BYTES) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "O arquivo pode ter no máximo 10 MB.");
        }
        String extensao = extensao(nomeArquivo);
        return switch (extensao) {
            case "pdf" -> binario(bytes, new byte[]{'%', 'P', 'D', 'F'}, "application/pdf", "O arquivo não é um PDF válido.");
            case "png" -> binario(
                    bytes,
                    new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47},
                    "image/png",
                    "O arquivo não é uma imagem PNG válida."
            );
            case "jpg", "jpeg" -> binario(bytes, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}, "image/jpeg", "O arquivo não é uma imagem JPG válida.");
            case "webp" -> webp(bytes);
            case "docx" -> new Conteudo(exigirTexto(extrairDocx(bytes)), null, null);
            case "xlsx" -> new Conteudo(exigirTexto(extrairXlsx(bytes)), null, null);
            case "csv" -> new Conteudo(exigirTexto(extrairCsv(bytes)), null, null);
            default -> throw new RegraNegocioException(HttpStatus.BAD_REQUEST, FORMATO);
        };
    }

    private Conteudo binario(byte[] bytes, byte[] assinatura, String mime, String erro) {
        if (!comecaCom(bytes, assinatura)) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, erro);
        }
        return new Conteudo(null, bytes, mime);
    }

    private Conteudo webp(byte[] bytes) {
        if (bytes.length < 12
                || !comecaCom(bytes, new byte[]{'R', 'I', 'F', 'F'})
                || bytes[8] != 'W' || bytes[9] != 'E' || bytes[10] != 'B' || bytes[11] != 'P') {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "O arquivo não é uma imagem WEBP válida.");
        }
        return new Conteudo(null, bytes, "image/webp");
    }

    private String extrairDocx(byte[] bytes) {
        exigirZip(bytes, "word/document.xml", "O arquivo não é um Word (.docx) válido.");
        try (XWPFDocument documento = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            return new XWPFWordExtractor(documento).getText();
        } catch (IOException ex) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "Não foi possível ler o arquivo.");
        }
    }

    private String extrairXlsx(byte[] bytes) {
        exigirZip(bytes, "xl/workbook.xml", "O arquivo não é uma planilha (.xlsx) válida.");
        try (XSSFWorkbook pasta = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            DataFormatter formatador = new DataFormatter();
            StringBuilder texto = new StringBuilder();
            for (int i = 0; i < pasta.getNumberOfSheets(); i++) {
                Sheet aba = pasta.getSheetAt(i);
                texto.append("# ").append(aba.getSheetName()).append('\n');
                for (Row linha : aba) {
                    boolean primeiro = true;
                    for (Cell celula : linha) {
                        if (!primeiro) {
                            texto.append('\t');
                        }
                        primeiro = false;
                        texto.append(formatador.formatCellValue(celula));
                    }
                    texto.append('\n');
                }
            }
            return texto.toString();
        } catch (IOException ex) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "Não foi possível ler o arquivo.");
        }
    }

    private String extrairCsv(byte[] bytes) {
        int limite = Math.min(bytes.length, 8000);
        for (int i = 0; i < limite; i++) {
            if (bytes[i] == 0) {
                throw new RegraNegocioException(HttpStatus.BAD_REQUEST, FORMATO);
            }
        }
        byte[] semBom = bytes;
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            semBom = new byte[bytes.length - 3];
            System.arraycopy(bytes, 3, semBom, 0, semBom.length);
        }
        CharsetDecoder decodificador = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return decodificador.decode(java.nio.ByteBuffer.wrap(semBom)).toString();
        } catch (CharacterCodingException ex) {
            return new String(semBom, StandardCharsets.ISO_8859_1);
        }
    }

    private void exigirZip(byte[] bytes, String entradaObrigatoria, String erro) {
        if (!comecaCom(bytes, new byte[]{'P', 'K', 0x03, 0x04})) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, erro);
        }
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            int lidas = 0;
            ZipEntry entrada;
            while ((entrada = zip.getNextEntry()) != null && lidas < 200) {
                lidas++;
                if (entradaObrigatoria.equals(entrada.getName())) {
                    return;
                }
            }
        } catch (IOException ex) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "Não foi possível ler o arquivo.");
        }
        throw new RegraNegocioException(HttpStatus.BAD_REQUEST, erro);
    }

    private String exigirTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new RegraNegocioException(HttpStatus.BAD_REQUEST, "Não encontrei texto neste arquivo.");
        }
        String limpo = texto.trim();
        if (limpo.length() > LIMITE_TEXTO) {
            throw new RegraNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "O arquivo é grande demais para ler de uma vez. Divida em arquivos menores."
            );
        }
        return limpo;
    }

    private String extensao(String nomeArquivo) {
        if (nomeArquivo == null || !nomeArquivo.contains(".")) {
            return "";
        }
        String nome = nomeArquivo.replace('\\', '/');
        String arquivo = nome.substring(nome.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return arquivo.substring(arquivo.lastIndexOf('.') + 1);
    }

    private boolean comecaCom(byte[] bytes, byte[] assinatura) {
        if (bytes.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if (bytes[i] != assinatura[i]) {
                return false;
            }
        }
        return true;
    }

    public record Conteudo(String texto, byte[] dados, String mimeType) {
    }
}
