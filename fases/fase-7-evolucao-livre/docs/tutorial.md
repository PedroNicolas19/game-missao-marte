# Fase 7 — Evolução livre: inimigos perseguidores

Ponto de partida: a **Fase 6** (`fases/fase-6-android`), copiada para `fases/fase-7-evolucao-livre` só com os arquivos versionados (sem `build`, `.gradle`, `local.properties` e `ranking.json`). A Fase 6 e as anteriores não foram alteradas.

Resumo:

| | Fase 6 | Fase 7 |
|---|---|---|
| Inimigos | Andam numa direção sorteada | **Clássicos** (iguais) ou **Perseguidores**, escolhidos na Nova missão |
| Como o inimigo anda | Código fixo dentro do `Inimigo` | `Inimigo` delega a um `MovimentoDoInimigo` (**Strategy**) |
| Modo clássico | — | Idêntico: mesma semente, mesmo mapa, mesmos sorteios, mesma tela |
| Servidor | 59 testes | **Sem alteração** (mesmo hash de árvore) e os mesmos 59 testes |
| Testes do cliente | 242 | **284** (242 sem edição + 2 gerados pelo catálogo de imagens + 40 novos) |

---

## 1. A melhoria (8.1)

### 1.1 O que o jogador passa a poder fazer

Na **Nova missão** há uma linha nova, **Inimigos**, com duas opções:

- **Clássicos**: o comportamento de sempre;
- **Perseguidores**: cada inimigo anda uma casa **em direção à nave**, em turnos alternados (anda no 1º, 3º, 5º turno... e descansa nos outros). No mapa, o perseguidor é um disco roxo com uma mira amarela; no painel lateral aparece **Inimigos: Perseguidores**.

Como escolher:

| | Dificuldade | Inimigos |
|---|---|---|
| Teclado | setas **←** e **→** | setas **↑** e **↓** |
| Toque (Android ou `-Dmissaomarte.toque=true`) | **<** e **>** da linha Dificuldade | **<** e **>** da linha Inimigos |

Todos os inimigos da dificuldade viram perseguidores (Fácil 1, Médio 2, Difícil 3). Nada mais muda: passageiros, asteroides, pontuação, vidas, vitória e derrota seguem as mesmas regras.

| Nova missão (teclado) | Nova missão (toque) |
|---|---|
| ![Nova missão no teclado](img/nova-missao-teclado.png) | ![Nova missão no toque](img/toque-nova-missao.png) |

| Início da partida | Vitória sem colisão |
|---|---|
| ![Início no modo Perseguição](img/perseguicao-inicio.png) | ![Vitória no modo Perseguição](img/perseguicao-vitoria.png) |

### 1.2 Por que esta melhoria

Das linhas sugeridas no enunciado, **arma** e **chefão** pressupõem um modo em tempo real, com tiro. O nosso jogo é **por turnos** e não tem tiro: essas opções exigiriam criar antes um sistema inteiro. Comparamos as que cabiam (personalização da nave, novo inimigo, dificuldade crescente, campanha, tela responsiva) por esforço, risco e o que mostram de arquitetura. O **novo inimigo** foi escolhido porque:

- resolve um acoplamento real: o movimento estava preso dentro do `Inimigo`, e o Strategy existe justamente para isso;
- não muda o servidor nem cria telas novas (só uma linha na Nova missão);
- o perseguidor **não sorteia nada**: a partida fica previsível para o jogador e para os testes, e a compatibilidade do modo clássico se prova com a mesma semente;
- muda a forma de jogar: no clássico, os inimigos são um risco aleatório; no modo Perseguição, embarcar um passageiro (um turno parado) passa a ter custo, e o jogador precisa planejar a rota.

**Por que meia velocidade.** Andando em todo turno, o perseguidor alcançaria a nave e, a partir daí, ficaria em cima dela, batendo em todos os turnos seguintes: três turnos depois, a nave estaria destruída. Com meia velocidade, quem foge não é alcançado, e quem para é. Para conferir que o modo é jogável, uma busca em largura (seção 3, passo 9) achou uma **vitória sem nenhuma colisão** com a semente 4 nas três dificuldades.

---

## 2. Diagnóstico e decisões de arquitetura (8.2)

### 2.1 Pontos de extensão da base

