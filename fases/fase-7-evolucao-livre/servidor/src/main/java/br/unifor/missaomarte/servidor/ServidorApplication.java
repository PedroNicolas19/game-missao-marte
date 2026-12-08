package br.unifor.missaomarte.servidor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

/**
 * Servidor de ranking do Missão Marte: cadastro, login, histórico de partidas e
 * ranking global. Não executa o jogo; só guarda o resultado que o cliente envia.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ServidorApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServidorApplication.class, args);
    }

    /** Fonte da data e hora das partidas e dos tokens. Um bean só, para os testes poderem trocá-lo. */
    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }
}
