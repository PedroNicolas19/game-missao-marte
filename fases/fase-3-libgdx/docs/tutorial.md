# Fase 3 — Tutorial da adaptação ao libGDX

Este documento explica como o Missão Marte saiu do console (Fase 2) e passou a rodar numa janela com libGDX, mantendo as regras do jogo. Os trechos de código, logs e saídas são deste projeto.

> **Ambiente da execução registrada:** Linux (Ubuntu 24.04, X11, Mesa 25.2.8 com OpenGL 4.6), Eclipse Temurin 17.0.21, Gradle 8.7 pelo wrapper, libGDX 1.12.1. **Repetida no Windows:** Windows 11 Home (10.0.26200), Eclipse Temurin 17.0.21.1, Gradle 8.7 pelo wrapper (seção 5.3).

---

## 1. Estado de origem e destino

### 1.1 Como era (Fase 2)

Um projeto Gradle de **módulo único** (`plugin application`). O jogo era lido do teclado com `Scanner` e desenhado com `System.out`. A classe `console.Main` montava as peças, e `TelaPartida` fazia um laço `while` que lia um comando, executava um turno e redesenhava o mapa em texto.

### 1.2 Como ficou (Fase 3)

Um projeto Gradle **multi-módulo**:

| Módulo | Papel | Depende de |
|---|---|---|
| `core` | o jogo inteiro: regras, casos de uso, ranking em arquivo e telas libGDX | `gdx` (API do libGDX) |
| `lwjgl3` | só o launcher da janela desktop | `core`, `gdx-backend-lwjgl3`, `gdx-platform:natives-desktop` |

Não há mais laço de leitura. O libGDX chama o jogo a cada quadro (`render`) e entrega as teclas por eventos (`InputProcessor.keyDown`).

### 1.3 Equivalências

| Fase 2 (console) | Fase 3 (libGDX) |
|---|---|
| `console.Main` (composition root) | `lwjgl3.Lwjgl3Launcher` |
| `AplicacaoConsole` (laço do menu) | `MissaoMarteJogo` (`Game`) + `TelaMenu` |
| `TelaPartida.jogar()` (lê nome, dificuldade, tamanho) | `TelaNovaPartida` (nome e dificuldade; mapa fixo de -5 a 5) |
| `TelaPartida.executar()` (laço de turnos) | `TelaPartida` (`keyDown` = um turno) |
| `TelaPartida.direcaoDaTecla(char)` | `TecladoParaAcao.converter(int)` → `Acao` |
| `TelaPartida.exibirEventos` (`System.out`) | `MensagensDoTurno.de(...)` → textos do painel |
| `RenderizadorMapa` (texto, `simboloEm`) | `TelaPartida.desenharFormas/desenharTextos` com `ShapeRenderer` e `BitmapFont`; símbolos vêm de `ObjetoRenderizavel` |
| `TelaRanking` (texto) | `TelaRanking` (tabela Top 5 + resumo da vitória) |
| `EntradaConsole` (`Scanner`) | `InputProcessor` de cada tela (`TelaBase extends InputAdapter`) |
| eixo y do texto (linha de cima = menor y) | `MapaGeometria` inverte o y para o libGDX |

### 1.4 Arquitetura antes e depois

Antes (Fase 2):

```mermaid
flowchart LR
    Main["console.Main<br/>(composition root)"] --> console
    Main --> infraestrutura
    console --> aplicacao
    console --> dominio
    infraestrutura -->|implementa RepositorioRanking| aplicacao
    aplicacao --> dominio
```

Depois (Fase 3):

```mermaid
flowchart LR
    subgraph lwjgl3 [módulo lwjgl3]
        Launcher["Lwjgl3Launcher<br/>(composition root)"]
    end
    subgraph core [módulo core]
        gdx --> aplicacao
        gdx --> dominio
        infraestrutura -->|implementa RepositorioRanking| aplicacao
        aplicacao --> dominio
    end
    Launcher --> gdx
    Launcher --> infraestrutura
    Launcher --> Backend[(gdx-backend-lwjgl3)]
    gdx --> GDX[(libGDX gdx)]
```

A regra de dependência continua apontando para dentro: `dominio` não conhece ninguém, `aplicacao` só conhece `dominio`, e o libGDX aparece apenas em `gdx` e `lwjgl3`. Conferência:

```text
$ grep -rln "com.badlogic" core/src/main/java | grep -v "/gdx/"
(nenhum resultado)
$ grep -rln "infraestrutura" core/src/main/java/br/unifor/missaomarte/aplicacao
(nenhum resultado)
```

