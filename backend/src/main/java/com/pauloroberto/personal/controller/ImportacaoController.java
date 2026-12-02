package com.pauloroberto.personal.controller;

import com.pauloroberto.personal.dto.ImportacaoConfirmacaoRequest;
import com.pauloroberto.personal.dto.ImportacaoPreviaResponse;
import com.pauloroberto.personal.dto.ImportacaoResultadoResponse;
import com.pauloroberto.personal.model.Usuario;
import com.pauloroberto.personal.service.ImportacaoService;
import com.pauloroberto.personal.service.exception.ArquivoInvalidoException;
import com.pauloroberto.personal.service.exception.NaoAutenticadoException;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/admin/importacoes")
@PreAuthorize("hasRole('ADMIN')")
public class ImportacaoController {

    private final ImportacaoService importacaoService;

    public ImportacaoController(ImportacaoService importacaoService) {
        this.importacaoService = importacaoService;
    }

    @PostMapping(value = "/previa", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacaoPreviaResponse previa(
            Authentication authentication,
            @RequestPart(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestParam(value = "alunoId", required = false) Long alunoId
    ) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ArquivoInvalidoException("Envie um arquivo para importar.");
        }
        try {
            return importacaoService.previa(
                    atual(authentication).getId(),
                    arquivo.getOriginalFilename(),
                    arquivo.getBytes(),
                    alunoId
            );
        } catch (IOException ex) {
            throw new ArquivoInvalidoException("Não foi possível ler o arquivo.");
        }
    }

    @PostMapping("/confirmar")
    public ImportacaoResultadoResponse confirmar(@Valid @RequestBody ImportacaoConfirmacaoRequest pedido) {
        return importacaoService.confirmar(pedido);
    }

    private Usuario atual(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        throw new NaoAutenticadoException();
    }
}
