package br.unifor.missaomarte.servidor.ranking;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET /api/ranking: Top 10 global (exige token). */
@Tag(name = "Ranking", description = "Top 10 global (exige token)")
@SecurityRequirement(name = "bearer")
@RestController
@RequestMapping("/api/ranking")
public class RankingController {

    private final ServicoRankingGlobal servico;

    public RankingController(ServicoRankingGlobal servico) {
        this.servico = servico;
    }

    @Operation(summary = "Top 10 global", description = "A melhor vitória de cada jogador; desempate por menor tempo e, depois, pela partida mais antiga.")
    @GetMapping
    public List<LinhaRanking> top() {
        return servico.top();
    }
}