| Ponto | Serviu? | Como foi usado |
|---|---|---|
| `ObjetoRenderizavel#getSimbolo` + `ImagemDoSimbolo` | Sim | O perseguidor tem o símbolo `C`. A tela só ganhou uma linha no mapa de símbolos e uma imagem no catálogo (`Imagem.PERSEGUIDOR`). Nenhum `instanceof` |
| `FabricaMissao` (Factory) | Sim | Ganhou `criar(dificuldade, mapa, modo)`. O `criar(dificuldade, mapa)` antigo continua e chama o novo com o modo clássico |
| `Acao` (Command), `TecladoParaAcao`, `AreaDeToque` | Sim, sem mudança | A partida não ganhou ação nova. Na Nova missão, os botões de toque novos usam as teclas ↑ e ↓, pelo mesmo mecanismo da Fase 6 (cada botão "aperta" uma tecla) |
| `Evento` / `TipoEvento` | Sim, sem mudança | A colisão com o perseguidor é a mesma `COLISAO` de sempre: mensagens, som, tremor e explosão já funcionavam |
| `ArmazemDeTexto` (Preferences) | Não usado | Lembrar a escolha do modo seria possível por essa porta, mas ficou fora do escopo (seção 6) |
| `Inimigo.mover(Random, Mapa)` | **Não servia** | Não sabia onde a nave estava, e a regra estava dentro da própria classe. Foi o ponto que precisou mudar (abaixo) |
| `Missao.concluirTurno` | Quase | Já movia os inimigos depois de cada ação. Bastou passar a posição da nave (uma linha) |

### 2.2 Em que camada ficou cada parte

| Camada | Arquivo | O quê | Por quê aqui |
|---|---|---|---|
| `dominio` | `MovimentoDoInimigo` (novo) | Interface: `proximaPosicao(atual, nave, mapa, random)` e `getSimbolo()` | Como um inimigo anda é regra do jogo |
| `dominio` | `MovimentoAleatorio` (novo) | O código que estava no `Inimigo`, movido sem mudança de lógica | Mesmo motivo; continua sendo o padrão |
| `dominio` | `MovimentoPerseguidor` (novo) | A regra do perseguidor, com o contador de turnos | Regra do jogo, sem relógio e sem `Random` |
| `dominio` | `Inimigo` (alterado) | Recebe o movimento no construtor e delega o passo e o símbolo a ele. `new Inimigo(posicao)` continua existindo e usa o aleatório | Os testes e o código antigos não precisaram mudar |
| `dominio` | `Missao` (alterado, 1 linha) | `inimigo.mover(random, mapa, nave.getPosicao())` | O perseguidor precisa saber onde a nave está |
| `aplicacao` | `ModoDeJogo` (novo) | `CLASSICO` e `PERSEGUICAO`, com o rótulo e a fábrica do movimento | Escolha de configuração da partida, não regra do mapa |
| `aplicacao` | `FabricaMissao` (alterado) | Sobrecarga com o modo; inimigos criados com `modo.novoMovimento()` | A fábrica já montava a missão |
| `aplicacao` | `Partida` (alterado) | Guarda o modo (`getModo()`); o construtor antigo usa o clássico | O HUD mostra o modo |
| `aplicacao` | `SelecaoDaNovaPartida` (novo) | O que está escolhido na Nova missão (dificuldade e modo, girando nos dois sentidos) | Lógica de apresentação testável sem libGDX |
| `infraestrutura` | — | Nada mudou (mesmo hash de árvore da Fase 6) | |
| `gdx` | `TelaNovaPartida` | Linha **Inimigos**, teclas ↑ ↓ e dois botões de toque | Só traduz entrada em chamada à `SelecaoDaNovaPartida` |
| `gdx` | `Hud` | "Inimigos: Perseguidores" no painel, só no modo novo, com a barra de progresso descendo junto | No clássico, o painel fica igual ao da Fase 6 |
| `gdx` | `Imagem`, `ImagemDoSimbolo` | `PERSEGUIDOR` → `perseguidor.png`; `C` → `PERSEGUIDOR` | Catálogo e símbolo |
| `gdx` | `MissaoMarteJogo` | `novaPartida(piloto, dificuldade, modo)` | Monta a partida |
| `tools` | `GeradorDeNovosAssets.java` (novo) | Gera `perseguidor.png` a partir do `ufoRed` do Kenney (CC0), pintado de roxo e com a mira desenhada por código | O enunciado pede assets novos gerados por programa, sem alterar os existentes |

