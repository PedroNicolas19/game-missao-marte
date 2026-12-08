package br.unifor.missaomarte.servidor.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configurações de segurança lidas do application.properties (prefixo "missaomarte").
 *
 * @param tokenSegredo  segredo que assina os tokens; vem da variável de ambiente
 *                      MISSAOMARTE_TOKEN_SEGREDO e nunca fica no repositório. Vazio = gerar um aleatório
 * @param tokenValidade quanto tempo um token vale (2 horas)
 * @param bcryptCusto   custo do BCrypt: cada +1 dobra o tempo do hash (mínimo aceito: 10)
 */
@ConfigurationProperties(prefix = "missaomarte")
public record PropriedadesDeSeguranca(String tokenSegredo, Duration tokenValidade, int bcryptCusto) {

    public PropriedadesDeSeguranca {
        if (tokenValidade == null) {
            tokenValidade = Duration.ofHours(2);
        }
        if (bcryptCusto < 10) {
            throw new IllegalArgumentException("missaomarte.bcrypt-custo deve ser pelo menos 10.");
        }
    }

    /** Sem o segredo, caso o objeto apareça em algum log. */
    @Override
    public String toString() {
        return "PropriedadesDeSeguranca[tokenValidade=" + tokenValidade + ", bcryptCusto=" + bcryptCusto + "]";
    }
}
