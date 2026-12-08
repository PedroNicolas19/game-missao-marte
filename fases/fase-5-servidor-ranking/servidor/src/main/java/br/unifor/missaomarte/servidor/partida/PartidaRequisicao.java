package br.unifor.missaomarte.servidor.partida;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Corpo de POST /api/partidas.
 *
 * Não tem campo de usuário: quem jogou vem do token. Um "usuario" enviado no
 * corpo é ignorado, como qualquer outro campo desconhecido.
 *
 * Os números são Integer, e não int: com int, um campo ausente viraria 0 e
 * passaria na validação. Os limites só barram valores absurdos; o servidor não
 * executa o jogo e não consegue provar que a pontuação é verdadeira.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PartidaRequisicao(
        @NotNull(message = "A dificuldade é obrigatória.")
        Dificuldade dificuldade,

        @NotNull(message = "O resultado é obrigatório.")
        Resultado resultado,

        @NotNull(message = "A pontuação é obrigatória.")
        @Min(value = -100000, message = "A pontuação deve estar entre -100000 e 100000.")
        @Max(value = 100000, message = "A pontuação deve estar entre -100000 e 100000.")
        Integer pontuacao,

        @NotNull(message = "A duração é obrigatória.")
        @Min(value = 0, message = "A duração deve estar entre 0 e 86400 segundos.")
        @Max(value = 86400, message = "A duração deve estar entre 0 e 86400 segundos.")
        Integer duracaoSegundos,

        @NotNull(message = "Os movimentos são obrigatórios.")
        @Min(value = 0, message = "Os movimentos devem estar entre 0 e 100000.")
        @Max(value = 100000, message = "Os movimentos devem estar entre 0 e 100000.")
        Integer movimentos) {
}
