package com.pauloroberto.personal.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CadastroRequest(
        @NotBlank(message = "Informe o nome.")
        @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres.")
        String nome,
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "E-mail inválido.")
        @Pattern(regexp = ValidacaoPadroes.EMAIL, message = "Informe um e-mail com domínio válido, ex.: nome@gmail.com.")
        @Size(max = 180, message = "O e-mail pode ter no máximo 180 caracteres.")
        String email,
        @NotBlank(message = "Informe a senha.")
        @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.")
        String senha,
        @NotBlank(message = "Informe o telefone.")
        @Size(max = 20, message = "O telefone pode ter no máximo 20 caracteres.")
        @Pattern(regexp = ValidacaoPadroes.TELEFONE, message = "Informe o telefone com DDD, ex.: (35) 99999-9999.")
        String telefone,
        @NotNull(message = "Informe a idade.")
        @Min(value = 1, message = "A idade precisa ser de pelo menos 1 ano.")
        @Max(value = 120, message = "A idade pode ser de no máximo 120 anos.")
        Integer idade,
        @NotBlank(message = "Informe a profissão.")
        @Size(max = 120, message = "A profissão pode ter no máximo 120 caracteres.")
        String profissao,
        @NotNull(message = "Informe a altura.")
        @DecimalMin(value = "0.50", message = "A altura precisa ser de pelo menos 0,50 m.")
        @DecimalMax(value = "2.50", message = "A altura pode ser de no máximo 2,50 m.")
        @Digits(integer = 1, fraction = 2, message = "Informe a altura em metros com no máximo duas casas decimais.")
        BigDecimal alturaM,
        @NotNull(message = "Informe o peso.")
        @DecimalMin(value = "1.0", message = "O peso precisa ser de pelo menos 1 kg.")
        @DecimalMax(value = "500.0", message = "O peso pode ser de no máximo 500 kg.")
        @Digits(integer = 3, fraction = 1, message = "Informe o peso em kg com no máximo uma casa decimal.")
        BigDecimal pesoKg,
        @NotBlank(message = "Informe o objetivo.")
        @Size(max = 200, message = "O objetivo pode ter no máximo 200 caracteres.")
        String objetivo,
        @NotBlank(message = "Informe os problemas de saúde.")
        @Size(max = 500, message = "Os problemas de saúde podem ter no máximo 500 caracteres.")
        String problemasSaude,
        @NotBlank(message = "Informe há quanto tempo treina.")
        @Size(max = 120, message = "O tempo de treino pode ter no máximo 120 caracteres.")
        String tempoTreino,
        @NotBlank(message = "Informe a lesão.")
        @Size(max = 500, message = "A lesão pode ter no máximo 500 caracteres.")
        String lesao,
        @NotBlank(message = "Informe os movimentos limitados.")
        @Size(max = 500, message = "Os movimentos limitados podem ter no máximo 500 caracteres.")
        String movimentosLimitados
) {
}