---

## 2. Conceitos de libGDX aplicados

### 2.1 libGDX, backends e por que dois módulos

O libGDX é um framework Java para jogos 2D/3D. O código do jogo usa uma API comum (`Gdx.graphics`, `Gdx.input`, `SpriteBatch`...), e um **backend** implementa essa API em cada plataforma: LWJGL3 no desktop (janela via GLFW e OpenGL), Android, iOS e web.

Por isso o projeto tem dois módulos:

- `core` depende só de `com.badlogicgames.gdx:gdx`. Não sabe se está num PC ou num celular.
- `lwjgl3` traz o backend desktop e as bibliotecas nativas (`natives-desktop`). Tem uma classe só, que abre a janela.

Na Fase 6, o módulo `android` vai reaproveitar o mesmo `core`.

A versão fica num lugar só, no `build.gradle` da raiz:

```groovy
ext {
    gdxVersion = '1.12.1'
}
```

e os módulos sempre usam `$gdxVersion`. Ficamos com a **1.12.1**, a versão do referencial da disciplina, para não misturar mudanças de API com a migração. Testar a 1.14.x ficou como desafio opcional.

### 2.2 Ciclo de vida da aplicação e das telas

O backend chama, no `ApplicationListener` (nosso `MissaoMarteJogo extends Game`):

| Método | Quando | O que fazemos |
|---|---|---|
| `create()` | uma vez, com o contexto OpenGL pronto | cria câmera, `FitViewport`, `SpriteBatch`, `ShapeRenderer`, fonte e abre o menu |
| `resize(w, h)` | logo após o `create()` e sempre que a janela muda de tamanho | repassa à tela atual |
| `render()` | a cada quadro (60 por segundo com vsync) | `Game` chama `render(delta)` da tela atual |
| `pause()` | janela minimizada; e no desktop **antes do `dispose()`** ao fechar | repassa à tela |
| `resume()` | janela restaurada | repassa à tela |
| `dispose()` | ao fechar | descarta a tela atual e os recursos do jogo |

Cada `Screen` tem o próprio ciclo: `show()` quando vira a tela atual, `resize`, `render`, `pause`, `resume`, `hide()` quando deixa de ser a atual e `dispose()`. Todas as telas registram essas chamadas com `Gdx.app.log`. O código fica uma vez só, em `TelaBase`.

**Log real ao abrir o jogo:**

```text
[MissaoMarteJogo] create()
[TelaMenu] show()
[TelaMenu] resize(800, 600)
[MissaoMarteJogo] resize(800, 600)
[TelaMenu] resize(800, 600)
```

O `resize` do menu aparece **duas vezes**. O primeiro vem de dentro do `create()`: `Game.setScreen` chama `show()` e em seguida `resize()` da nova tela com o tamanho atual. O segundo vem do backend, que depois do `create()` chama `resize()` no `ApplicationListener`, e o `Game` repassa à tela.

**Log real de uma troca de telas** (menu → nova missão → partida):

```text
[TelaMenu] hide()
[TelaNovaPartida] show()
[TelaNovaPartida] resize(800, 600)
[TelaMenu] dispose()
[TelaNovaPartida] hide()
[TelaPartida] show()
[TelaPartida] resize(800, 600)
[TelaNovaPartida] dispose()
```

O `dispose()` da tela antiga vem do nosso `MissaoMarteJogo.trocarTela`, porque o `Game.setScreen` só chama `hide()`.

**Log real ao redimensionar, minimizar e restaurar:**

```text
[MissaoMarteJogo] resize(1100, 600)
[TelaMenu] resize(1100, 600)
[MissaoMarteJogo] pause()
[TelaMenu] pause()
[MissaoMarteJogo] resume()
[TelaMenu] resume()
```

**Log real ao fechar a janela** (botão fechar, depois de redimensionar):

```text
[MissaoMarteJogo] pause()
[TelaMenu] pause()
[MissaoMarteJogo] dispose()
[TelaMenu] hide()
[TelaMenu] dispose()
```

No desktop, `pause()` sempre vem antes de `dispose()`. O mesmo acontece ao sair pela opção `4` do menu (`Gdx.app.exit()`). O `hide()` da tela é chamado por `Game.dispose()`, e o `dispose()` dela pelo nosso `MissaoMarteJogo.dispose()`.

### 2.3 `Game` × `Screen` e o padrão State