Também mudaram: a versão do cliente (`7.0`, `versionCode 7`), o `CREDITOS.md` (linha do perseguidor) e três comentários com o caminho da pasta (`lwjgl3/build.gradle`, `tools/GeradorDeIcone.java`, `tools/VerificadorDeApiAndroid.java`).

```mermaid
flowchart TB
    subgraph gdx["gdx (libGDX)"]
        TNP[TelaNovaPartida] --> MMJ[MissaoMarteJogo.novaPartida]
        HUD[Hud] -.lê.-> PAR
        IDS[ImagemDoSimbolo: 'C' → PERSEGUIDOR]
    end
    subgraph aplicacao
        SEL[SelecaoDaNovaPartida] --> MODO[ModoDeJogo]
        MMJ --> FAB[FabricaMissao.criar dificuldade, mapa, modo]
        MMJ --> PAR[Partida + modo]
        FAB -- "modo.novoMovimento()" --> MODO
    end
    subgraph dominio
        FAB --> INI[Inimigo]
        INI -- delega --> MOV{{MovimentoDoInimigo}}
        MOV --> ALE[MovimentoAleatorio 'X']
        MOV --> PER[MovimentoPerseguidor 'C']
        MIS[Missao.concluirTurno] -- "mover(random, mapa, posição da nave)" --> INI
    end
    TNP --> SEL
```

As setas apontam para quem é usado. Nenhuma seta sai de `dominio` ou `aplicacao` para `gdx`.

### 2.3 Padrões: o que segue de fato e o que só se parece

| Padrão | Onde | Segue de fato? |
|---|---|---|
| **Strategy** | `Inimigo` (contexto) + `MovimentoDoInimigo` (estratégia) + `MovimentoAleatorio` e `MovimentoPerseguidor` | **Sim.** O contexto só conhece a interface, as estratégias são trocáveis e um comportamento novo (patrulha, fuga) é uma classe nova, sem mexer no `Inimigo` nem na `Missao`. A estratégia tem estado (o perseguidor alterna turnos), por isso cada inimigo recebe a sua instância |
| **Factory Method** | `ModoDeJogo.novoMovimento()`: cada constante do enum cria o movimento do seu modo | Sim. Quem monta a missão pede "um movimento deste modo" sem saber a classe concreta |
| **Factory** (já existia) | `FabricaMissao` | Sim. Só ganhou o modo como parâmetro |
| **Command** (já existia) | `Acao` | Sem mudança. A melhoria não precisou de ação nova |
| **Observer** | — | **Não usado.** Os eventos do turno (`List<Evento>`) são devolvidos e lidos pela tela; não há inscrição nem notificação. Parece Observer, mas é só um retorno |
| "State" no perseguidor | O `boolean andaNesteTurno` | **Não é State.** É um contador de dois valores dentro da estratégia; o padrão State teria uma classe por estado, o que seria exagero aqui |

---

## 3. Passo a passo (8.3)

Na ordem em que foi feito (05/12/2026):

