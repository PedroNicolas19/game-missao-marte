package br.unifor.missaomarte.servidor.saude;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * GET /api/saude: verificação de saúde (health check). Pública e sem acesso ao
 * banco: responde {"status":"ok"} se o servidor está no ar e aceitando
 * requisições. Usada pelo botão "Testar conexão" do jogo e pela verificação de
 * saúde do provedor de nuvem.
 */
@RestController
@Tag(name = "Saúde", description = "Verificação de saúde do servidor (rota pública)")
public class SaudeController {

    @Operation(summary = "Servidor no ar?", description = "Responde {\"status\":\"ok\"} sem consultar o banco.")
    @GetMapping("/api/saude")
    public Map<String, String> saude() {
        return Map.of("status", "ok");
    }
}