`Game` é um `ApplicationListener` que guarda **uma tela atual** e repassa a ela `render`, `resize`, `pause` e `resume`. Cada `Screen` reage ao teclado de um jeito e decide qual é a próxima tela:

```java
// TelaMenu.keyDown
case Keys.NUM_1:
    jogo.trocarTela(new TelaNovaPartida(jogo));
```

Isso é o padrão **State**. O contexto (`MissaoMarteJogo`) delega o comportamento ao estado atual (a `Screen`), e os estados fazem as transições trocando o estado do contexto. Assim o `MissaoMarteJogo` não tem nenhum `if (telaAtual == MENU)`.

### 2.4 Câmera e viewport

- A **câmera** (`OrthographicCamera`) define que parte do "mundo" aparece. Usamos um mundo de 800 x 600 unidades, que são os pixels do desenho.
- O **viewport** liga o mundo à janela real. O `FitViewport(800, 600, camera)` escala o mundo para caber na janela **sem distorcer** e deixa faixas nas sobras.

A cada `resize` atualizamos o viewport:

```java
// TelaBase.resize
jogo.getViewport().update(largura, altura, true); // true centraliza a câmera
```

e, antes de desenhar, aplicamos o viewport e passamos `camera.combined` aos dois desenhistas:

```java
// TelaBase.render
viewport.apply();
Matrix4 projecao = viewport.getCamera().combined;
formas.setProjectionMatrix(projecao);
...
batch.setProjectionMatrix(projecao);
```

Janela redimensionada para 1100 x 600: o mundo continua 4:3, centralizado, e o resto fica preto.

![Janela redimensionada](img/janela-redimensionada.png)

### 2.5 Jogo por turnos desenhando a cada quadro

O libGDX chama `render()` cerca de 60 vezes por segundo, mas o Missão Marte é por turnos. A solução é separar as duas coisas:

- `render()` **só desenha** o estado atual da `Missao`. Desenhar o mesmo estado várias vezes não muda nada.
- O estado **só muda** em `keyDown`, quando uma tecla vira uma `Acao`:

```java
// TelaPartida.keyDown
Acao acao = TecladoParaAcao.converter(tecla);
if (acao == Acao.INVALIDA) {
    return false; // tecla sem ação: nada muda e nenhum turno é gasto
}
List<Evento> eventos = acao.executarEm(partida);
```

Por isso o `delta` (tempo entre quadros) não é usado. Na Fase 4, as animações vão usá-lo para interpolar o movimento entre dois turnos.

### 2.6 Recursos que precisam de `dispose()`

`SpriteBatch`, `ShapeRenderer` e `BitmapFont` (cuja textura fica na memória de vídeo) não são liberados pelo coletor de lixo do Java. Eles são criados **uma vez** em `MissaoMarteJogo.create()`, compartilhados com as telas por getters, e liberados em `MissaoMarteJogo.dispose()`:

```java
batch.dispose();
formas.dispose();
fonte.dispose();
```

Câmera e viewport não guardam recursos nativos e não precisam de `dispose()`. As telas não criam recursos próprios, então o `dispose()` delas só registra a chamada. Nenhum desses objetos é criado dentro de `render()`.

---

## 3. Decisões de projeto

### 3.1 Ranking na camada de aplicação

O enunciado pede para mover `RankingRepository` e `RankingEntry` de `infrastructure` para `application` e criar um `RankingService`. **No nosso projeto isso já foi feito na Fase 1**: `RepositorioRanking` (interface) e `ServicoRanking` estão em `aplicacao`, `RegistroRanking` e a regra do Top 5 (`Ranking`) estão em `dominio`, e só a gravação em JSON (`RepositorioRankingJson`) fica em `infraestrutura`.

Por isso a `TelaRanking` e a `TelaMenu` (opção 3) reaproveitam o `ServicoRanking` sem copiar regra nenhuma. A aplicação depende da interface, e não do arquivo (inversão de dependência). Nesta fase acrescentamos `ServicoRankingRegrasTest`, que testa as regras pelo serviço com um repositório em memória.

### 3.2 Conversão de coordenadas numa classe separada

No jogo, `CIMA` é `y - 1`: a linha de menor y fica no topo, como no console. No libGDX o y cresce para cima. Se a conta ficasse espalhada pela tela, ela seria repetida em vários lugares e só poderia ser testada abrindo uma janela. A classe `MapaGeometria` faz a conversão sem depender do libGDX:

```java
float yTela(int y) {
    return base + (mapa.getMaxY() - y) * tamanhoCelula;
}
```

e o `MapaGeometriaTest` confere o x crescente, o y invertido e o centro da célula.

### 3.3 Teclas → ações fora das telas

`TecladoParaAcao` converte o código da tecla em `Acao`, e `Acao` (na aplicação) sabe se executar na `Partida`. Assim:

- a tela não tem regra e nem um `switch` de movimento;
- a conversão é testada sem janela (`Input.Keys` são só constantes `int`);
- na Fase 6, os botões de toque vão produzir as mesmas `Acao` sem mudar `Partida` nem `Missao`.

### 3.4 Símbolos vindos do próprio objeto

Na Fase 2 o `RenderizadorMapa` tinha os símbolos `'@'`, `'#'`, `'X'` e `'L'` escritos no código. Nesta fase criamos a interface `ObjetoRenderizavel` (`getPosicao()` e `getSimbolo()`) no domínio. `Nave`, `Passageiro`, `Asteroide` e `Inimigo` a implementam, e `PlataformaDePouso` dá um símbolo à plataforma. A tela desenha qualquer objeto da mesma forma, e um tipo novo aparece sem mudar a tela (aberto/fechado). As cores e os nomes da legenda continuam na interface (`EstiloDoMapa`), porque são decisão de aparência.

Quando dois objetos ocupam a mesma casa, a tela monta a lista na ordem plataforma → asteroides → inimigos → passageiros → nave, e o último a ocupar a casa é o desenhado. Por isso a nave fica sempre por cima.

### 3.5 Padrões usados

| Padrão | Onde | Observação |
|---|---|---|
| **State** | `MissaoMarteJogo` + `Screen` | segue o padrão: o contexto delega ao estado atual, e os estados escolhem o próximo |
| **Template Method** | `TelaBase` | `show`, `render`, `resize`, `hide` e `dispose` são `final` e fazem os passos comuns; as telas preenchem `desenharFormas`, `desenharTextos` e `keyDown` |
| **Command** | `Acao.executarEm(Partida)` | cada constante encapsula uma ação executável; `INVALIDA` é o "comando nulo" |
| **Injeção de dependência / composition root** | `Lwjgl3Launcher` → `MissaoMarteJogo(fabrica, servicoRanking, relogio)` | o jogo recebe as dependências e não as cria |
| **Pure Fabrication** (GRASP) | `MapaGeometria`, `MensagensDoTurno`, `TecladoParaAcao` | classes que não existem no domínio e foram criadas para isolar uma responsabilidade testável |
| **Information Expert** (GRASP) | `getSimbolo()` em cada objeto | quem sabe o símbolo é o próprio objeto |
| *Parece, mas não é* **Adapter** | `TelaBase extends InputAdapter` | o `InputAdapter` do libGDX é só uma classe com métodos vazios, para não implementar todos os métodos de `InputProcessor`. Não adapta uma interface a outra |
| *Parece, mas não é* **Adapter** | `TecladoParaAcao` | converte um `int` do libGDX em `Acao`, mas é só uma função de conversão: não implementa uma interface-alvo nem envolve um objeto adaptado |

### 3.6 Diferenças em relação ao enunciado (e por quê)

| Enunciado | Nosso projeto | Motivo |
|---|---|---|
| Top 10 | **Top 5** | É a regra do jogo desde a Fase 0. O enunciado proíbe mudar regras |
| pacotes `br.edu.unifor.missaomarte.{domain, application, ...}` | `br.unifor.missaomarte.{dominio, aplicacao, infraestrutura, gdx}` | São os pacotes das Fases 1 e 2. Renomear quebraria a comparação por hash |
| `Random` injetado no jogo | `Random` injetado na `FabricaMissao`, e um `Clock` no jogo | A fábrica já recebia o `Random` desde a Fase 1, e a `Partida` usa o `Clock` para medir o tempo |
| painel com "entregues/total" | "A bordo x/5" e "Resgatados x/total" | No nosso jogo não há desembarque: os passageiros ficam a bordo até a nave voltar à plataforma |
| colisão tira vida **e pontos** | colisão tira só a vida (o movimento custa 1 ponto) | Regra da Fase 0, mantida |
| embarcar com `E` | `E` ou `C` | `C` era a tecla do console |
| tamanho do mapa | fixo em 5 (de -5 a 5) | O console perguntava o tamanho; a fase pede 11 x 11 |

---

## 4. Passo a passo