1. **Leitura do enunciado** da Fase 7 e do nosso código. Constatação: a base do enunciado tem um modo em tempo real com tiro; a nossa não. Comparação das melhorias possíveis (seção 1.2) e escolha do **perseguidor**, com meia velocidade e todos os inimigos perseguindo.
2. **Pasta nova**: `git archive` da Fase 6 extraído em `fases/fase-7-evolucao-livre` (só arquivos versionados). README e `docs/` da Fase 6 removidos da cópia (os da Fase 7 foram escritos do zero). Caminhos `fase-6-android` corrigidos nos comentários e versão `7.0`.
3. **Domínio**: `MovimentoDoInimigo`, `MovimentoAleatorio` (o código do `Inimigo`, movido), `MovimentoPerseguidor`, `Inimigo` delegando e a linha da `Missao`.
4. **Aplicação**: `ModoDeJogo`, a sobrecarga da `FabricaMissao`, o modo na `Partida` e a `SelecaoDaNovaPartida`.
5. **Tela**: `TelaNovaPartida` (linha Inimigos, ↑ ↓ e os botões de toque), `Hud`, `Imagem`, `ImagemDoSimbolo` e `MissaoMarteJogo`.
6. **Imagem**: `tools/GeradorDeNovosAssets.java`, rodado com `java tools/GeradorDeNovosAssets.java` na pasta `cliente`. Rodado duas vezes: o arquivo sai idêntico (mesmo MD5).
7. **`gradlew clean build`** com os testes antigos: todos passando, sem editar nenhum.
8. **Verificador de API do Android** (`java tools/VerificadorDeApiAndroid.java <sdk>`): "Nenhuma API acima da 26 sem conversão", o mesmo resultado da Fase 6.
9. **Equilíbrio**: um programa de busca em largura (fora do repositório) jogou todas as sequências de teclas a partir da semente 4 no modo Perseguição, até achar a vitória mais curta **sem colisão**. Achou nas três dificuldades (Fácil 48 pontos, Médio 58, Difícil 83). A do Médio virou teste (`RoteiroPerseguicaoTest`).
10. **Testes novos** (seção 4.1): 40.
11. **Validação** no desktop (teclado e toque, em duas proporções) e no emulador Android 15 (seção 4.3).
12. **Documentação**: este tutorial, o README e as capturas.
13. **Celular de verdade** (08/12, pelo Pedro): Samsung Galaxy A32 com Android 13, partida inteira no modo Perseguição e envio ao servidor pelo Wi-Fi (seção 4.3, passo 11).

### Problemas reais encontrados

| Problema | Causa | Solução |
|---|---|---|
| No modo Perseguição, o texto "Resgate: 0 de 5" ficou em cima da barra de progresso | A linha nova do painel empurrou os textos 22 px para baixo, mas a barra é desenhada numa altura fixa (`y = 400`) em outro método (`desenharFormas`) | Um só valor para o deslocamento (`deslocamentoDoModo()`), usado pelos textos e pela barra. No clássico ele é zero, e o painel continua idêntico ao da Fase 6 |
| `gradlew clean build` passou de 242 para **244** testes antes de qualquer teste novo | O `AssetsTest` (Fase 4) é parametrizado pelo catálogo `Imagem`: dois testes por imagem. A imagem nova ganhou os seus dois automaticamente | Nenhuma: é o comportamento certo. O teste antigo, sem edição, conferiu o tamanho e os quadros do `perseguidor.png` |
| Perseguidor em cima da nave: o cálculo da direção não tinha resposta (`dx` e `dy` zero) e o passo ia falhar | Caso de borda da regra | Percebido ao revisar o código, antes de compilar: em cima da nave, o perseguidor fica parado (teste `emCimaDaNaveFicaParadoEContinuaAlternando`) |
| Os dois perseguidores do Médio se juntaram na mesma casa no meio da partida e passaram a parecer um só | Os dois seguem a mesma regra até a mesma nave e, numa casa comum, passam a dar os mesmos passos | Mantido e registrado como limitação (seção 6): evitar exigiria que cada perseguidor conhecesse os outros |
| A rota de vitória do modo clássico, jogada contra perseguidores, **perde** no Fácil e no Difícil | Não é defeito: os inimigos agora vêm atrás da nave | Virou teste (`oRoteiroDoModoClassicoPerdeNoDificilComPerseguidores`), como prova de que o comportamento mudou de fato |
| A janela 4:3 de 1024 x 768 saía cortada na captura | A tela virtual do Xephyr (ferramenta de teste) tinha 800 px de altura, e a janela abriu em y = 130 | Janela movida para o canto e tamanho de 960 x 720 (também 4:3). Não é problema do jogo |

---

## 4. Testes e evidências (8.4)

### 4.1 O que cada teste cobre

**Cliente: 284 testes.** Os 242 da Fase 6 passam **sem edição** (conferido com `diff -r`: só há arquivos novos na pasta de testes). O `AssetsTest` gera 2 a mais por causa da imagem nova (seção 3). Os 40 novos:

| Classe | Testes | O que verifica |
|---|---|---|
| `dominio.MovimentoAleatorioTest` | 4 | **Compatibilidade**: 500 turnos com a semente 4 dão as mesmas posições que o código da Fase 6 (copiado no teste) e deixam o `Random` no mesmo ponto; ignora a nave; nunca sai do mapa; símbolo `X` |
| `dominio.MovimentoPerseguidorTest` | 7 | Eixo maior (4 direções); empate vai na horizontal; anda um turno sim, um não; em cima da nave fica parado e continua alternando; alcança uma nave parada em exatamente 2d − 1 turnos; nunca sai do mapa; **nunca sorteia** (um `Random` que falha se for usado); símbolo `C` |
| `dominio.InimigoComMovimentoTest` | 5 | Sem movimento informado é o aleatório (`X`); movimento nulo é recusado; o símbolo vem do movimento; o perseguidor usa a posição da nave; `mover` sem a nave deixa o perseguidor parado |
| `dominio.MissaoComPerseguidorTest` | 4 | Integração com a `Missao`: o perseguidor alcança a nave parada e gera `COLISAO`; nave parada em cima dele é destruída em 3 turnos (`NAVE_DESTRUIDA`, `FRACASSADA`); nave que foge não é alcançada; os turnos não consomem o `Random` |
| `aplicacao.FabricaMissaoModoTest` | 8 | **Compatibilidade**, nas 3 dificuldades: o modo clássico monta o mesmo mapa do `criar` antigo e, depois dos mesmos turnos, os inimigos estão nos mesmos lugares e o sorteio no mesmo ponto; o modo Perseguição tem o **mesmo mapa**, só com `C` no lugar de `X`; cada inimigo tem a sua instância de movimento; `criar` sem modo é o clássico |
| `aplicacao.ModoDeJogoTest` | 3 | Rótulos ("Clássicos", "Perseguidores"); cada modo fabrica o seu movimento; um movimento novo a cada chamada |
| `aplicacao.SelecaoDaNovaPartidaTest` | 4 | Começa no Médio e no Clássico; dificuldade e modo giram nos dois sentidos; as escolhas são independentes |
| `aplicacao.RoteiroPerseguicaoTest` | 3 | Partida inteira, semente 4, Médio, modo Perseguição: vitória **sem colisão**, 32 movimentos, 58 pontos, 3 vidas; a rota do modo clássico perde no Difícil com perseguidores; `Partida` sem modo é clássica |
| `gdx.ImagemDoPerseguidorTest` | 2 | `C` → `Imagem.PERSEGUIDOR`; o inimigo comum continua com a imagem de sempre |

A compatibilidade do **modo clássico** também é coberta por testes antigos que continuam passando sem edição, principalmente o `RoteiroComSementeTest` (semente 4, Médio: duas colisões e vitória com 58 pontos).

Nenhum teste abre janela, usa OpenGL, rede, o SDK do Android ou o relógio de verdade.

**Servidor: 59 testes**, os mesmos da Fase 6. A pasta `servidor` não mudou (mesmo hash de árvore, seção 4.4).

### 4.2 `gradlew --version`, `gradlew test` e `gradlew clean build`

Linux, JDK 17 (Temurin 17.0.21.1), 05/12/2026:

```text
servidor$ ./gradlew --version
Gradle 9.8.2
Launcher JVM:  17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)

servidor$ ./gradlew clean test
BUILD SUCCESSFUL in 23s          (59 testes, 0 falhas)

cliente$ ./gradlew --version
Gradle 8.7
JVM:          17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)

cliente$ ./gradlew clean build
BUILD SUCCESSFUL in 27s          (284 testes, 0 falhas; APKs de debug e de release gerados)
```

### 4.3 Roteiro mínimo de validação (seção 9 do enunciado)

O desktop rodou num servidor X separado (Xephyr), com teclas e cliques enviados por script e o áudio no driver nulo do OpenAL. O Android rodou no emulador Android 15 (API 35) e, em 08/12, num celular de verdade (passo 11).