1. **Branch da fase** a partir da Fase 2, trazendo também o que estava na `main`:
   ```bash
   git switch -c fase3/libgdx origin/fase2/gradle
   git merge origin/main
   ```
2. **Pasta nova** `fases/fase-3-libgdx` com o wrapper, o `.gitignore` e o `.gitattributes` copiados da Fase 2. As fases anteriores não foram tocadas.
3. **Cópia dos fontes** de `dominio`, `aplicacao`, `infraestrutura` e dos 36 testes para `core/src/...`, sem o pacote `console`.
4. **Build multi-módulo**: `settings.gradle` com `include 'core', 'lwjgl3'`; `build.gradle` da raiz com `gdxVersion` e a configuração comum (`subprojects`); `core` com `java-library` e `api gdx`; `lwjgl3` com `application`, backend e nativos, `run` com `workingDir = rootProject.projectDir` e `-XstartOnFirstThread` só no macOS.
5. **Primeiro build** (`./gradlew clean build`): os 36 testes da Fase 2 passaram **sem mudar nenhum `import`**, porque os pacotes continuaram os mesmos.
6. **Domínio**: `ObjetoRenderizavel` e `PlataformaDePouso`; `implements ObjetoRenderizavel` em `Nave`, `Passageiro`, `Asteroide` e `Inimigo`.
7. **Aplicação**: `Acao` (Command).
8. **Pacote `gdx`**: `MissaoMarteJogo`, `TelaBase`, as quatro telas, `TecladoParaAcao`, `MapaGeometria`, `MensagensDoTurno` e `EstiloDoMapa`; e o `Lwjgl3Launcher`.
9. **Execução** com `./gradlew :lwjgl3:run --console=plain` e o roteiro da seção 5.3. As teclas foram enviadas por script (XTEST) a um servidor X aninhado (Xephyr), e o teste de redimensionar, minimizar e fechar foi feito na área de trabalho normal. No Windows, o roteiro foi repetido com as teclas enviadas por script (`SendInput`) à janela do jogo (seção 5.3).
10. **Testes novos** e esta documentação.

### Problemas reais encontrados

| Problema | Causa | Solução |
|---|---|---|
| Mensagem "Boa missão! Resgate todos e volte à..." cortada na borda direita da janela | `BitmapFont.draw` sem largura não quebra linha, e o painel tem só 225 px | `TelaBase.escreverComQuebra` usa `GlyphLayout` com largura-alvo e `wrap = true`; o painel desconta a altura de cada mensagem |
| Ao redimensionar, as faixas do `FitViewport` não apareciam: a janela inteira tinha a cor de fundo, e não dava para ver que a proporção se mantinha | `ScreenUtils.clear(FUNDO)` pinta a janela toda, inclusive as sobras | Limpar com preto e pintar o fundo só no retângulo do mundo (0, 0, 800, 600) com o `ShapeRenderer` |
| `AcaoTest.embarcarUsaARegraDaMissao` falhou com `IllegalStateException: A missão já terminou: CUMPRIDA` | O teste usava uma missão sem passageiros: com a nave na plataforma e ninguém na superfície, a regra da Fase 0 dá a missão por cumprida no primeiro turno | O teste passou a ter um passageiro longe da nave. A regra **não** foi alterada |
| Suspeita: o `'1'` do menu chegaria em `keyTyped` à tela de nome e viraria a primeira letra | Troca de tela dentro de `keyDown`, com o caractere vindo num evento separado | Testamos sem nenhuma proteção: o nome ficou vazio. No backend LWJGL3/GLFW o problema não ocorreu nem no X11 nem no Windows, então não colocamos código para ele |
| Gradle 8.7 falha com JDK 26 (`Unsupported class file major version 70`) | O Gradle 8.7 não roda em JDKs tão novos | Rodar com `JAVA_HOME` apontando para o JDK 17 (mesmo caso da Fase 2) |
| Acentos quebrados no log do terminal do Windows: `missÒo abortada pelo piloto` (página de código 850, a padrão) e `miss�o abortada pelo piloto` com `chcp 65001` | A JVM do jogo grava o log em Windows-1252 (o `ã` sai como o byte `E3`), que não é nem a página 850 nem UTF-8 | Não resolvido: o `chcp 65001` não basta. Afeta só o log no terminal; na janela do jogo todos os textos aparecem com acento certo |

---

## 5. Testes e evidências

### 5.1 O que cada teste cobre

| Classe | Testes | O que verifica |
|---|---:|---|
| `aplicacao.AcaoTest` | 5 | `CIMA` faz y - 1 e custa 1 ponto; as quatro direções; embarcar com e sem passageiro; `INVALIDA` não muda nada e não é turno; `SAIR` aborta |
| `aplicacao.ServicoRankingRegrasTest` | 4 | zero ou negativo não entra; ordem decrescente; com a lista cheia, empatar com o pior não entra e superar entra (o pior sai); limpar |
| `dominio.ObjetoRenderizavelTest` | 2 | os símbolos `@ P E T # X L` são os mesmos do console; a plataforma fica na origem |
| `gdx.TecladoParaAcaoTest` | 5 | WASD, setas, `E`/`C`, `Q`/`Esc` e teclas desconhecidas |
| `gdx.MapaGeometriaTest` | 4 | x crescente, y invertido (`CIMA` aparece mais alto), centro da célula, lado do mapa |
| `gdx.MensagensDoTurnoTest` | 4 | ordem das mensagens, posição da plataforma, todo `TipoEvento` tem texto, turno sem eventos |
| 10 classes da Fase 2 | 36 | regras do domínio, fábrica, partida, serviço e repositório JSON (sem alteração) |

Nenhum teste abre janela ou usa OpenGL. Os testes do pacote `gdx` só usam constantes de `Input.Keys` e classes Java puras.

### 5.2 `gradlew --version` e `gradlew clean build`

```text
$ ./gradlew --version
------------------------------------------------------------
Gradle 8.7
------------------------------------------------------------
...
JVM:          17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)
```

```text
$ ./gradlew clean build --console=plain
> Task :core:clean
> Task :lwjgl3:clean
> Task :core:compileJava
...
> Task :core:test
...
> Task :lwjgl3:compileJava
...
> Task :lwjgl3:build

BUILD SUCCESSFUL in 8s
11 actionable tasks: 11 executed
```

Testes executados, por classe (relatórios em `core/build/test-results/test`): **60 testes em 16 classes, nenhuma falha.**

```text
  5 aplicacao.AcaoTest                   2 dominio.ObjetoRenderizavelTest
  6 aplicacao.FabricaMissaoTest          3 dominio.PosicaoTest
  3 aplicacao.PartidaTest                2 dominio.RankingTest
  4 aplicacao.ServicoRankingRegrasTest   4 gdx.MapaGeometriaTest
  2 aplicacao.ServicoRankingTest         4 gdx.MensagensDoTurnoTest
  2 dominio.DificuldadeTest              5 gdx.TecladoParaAcaoTest
  1 dominio.InimigoTest                  4 infraestrutura.RepositorioRankingJsonTest
  8 dominio.MissaoTest
  5 dominio.NaveTest
```

### 5.3 Roteiro de validação

| # | Passo | Resultado |
|---|---|---|
| 1 | `gradlew --version` | Gradle 8.7, JVM 17.0.21 |
| 2 | `gradlew clean build` | `BUILD SUCCESSFUL`, 60 testes |
| 3 | `gradlew :lwjgl3:run` | janela aberta; log com `create()`, `show()` e `resize()` do menu (seção 2.2) |
| 4 | Menu | opções 1 a 4; a opção 3 apagou o `ranking.json` e mostrou "Ranking apagado." |
| 5 | Nova missão | nome digitado, `Backspace` apagou a última letra, `←` mudou para Fácil; sem nome, o piloto vira "Piloto Anônimo"; `Esc` volta ao menu |
| 6 | Partida | `W` subiu a nave **na tela**; `z` e `p` não geraram turno (o primeiro turno registrado foi `CIMA -> movimentos=1`) |
| 7 | Embarque | numa casa vazia: "Nenhum passageiro nesta posição." (movimentos continuam 0, como no console); numa casa com passageiro: "Dr. Silva embarcou! +10 pontos" |
| 8 | Indicadores | ao final, "A bordo 4/5", "Resgatados 4/4", "Restantes no mapa 0" |
| 9 | Colisão | contra o asteroide e o inimigo: vida -1; os pontos caíram só 1 pelo movimento (regra da Fase 0) |
| 10 | Vitória, ranking e derrota | vitória com 44 pontos gravada **uma vez** no ranking; derrota ao perder as 3 vidas |
| 11 | Redimensionar e minimizar | proporção mantida com faixas; log com `resize`, `pause` e `resume` |
| 12 | Fechar | `pause()` antes de `dispose()` |
| 13 | `ranking.json` | criado em `fases/fase-3-libgdx/` |
| 14 | `com.badlogic` | só em `gdx` e `lwjgl3` (seção 1.4) |
| 15 | Fases anteriores | intactas (seção 5.5) |