| # | Passo | Resultado |
|---|---|---|
| 1 | `gradlew --version` | Cliente: Gradle 8.7; servidor: Gradle 9.8.2; JVM 17 nos dois ✔ |
| 2 | `gradlew test` e `gradlew clean build` | 59 e 284 testes, `BUILD SUCCESSFUL` ✔ |
| 3 | Modo clássico, semente 4 | O roteiro do enunciado é o da base do professor; o nosso, desde a Fase 2, é `SSDDDDDEWWWWWAEAEWAESSSAAAAAAAESDDDDD` no Médio. Jogado na Fase 6 e na Fase 7: **vitória com 5 de 5 passageiros, 32 movimentos, 58 pontos e 1 vida** nas duas ✔ |
| 4 | 800 x 600 sem toque, mesmo layout | Captura da primeira tela da partida (semente 4, clássico) na Fase 6 e na Fase 7: **0 pixels diferentes**. Na tela final, 11 pixels diferentes, todos numa só casa: o quadro da animação do disco que gira ✔ |
| 5 | `-Dmissaomarte.toque=true`, melhoria com o mouse | Nova missão com os botões **<** **>** da linha Inimigos; partida do modo Perseguição jogada **só com cliques** nos botões virtuais: vitória com 58 pontos, 32 movimentos, 3 vidas ✔ |
| 6 | Duas proporções | 1200 x 540 (20:9, a janela do modo toque) e 960 x 720 (4:3), sem nada fora da tela. Retrato: o jogo é só paisagem desde a Fase 6 (`sensorLandscape`), então não se aplica. Em 4:3, o botão do fim de partida fica sobre o painel, como já acontecia na Fase 6 ✔ |
| 7 | Casos limite | Perseguidor em cima da nave parada: colide de novo a cada turno, e a nave é destruída no 3º (teste e emulador). No limite do mapa: não sai (testes com 300 e 500 turnos). Fim da partida: a `Missao` recusa turnos depois de terminada (regra antiga, sem mudança). Pausa: o jogo é por turnos, então nada anda sem uma ação do jogador ✔ |
| 8 | `gradlew :android:assembleDebug` | APK gerado (`versionName 7.0`, `versionCode 7`), instalado e aberto no emulador API 35: Nova missão com Perseguidores, partida iniciada, perseguidores andando 2 casas em 4 turnos e colisão com "Vidas restantes: 2". Nenhum erro do jogo no logcat ✔ |
| 9 | `com.badlogic` fora de `gdx`, `lwjgl3` e `android` | Nenhum arquivo ✔ |
| 10 | Fases anteriores intactas | `git status`: só a pasta `fases/fase-7-evolucao-livre` e o README da raiz ✔ |
| 11 | Aparelho real | Em 08/12, pelo Pedro, num Samsung Galaxy A32 com Android 13: APK `7.0` instalado com `adb install -r` por cima da Fase 6 (o endereço do servidor salvo continuou; a conta não, porque o token nunca é gravado) e aberto sem erro no logcat; Nova missão com **Perseguidores** pelos botões **<** **>**; partida **inteira** no Difícil vencida só com toques (69 pontos, 46 movimentos, 27 s); resultado enviado ao servidor **pelo Wi-Fi** (servidor em `0.0.0.0`, com o JAR da Fase 6, idêntico por hash) e mostrado em `GET /api/ranking`. O ranking não guarda o modo (seção 6), então quem confirma que foi no modo Perseguição é o jogador ✔ |

Repetido no Windows 11 Home (JDK 17.0.21, Temurin) por Leonardo em 08/12/2026, no desktop, com as teclas enviadas por script para a janela do jogo: `gradlew clean build` com 284 testes no cliente e `gradlew test` com 59 no servidor, `BUILD SUCCESSFUL` nos dois; com a semente 4 no Médio, modo Perseguição com a rota sem colisão (`WAAAAAEWWWDDDDDDDESDEDESSSSSDEWWAAAAA`): "Inimigos: Perseguidores" em roxo e a barra de progresso abaixo de "Resgate: 0 de 5", e **vitória com 58 pontos, 32 movimentos e 3 vidas**, sem colisão; janela reaberta com a semente 4, modo clássico com a rota da Fase 4: **vitória com 58 pontos, 32 movimentos e 1 vida** (duas colisões), sem a linha Inimigos no painel; partida com perseguidores e a nave parada (`E`): "Colisão! Vidas restantes: 2" quando o perseguidor chegou e, sem sair do lugar, a nave foi destruída no terceiro turno seguido de colisão. O modo toque e o Android não foram repetidos no Windows.

### 4.4 Hashes: o que não mudou