Trecho real do log da partida vencida (dificuldade Fácil):

```text
[TelaPartida] EMBARCAR -> movimentos=0 pontos=30 vidas=3 status=EM_ANDAMENTO
[TelaPartida] ESQUERDA -> movimentos=1 pontos=29 vidas=3 status=EM_ANDAMENTO
[TelaPartida] ESQUERDA -> movimentos=2 pontos=28 vidas=3 status=EM_ANDAMENTO
[TelaPartida] EMBARCAR -> movimentos=2 pontos=38 vidas=3 status=EM_ANDAMENTO
[TelaPartida] CIMA -> movimentos=3 pontos=37 vidas=3 status=EM_ANDAMENTO
[TelaPartida] CIMA -> movimentos=4 pontos=36 vidas=2 status=EM_ANDAMENTO
...
[TelaPartida] ESQUERDA -> movimentos=36 pontos=44 vidas=2 status=CUMPRIDA
[TelaPartida] vitória registrada no ranking: entrouNoTop=true
```

No movimento 4, o inimigo andou para a casa da nave (vidas 3 → 2). O `ranking.json` gerado:

```json
[{"name":"ana","score":44,"dificuldade":"FACIL","passageirosColetados":4,"dataHora":"2026-11-24 16:15:23","tempoJogo":43}]
```

Trecho real do log da derrota (dificuldade Médio, batendo três vezes no mesmo asteroide):

```text
[TelaPartida] ESQUERDA -> movimentos=4 pontos=16 vidas=2 status=EM_ANDAMENTO
[TelaPartida] DIREITA -> movimentos=5 pontos=15 vidas=2 status=EM_ANDAMENTO
[TelaPartida] ESQUERDA -> movimentos=6 pontos=14 vidas=1 status=EM_ANDAMENTO
[TelaPartida] DIREITA -> movimentos=7 pontos=13 vidas=1 status=EM_ANDAMENTO
[TelaPartida] ESQUERDA -> movimentos=8 pontos=12 vidas=0 status=FRACASSADA
```

**Repetição no Windows (01/12/2026).** Windows 11 Home (10.0.26200), Eclipse Temurin 17.0.21.1, Gradle 8.7 pelo wrapper. As teclas foram enviadas por script (`SendInput`) à janela do jogo, e cada passo foi conferido por captura de tela e pelo log:

- `gradlew clean build`: `BUILD SUCCESSFUL`, 60 testes, nenhuma falha.
- Menu: a opção 3 mostrou "Ranking apagado."; a 2, "Nenhuma missão registrada ainda.". Na tela de nova missão, o nome começou vazio depois do `1`, o `Backspace` apagou a última letra, as setas trocaram a dificuldade (Médio → Fácil → Médio → Difícil) e o `Esc` voltou ao menu.
- Partida de derrota (Fácil): `W` subiu a nave e custou 1 ponto; `Z` não gerou turno; `E` numa casa vazia foi turno sem custo; `E` na casa da Eng. Rosa deu +15 pontos. A nave entrou no asteroide (vidas 3 → 2) e ficou parada em cima dele com dois `E` (2 → 1 → 0): GAME OVER, e o `Enter` voltou ao menu.
- Partida de vitória (Fácil): 4 passageiros, uma colisão com o inimigo no caminho, 44 pontos em 36 movimentos e 29 segundos. O `Enter` mostrou o ranking com o resumo e "Parabéns! Você entrou para o Top 5!", e o `ranking.json` foi criado em `fases/fase-3-libgdx/`.
- Janela: redimensionada para 1182 x 593 e para 622 x 853, com faixas pretas nas laterais e depois em cima e embaixo. Depois minimizada, restaurada e fechada pela mensagem `WM_CLOSE` (a mesma do botão X):

```text
[MissaoMarteJogo] resize(1182, 593)
[TelaMenu] resize(1182, 593)
[MissaoMarteJogo] resize(622, 853)
[TelaMenu] resize(622, 853)
[MissaoMarteJogo] resize(0, 0)
[TelaMenu] resize(0, 0)
[MissaoMarteJogo] pause()
[TelaMenu] pause()
[MissaoMarteJogo] resize(622, 853)
[TelaMenu] resize(622, 853)
[MissaoMarteJogo] resume()
[TelaMenu] resume()
[MissaoMarteJogo] pause()
[TelaMenu] pause()
[MissaoMarteJogo] dispose()
[TelaMenu] hide()
[TelaMenu] dispose()
```

No Windows, minimizar também gera um `resize(0, 0)` antes do `pause()`. Na janela, todos os textos aparecem com acento certo; no log do terminal, não (seção 4).

### 5.4 Telas

| | |
|---|---|
| ![Início da partida](img/partida-inicio.png) | ![Todos a bordo](img/partida-todos-a-bordo.png) |
| Início da partida, depois de embarcar numa casa vazia | Todos a bordo: o painel pede a volta à plataforma |
| ![Vitória](img/vitoria.png) | ![Ranking após a vitória](img/ranking-apos-vitoria.png) |
| Missão cumprida | Ranking com o resumo da partida |
| ![Game over](img/game-over.png) | ![Menu após limpar](img/menu-ranking-limpo.png) |
| Derrota: a nave (por cima do asteroide) sem vidas | Menu depois da opção 3 |

### 5.5 Fontes copiados e fases anteriores

Comparação do conteúdo de cada arquivo de `core/src` com o mesmo caminho em `fase-2-gradle/src`:

| Situação | Arquivos |
|---|---|
| **Idênticos** (21 do jogo + 12 de teste) | `aplicacao`: `FabricaMissao`, `FalhaNoRankingException`, `Partida`, `RepositorioRanking`, `ResultadoRegistro`, `ResumoPartida`, `ServicoRanking` · `dominio`: `Astronauta`, `Dificuldade`, `Direcao`, `Engenheiro`, `Evento`, `Mapa`, `Missao`, `Posicao`, `Professor`, `Ranking`, `RegistroRanking`, `StatusMissao`, `TipoEvento` · `infraestrutura`: `RepositorioRankingJson` · todos os testes da Fase 2 e `DadosDeTeste` |
| **Alterados** (4) | `Nave`, `Passageiro`, `Asteroide`, `Inimigo`: só `implements ObjetoRenderizavel`, `@Override` e o método `getSimbolo()` (`@`, `#`, `X`; `Passageiro` já tinha). Nenhuma regra mudou (seção 3.4) |
| **Novos** | `dominio.ObjetoRenderizavel`, `dominio.PlataformaDePouso`, `aplicacao.Acao`, o pacote `gdx` e os 6 testes novos |
| **Não copiados** | o pacote `console` (continua na Fase 2) |

Exemplo de hash (SHA-256, 16 primeiros caracteres) do arquivo com as regras do turno, igual nas duas fases:

```text
78752ad7f46b2c80  fase-2-gradle/src/main/java/br/unifor/missaomarte/dominio/Missao.java
78752ad7f46b2c80  fase-3-libgdx/core/src/main/java/br/unifor/missaomarte/dominio/Missao.java
```

O `git status` antes dos commits mostrava só a pasta nova `fases/fase-3-libgdx/` e o `README.md` da raiz. Nada mudou em `fase-0-inicial`, `fase-1-refatoracao` ou `fase-2-gradle`.

---

## 6. Limitações e próximos passos

| Limitação | Próximo passo |
|---|---|
| Visual simples: retângulos coloridos com uma letra | **Fase 4**: sprites para nave, passageiros, asteroides, inimigos e plataforma |
| Sem som | **Fase 4**: efeitos de embarque, colisão, vitória e derrota (`Sound`/`Music`, com `dispose()`) |
| Sem animação: a nave "salta" de casa em casa | **Fase 4**: interpolar o movimento usando o `delta` do `render` |
| A legenda lista só os tipos ainda no mapa (um tipo de passageiro some quando o último embarca) | **Fase 4**: legenda/HUD fixos com os ícones dos sprites |
| A fonte padrão é um bitmap de 15 px; ampliada para os títulos (escala 2), fica borrada | **Fase 4**: fonte própria (FreeType ou `.fnt` gerado) |
| O painel mostra só as mensagens do último turno | **Fase 4**: histórico curto de mensagens no HUD |
| Só teclado | **Fase 6**: botões de toque produzindo as mesmas `Acao` |
| Validação visual feita em Linux e Windows; o macOS só tem o build configurado | Rodar o roteiro da seção 5.3 no macOS antes da demo |
| Acentos quebrados no log do terminal do Windows (seção 4) | Investigar a codificação da saída da JVM no `run` do Gradle |