| O quê | Fase 6 | Fase 7 |
|---|---|---|
| `servidor/` (árvore git) | `0bdf6af7` | `0bdf6af7` |
| `cliente/core/.../infraestrutura` | `9422d584` | `9422d584` |
| Testes da Fase 6 (`cliente/core/src/test`, arquivos em comum) | | idênticos (`diff -r`) |

### 4.5 Capturas de tela

| Modo clássico, semente 4: Fase 6 | Modo clássico, semente 4: Fase 7 |
|---|---|
| ![Fase 6](img/classico-semente4-fase6.png) | ![Fase 7](img/classico-semente4-fase7.png) |

| Perseguição: meio da partida (os dois perseguidores já se juntaram) | Perseguição no modo toque (1200 x 540) |
|---|---|
| ![Meio da partida](img/perseguicao-meio.png) | ![Modo toque](img/toque-perseguicao.png) |

| Vitória só com cliques (1200 x 540) | Proporção 4:3 (960 x 720) |
|---|---|
| ![Vitória no toque](img/toque-vitoria.png) | ![4:3](img/toque-4x3.png) |

| Android 15: Nova missão | Android 15: perseguidores chegando |
|---|---|
| ![Android Nova missão](img/android-nova-missao.png) | ![Android perseguidores](img/android-perseguidores-chegando.png) |

| Android 15: colisão com a nave parada | Inimigo (em cima) e perseguidor (embaixo), 4 quadros |
|---|---|
| ![Android colisão](img/android-colisao.png) | ![Sprites](img/sprites-inimigo-e-perseguidor.png) |

---

## 5. O que não foi verificado (8.5)

- **Outros celulares e o Android 8**: o celular de verdade foi um só (Galaxy A32, Android 13, seção 4.3, passo 11). O Android 8.0 (API 26) não foi repetido nesta fase; o verificador de API acusou o mesmo resultado da Fase 6.
- **Som**: rodou com o driver nulo do OpenAL. O perseguidor usa os mesmos sons de colisão de sempre.
- **Controle Bluetooth**: não testado (como na Fase 6).
- **Windows**: repetidos por Leonardo no Windows 11 o build, os testes e três partidas no desktop, com as teclas enviadas por script (seção 4.3). O modo toque (`-Dmissaomarte.toque=true`) não foi repetido no Windows.
- **Equilíbrio com jogadores de verdade**: a busca em largura mostra que há vitória sem colisão com a semente 4, mas não diz se o modo é divertido ou difícil demais para quem joga sem conhecer o mapa. Só a semente 4 foi analisada.
- **Rota fixa no Android**: o mapa do Android é sorteado, sem semente, então as rotas de vitória da semente 4 (seção 3, passo 9) não podem ser repetidas lá. No emulador, foram jogados só os primeiros turnos; a partida inteira foi jogada no celular, num mapa sorteado.
- **Servidor**: não mudou e não foi publicado. O envio de uma vitória do modo Perseguição ao ranking global foi testado só numa rede Wi-Fi de casa (passo 11).

## 6. Limitações e próximos passos (8.6)

1. **O ranking mistura os modos.** Uma vitória no modo Perseguição vai para o mesmo ranking (local e global) que uma do modo clássico, sem indicação. Resolver exigiria mudar o servidor (um campo `modo` na partida, validado como a dificuldade, e um filtro no `GET /api/ranking`) e o ranking local.
2. **Perseguidores se juntam.** Dois perseguidores na mesma casa andam juntos para sempre. Uma regra de desvio (não entrar na casa de outro inimigo) exigiria passar ao movimento a posição dos outros inimigos.
3. **Perseguidores atravessam asteroides e passageiros**, como os inimigos clássicos. Um caminho que contorna obstáculos (busca em largura no mapa) deixaria o perseguidor mais esperto, e o jogo mais difícil.
4. **A escolha não é lembrada.** Cada Nova missão começa em Clássicos. A porta `ArmazemDeTexto` da Fase 6 permitiria guardar a escolha nas Preferences.
5. **Só um comportamento novo.** Com o Strategy pronto, uma **patrulha** (vai e volta numa linha) ou uma **fuga** seriam uma classe cada, sem mexer no `Inimigo`; um modo "misto" (um perseguidor e os outros clássicos) seria só outra constante do `ModoDeJogo`.
6. **Telas 4:3** continuam sem faixa extra para os botões (herdado da Fase 6).
