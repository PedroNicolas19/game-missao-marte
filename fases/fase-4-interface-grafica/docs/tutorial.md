# Fase 4 — Tutorial da interface gráfica

Este documento mostra como a interface da Fase 3, feita de retângulos e texto, virou um jogo com sprites, animações, sons e HUD **sem mudar as regras**. Cada classe, arquivo e comando citado existe nesta pasta.

- Ponto de partida: `fases/fase-3-libgdx`, sem alterações (conferido por hash e `git status`).
- Versões: JDK 17, Gradle 8.7 (wrapper), libGDX 1.12.1 e JUnit 5.10.2. **Nenhuma dependência nova.**

---

## 1. Estado de origem e destino

### 1.1 Como era (Fase 3)

O mapa era uma grade de quadrados marrons. Cada objeto aparecia como um quadrado colorido com o símbolo do console por cima (`@`, `P`, `#`, `X`, `L`...). O painel lateral listava os indicadores em texto, sem imagens, animação nem som. A `TelaPartida` fazia tudo: desenho do mapa, painel e entrada. A cor de cada objeto era escolhida com `instanceof`, em `EstiloDoMapa`.

### 1.2 Como ficou (Fase 4)

![Partida com sprites](img/partida-inicio.png)

- Terreno marciano em cada casa e, por cima, plataforma, asteroides, passageiros, inimigos e nave, cada um com sua imagem.
- Nave que gira para a direção do último movimento, com o propulsor animado atrás. Plataforma e inimigos animados em laço.
- Deslizamento suave entre as casas, e segurar a tecla repete o movimento.
- Colisão com explosão, tremor, flash vermelho, nave piscando, texto "-1 vida" e som.
- Embarque com brilho, som e "+pontos". Entrega com brilho, faíscas, "Entregue!" e som.
- Música em laço, pausada na vitória e na derrota. Tecla `M` para o mudo.
- HUD com vidas, pontuação, tempo, som, vagas da nave, progresso do resgate e mensagens.
- Fundo espacial com Marte em todas as telas, nave animada no menu, tela de carregamento e pausa.

### 1.3 Equivalências

| Fase 3 | Fase 4 |
|---|---|
| Quadrado colorido + símbolo | Sprite escolhido pelo símbolo (`ImagemDoSimbolo`) |
| Cor por `instanceof` (`EstiloDoMapa`) | Removido: a imagem vem de `getSimbolo()` |
| Posição desenhada = casa lógica | `PosicoesVisuais` persegue a casa lógica a 12 casas/s |
| Uma tecla = um turno | Igual, e segurar repete (`RepeticaoDeTecla`) |
| Mensagens em texto no painel | Continuam, e o turno também devolve **ocorrências** (`ResultadoTurno`) para sons e efeitos |
| Colisão só como mensagem | Explosão, tremor, flash, piscar, texto e som (a regra continua no domínio) |
| Painel de texto | HUD com ícones, barra de progresso e painéis translúcidos (`Hud`) |
| `TelaPartida` desenha tudo | `DesenhistaDoMundo` desenha o mapa; `Hud` desenha o painel |
| Sem arquivos de mídia | `core/assets` + catálogo `Imagem`/`Som` + `Recursos` (AssetManager) |
| Fundo de cor única | `fundo.png` em todas as telas |
| Sem som | `TocadorDeSom` + `AtalhoDoSom` (tecla M central) |

### 1.4 Arquitetura antes e depois

A regra de dependência continua a mesma: as setas apontam para dentro, e só `gdx` e `lwjgl3` conhecem o libGDX.

**Antes (Fase 3):**

```mermaid
flowchart LR
    L[lwjgl3<br/>Lwjgl3Launcher] --> G
    subgraph core
      G[gdx<br/>MissaoMarteJogo, Telas,<br/>EstiloDoMapa, MapaGeometria]
      A[aplicacao<br/>Partida, Acao, ServicoRanking]
      D[dominio<br/>Missao, Nave, Evento...]
      I[infraestrutura<br/>RepositorioRankingJson]
      G --> A --> D
      I --> A
    end
    G -. libGDX .-> X[(com.badlogic)]
    L -. libGDX .-> X
```

**Depois (Fase 4):**

```mermaid
flowchart LR
    L[lwjgl3<br/>Lwjgl3Launcher<br/>semente, semaudio] --> G
    subgraph core
      subgraph G[gdx]
        T[Telas<br/>Carregamento, Menu, Partida, Pausa...]
        R[Recursos<br/>AssetManager]
        S[TocadorDeSom + AtalhoDoSom]
        W[DesenhistaDoMundo + Hud]
        P[sem libGDX:<br/>Imagem, Som, ImagemDoSimbolo,<br/>PosicoesVisuais, RepeticaoDeTecla,<br/>Tremor, EfeitoAnimado, TextoFlutuante]
        T --> W --> R
        T --> S --> R
        T --> P
        W --> P
      end
      A[aplicacao<br/>Partida.executar -> ResultadoTurno<br/>OcorrenciaTurno]
      D[dominio<br/>idêntico à Fase 3]
      I[infraestrutura<br/>idêntica à Fase 3]
      G --> A --> D
      I --> A
    end
    AS[(core/assets<br/>imagens, sons)] -. classpath .-> L
    G -. libGDX .-> X[(com.badlogic)]
```

---

## 2. Conceitos aplicados

### 2.1 PNG → Texture → TextureRegion → animação, e a sprite sheet

- O **PNG** é só um arquivo no disco.
- A **`Texture`** é essa imagem carregada na memória da placa de vídeo. Criá-la é caro, por isso o jogo cria cada uma uma única vez.
- A **`TextureRegion`** é um retângulo dentro de uma textura. Ela não copia pixels, só aponta para uma parte da imagem.
- Uma **sprite sheet** junta vários quadros num único arquivo. Aqui cada uma é uma **faixa horizontal** de quadros do mesmo tamanho: `inimigo.png` tem 256 x 64 e 4 quadros de 64 x 64. O `Recursos` recorta a faixa assim:

```java
TextureRegion[] linha = TextureRegion.split(textura, imagem.getLarguraQuadro(),
        imagem.getAlturaQuadro())[0];
if (imagem.isAnimada()) {
    animacoes.put(imagem, new Animation<>(imagem.getSegundosPorQuadro(), linha));
}
```

A **`Animation`** só escolhe qual quadro mostrar num instante. Para as animações em laço (plataforma, inimigo, propulsor), o `DesenhistaDoMundo` pede `recursos.quadroEmLaco(imagem, tempo)`, que chama `animacao.getKeyFrame(tempo, true)`. O `true` faz voltar ao primeiro quadro depois do último.

O tamanho de cada quadro e o número de quadros ficam no catálogo `Imagem` (enum sem libGDX), e o `AssetsTest` confere que cada arquivo tem largura = quadro x quantidade e altura = quadro.

### 2.2 AssetManager: por que `load()` só enfileira e por que não é estático

O `AssetManager` carrega e guarda os recursos pelo caminho. Em `Recursos.enfileirar()`, o `load()` **só põe o arquivo numa fila**. Nada pode ser usado ainda. O carregamento acontece aos poucos, a cada `update()`. Quem chama o `update()` é a `TelaCarregamento`, um pedaço por quadro, enquanto desenha a barra com `getProgress()`. Quando `update()` devolve `true`, o `Recursos` recorta as faixas e monta as animações. Pedir um asset antes disso lança exceção.

O gerenciador é um **campo de instância** de `Recursos`, criado pelo jogo em `create()`. Ele não é `static` porque, no Android (Fase 6), a aplicação pode ser destruída e recriada com um contexto OpenGL novo. Um gerenciador estático sobreviveria a isso, guardando texturas que não existem mais na placa de vídeo. Além disso, as telas não criam nem liberam texturas: só pedem ao `Recursos`.

### 2.3 `Sound` × `Music`, e por que os dois precisam de `dispose()`

- **`Sound`**: o arquivo inteiro fica decodificado na memória e pode tocar várias vezes ao mesmo tempo. Serve para efeitos curtos (mover, embarcar, colisão...).
- **`Music`**: o arquivo é lido aos poucos enquanto toca (streaming). Serve para a música de fundo, que é longa e toca em laço.

Os dois seguram memória nativa e canais do dispositivo de som que o coletor de lixo do Java não libera. Por isso precisam de `dispose()`. Aqui quem libera é o `AssetManager`, num único `recursos.dispose()` chamado pelo `MissaoMarteJogo.dispose()`. Nenhuma tela libera um asset sozinha, porque liberar à mão algo que o `AssetManager` carregou o deixaria com uma referência inválida.

### 2.4 Posição visual separada da lógica

A regra é instantânea: o turno muda a casa da nave de uma vez. Se a tela desenhasse direto a casa lógica, a nave "teletransportaria". O `PosicoesVisuais` guarda, para cada objeto, uma posição de desenho em casas com fração. A cada quadro, essa posição anda em linha reta até a casa lógica, a 12 casas por segundo, sem passar do alvo:

```java
float distancia = (float) Math.sqrt(dx * dx + dy * dy);
if (distancia <= passo) { ponto = alvo; } else { ponto += direção * passo; }
```

- Os objetos ficam num `IdentityHashMap`, que compara por identidade e não por `equals`. Assim nada muda no domínio, e dois objetos iguais (dois `record` com a mesma posição) continuam separados.
- Um objeto novo começa na própria casa, sem deslizar. Quem some do mapa (passageiro embarcado) é esquecido.
- A conversão de casa fracionária para pixels usa a `MapaGeometria`, que ganhou versões `float` de `xTela`, `yTela`, `centroX` e `centroY`. O eixo y continua invertido.
- A lógica **nunca espera o desenho**: duas teclas rápidas processam dois turnos na hora, e o desenho só passa a perseguir a casa mais nova.

![Nave deslizando entre duas casas](img/deslizando.png)

### 2.5 HUD, e por que é desenhado depois do mundo

O HUD (*heads-up display*) é a camada de informações por cima do jogo: vidas, pontos, tempo, vagas e mensagens. A `TelaBase.render()` desenha sempre na mesma ordem:

1. `SpriteBatch`: fundo e mundo (sprites);
2. `ShapeRenderer`, com a mistura (*blending*) ligada: painéis translúcidos, barra de progresso e flash vermelho;
3. `SpriteBatch`: ícones e textos do HUD.

O que é desenhado depois fica por cima, por isso o HUD vem por último e nunca é coberto por um sprite. O `Hud` só **lê** a `Partida` e a `Missao`: não tem nenhum método que mude o jogo. Os painéis só aparecem translúcidos porque a mistura é ligada antes:

```java
Gdx.gl.glEnable(GL20.GL_BLEND);
Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
formas.begin(ShapeRenderer.ShapeType.Filled);
...
formas.end();
Gdx.gl.glDisable(GL20.GL_BLEND);
```

O `SpriteBatch` e o `ShapeRenderer` usam a mesma projeção (`camera.combined`) e nunca ficam abertos ao mesmo tempo.

### 2.6 Por que a colisão não usa `Intersector`

No material de referência, a nave e o asteroide andam em tempo real com coordenadas contínuas. A colisão é a interseção de formas (`Circle`, `Rectangle`) testada com `Intersector` a cada quadro. Aqui o jogo é **por turnos e em casas**, e a colisão é uma **regra do domínio**: depois de cada turno, `Missao` verifica se a nave está na mesma casa de um asteroide ou inimigo (`colideCom(posicao)`). Isso decide vidas, derrota e o que vai para o ranking.

Se a tela testasse colisão com `Intersector` sobre as posições visuais, ela teria uma **segunda regra de colisão**. Como o desenho desliza, as duas regras discordariam: o sprite da nave cruza a borda de um inimigo no meio do deslizamento, mas a regra só olha a casa final. A tela mostraria uma explosão onde o jogo não tirou vida, ou o contrário. Por isso a Fase 4 só adiciona a **resposta** à colisão que o domínio já decidiu.

### 2.7 Por que o turno passou a trazer ocorrências

Para tocar o som certo, a tela precisaria saber o que aconteceu. Ler as mensagens de texto ("Colisão! Vidas restantes: 2") seria frágil e poria regra na tela. O nosso domínio já devolvia `List<Evento>` desde a Fase 1, mas esses eventos descrevem a regra (nave cheia, retorne à plataforma...) e não dizem se a nave andou. Como o `dominio` precisa ficar idêntico ao da Fase 3, a tradução ficou na **aplicação**:

- `OcorrenciaTurno` (enum): `MOVIMENTO`, `EMBARQUE`, `ENTREGA`, `COLISAO`, `VITORIA`, `DERROTA`;
- `ResultadoTurno` (record): os eventos do domínio, para as mensagens, e as ocorrências, para sons e efeitos;
- `Partida.executar(Acao)`: executa a ação, compara a posição da nave antes e depois e traduz os eventos.

A tela só faz um `switch` sobre as ocorrências (`TelaPartida.reagir`) e toca o som e cria o efeito de cada uma. Nenhuma decisão de regra fica nela.

---

## 3. Decisões de projeto

### 3.1 Origem dos assets e licenças

As imagens e os sons são **parte do Kenney (CC0, domínio público) e parte feitos por código** no `tools/GeradorDeAssets.java`. A tabela completa, arquivo por arquivo, está em [CREDITOS.md](../CREDITOS.md).

- **Kenney:** nave, asteroide, disco voador, chamas do propulsor, estrela do brilho, ícone de vida, céu do fundo e os 7 efeitos sonoros. Os originais estão em `tools/kenney/`, com o `License.txt` de cada pacote.
- **Gerados por código:** terreno, plataforma, os três passageiros, imagem genérica, explosão, faíscas, ícones de vaga e a música. O Kenney não tem passageiros nesse estilo nem música em laço, só vinhetas curtas. O gerador usa sementes fixas, então gera sempre os mesmos arquivos.

O gerador também monta as faixas de quadros a partir dos originais do Kenney: o disco voador girado em 4 ângulos, a estrela crescendo e as chamas viradas para baixo.

### 3.2 Texturas na camada `gdx`, e não nas entidades

No material de referência, cada entidade guarda a própria `Texture`. Aqui o domínio não pode depender do libGDX: ele é testado sem janela, é usado pelo console da Fase 2 e, na Fase 5, será usado pelo servidor. Por isso nenhuma classe de domínio guarda textura, sprite ou som. A imagem é escolhida no `gdx` e as texturas ficam no `Recursos`.

### 3.3 Sprite pelo símbolo, e não por `instanceof`

A `ObjetoRenderizavel#getSimbolo()` já existia desde a Fase 3. O `ImagemDoSimbolo` é um mapa `símbolo → Imagem`. Um símbolo sem imagem cai na imagem genérica (`desconhecido.png`) em vez de quebrar o desenho.

- Com `instanceof`, cada tipo novo de passageiro exigiria mudar o código de desenho. Agora basta uma linha no mapa.
- O `EstiloDoMapa` da Fase 3, que usava `instanceof`, foi removido.

### 3.4 Atalho do som central, e a exceção da tela de nome

A tecla `M` é tratada por um único objeto, `AtalhoDoSom`, criado pelo jogo. A `TelaBase.show()` monta um `InputMultiplexer` com o atalho na frente da tela, então o `M` funciona em todas as telas sem nenhuma delas tratar a tecla.

A `TelaNovaPartida` sobrescreve `aceitaAtalhoDoSom()` para devolver `false`, porque lá o `M` é uma letra do nome do piloto. Sem essa exceção, digitar "Miguel" desligaria o som.

### 3.5 Padrões usados, e onde

| Padrão | Onde | Segue de fato? |
|---|---|---|
| **Template Method** | `TelaBase.render()` fixa a ordem (atualizar, fundo, mundo, formas, textos) e as telas implementam os passos | Sim |
| **State** | `MissaoMarteJogo` (`Game`) troca a tela atual; cada `Screen` trata a entrada do seu jeito | Sim |
| **Command** | `Acao.executarEm(partida)`, vindo da Fase 3; a repetição de tecla reexecuta o mesmo comando | Sim |
| **Facade** | `Recursos` esconde o `AssetManager`, o recorte das faixas e as animações atrás de `regiao`, `quadroEmLaco`, `som`, `musica` | Sim |
| **Injeção de dependência** | O launcher monta fábrica, serviço de ranking, relógio, `Random` (semente) e a opção de áudio e entrega ao jogo pelo construtor | Sim (manual, sem framework) |
| **Domain Event** | `OcorrenciaTurno` | **Parece, mas não é completo**: as ocorrências são devolvidas como valor de retorno, sem publicação nem assinantes (não há Observer). É um "resultado com fatos do turno" |
| **Flyweight** | Uma `TextureRegion` desenhada para todos os asteroides ou inimigos | **Parece**: o compartilhamento vem do próprio libGDX, não criamos fábrica de flyweights |

### 3.6 Adaptações ao enunciado (e por quê)

| Enunciado | Aqui | Por quê |
|---|---|---|
| `GameSession` e `ResultadoTurno` existentes | `Partida.executar` e `ResultadoTurno` novos, em `aplicacao` | O nosso projeto chama a sessão de `Partida` e não tinha `ResultadoTurno`; o resultado é aditivo e os 60 testes herdados passam sem alteração |
| Evento "Entrega: passageiros desembarcam na base" | `ENTREGA` sai junto com `VITORIA` | Na nossa regra (desde a Fase 0), todos desembarcam juntos ao acoplar na plataforma com todos a bordo. Não mudamos a regra |
| "Barra de progresso das entregas" | Barra de **resgate**: a bordo / total da dificuldade | Mesma razão: só há uma entrega, no fim |
| "Missão sem passageiros já nasce vencida" | Não se aplica: a nossa termina no fim do primeiro turno | Os testes usam um passageiro longe, como pede o enunciado |
| Texto de variação de pontos na colisão ("-6") | "-1 vida" | Na nossa regra a colisão tira vida, não pontos. O "+pontos" do embarque segue a regra de só aparecer quando a variação é maior que 1 |
| 39 testes herdados | 60 testes herdados | A nossa Fase 3 já tinha 60 |

---

## 4. Passo a passo

1. Cópia de `fases/fase-3-libgdx` para `fases/fase-4-interface-grafica`, sem `build/` nem `docs/`. A versão no `build.gradle` passou de `3.0` para `4.0`.
2. Escolha dos pacotes do Kenney (Space Shooter Remastered, antes chamado Redux, Interface Sounds, Sci-Fi Sounds, Music Jingles) e cópia só dos arquivos usados para `tools/kenney/`, com as licenças.
3. `tools/GeradorDeAssets.java`: compõe as imagens do Kenney, desenha as que faltavam com Java2D, copia os sons e sintetiza a música. Execução: `java tools/GeradorDeAssets.java`.
4. Conferência visual das imagens geradas (folha de contato de todas as imagens sobre o terreno) e ajustes (ver "Problemas reais").
5. Catálogo `Imagem`/`Som`, `Recursos` com `AssetManager` e `core/assets` no classpath do `lwjgl3` (`sourceSets.main.resources.srcDirs`).
6. Aplicação aditiva: `OcorrenciaTurno`, `ResultadoTurno`, `Partida.executar` e a duração que para no fim. Os 60 testes herdados continuaram passando.
7. Classes sem libGDX (`ImagemDoSimbolo`, `PosicoesVisuais`, `RepeticaoDeTecla`, `Tremor`, `Temporizador`, `EfeitoAnimado`, `TextoFlutuante`, `Efeitos`) e a versão `float` da `MapaGeometria`.
8. `TelaBase` em três camadas com mistura; `DesenhistaDoMundo`, `Hud`, `TocadorDeSom`, `AtalhoDoSom`; telas atualizadas; `TelaCarregamento` e `TelaPausa`.
9. Launcher com `-Dmissaomarte.semente` e `-Dmissaomarte.semaudio`, e a tarefa `run` repassando as propriedades `missaomarte.*`.
10. Execução do jogo com semente fixa, capturas de tela, roteiro de validação e testes novos.

### Problemas reais encontrados

| Problema | Causa | Solução |
|---|---|---|
| `gerenciador.load(caminho, som.isMusica() ? Music.class : Sound.class)` não compilou ("inference variable T has incompatible equality constraints Sound, Music") | O operador ternário mistura `Class<Music>` e `Class<Sound>`, e o genérico de `load(String, Class<T>)` não consegue escolher o `T` | Um `if` com uma chamada `load` para cada tipo |
| Um dos quatro quadros do propulsor apontava para cima e os outros para baixo | O `fire11.png` do Kenney é desenhado na orientação contrária à dos outros | Propulsor com 3 quadros (`fire01`, `fire04`, `fire05`) |
| O brilho do embarque virava uma mancha branca que cobria a nave | Estrela ampliada demais e opaca nos quadros do meio | Escala de 0,7 a 1,7 e transparência de 0,95 a 0,22 |
| O texto "Resgate: 0 de 5" ficava em cima da barra de progresso | Altura da barra calculada sem contar a linha de texto | Barra 18 px mais baixa |
| A caixa "MISSÃO CUMPRIDA!" cobria a plataforma, e o "Entregue!" e as faíscas não apareciam | Caixa centralizada no mapa, onde fica a plataforma (0,0) | Caixa na parte de baixo do mapa |
| Depois de um movimento comum, "Último turno:" ficava vazio | Movimento sem evento não gera mensagem | Texto "(nada a relatar)" |
| A tela de carregamento passava rápido demais para ser vista | Os 18 PNG e 8 sons carregam em poucos milissegundos | A tela fica pelo menos 0,6 s |
| O Kenney não tem música de fundo em laço | Os pacotes de música são vinhetas curtas | Música sintetizada pelo gerador (8 compassos, ~17 s) |

---

## 5. Testes e evidências

### 5.1 O que cada teste cobre

Nenhum teste abre janela, usa OpenGL ou toca áudio.

| Classe de teste | Testes | O que verifica |
|---|---|---|
| `PartidaOcorrenciasTest` | 13 | Cada ocorrência (movimento, embarque, colisão, nave destruída = colisão + derrota, pontuação zerada = derrota, entrega + vitória), borda do mapa sem `MOVIMENTO`, nenhuma ocorrência em comando inválido, em sair e em embarque sem passageiro, e a duração parada no fim (vitória e abortar), igual no HUD e no resumo |
| `RoteiroComSementeTest` | 1 | Semente 4, Médio: a sequência do roteiro dá 2 colisões e vitória com 58 pontos (desafio 6) |
| `AssetsTest` | 46 | Cada imagem do catálogo existe, é PNG válido e tem largura = quadro x quantidade e altura = quadro; cada imagem animada tem tempo por quadro; cada som existe e é Ogg Vorbis ou WAV PCM válido; existe uma única música; os créditos registram a licença |
| `ImagemDoSimboloTest` | 2 | Símbolo de cada objeto do domínio → imagem certa; símbolo desconhecido → imagem genérica |
| `PosicoesVisuaisTest` | 6 | Objeto novo na própria casa, desliza sem ultrapassar, linha reta na diagonal, lógica não espera o desenho, esquece quem sumiu, identidade e não igualdade |
| `RepeticaoDeTeclaTest` | 5 | Atraso, intervalo, no máximo uma repetição por chamada, reinício após parar, sem iniciar não repete |
| `TremorTest` | 3 | Tremor começa forte, cai pela metade na metade do tempo e termina em zero; deslocamento dentro da amplitude; temporizador do flash |
| `EfeitosTest` | 3 | Quadros distribuídos pela duração, remoção ao terminar, texto que sobe (y diminui) e fica transparente |
| `MapaGeometriaTest` | 6 | 4 da Fase 3 + coordenadas fracionárias em x e em y (invertido) |
| Herdados da Fase 3 | 56 | Os mesmos testes, sem alteração (o `MapaGeometriaTest` aparece na linha acima com os 4 antigos) |

### 5.2 `gradlew --version` e `gradlew clean build`

```text
$ ./gradlew --version
Gradle 8.7
JVM:          17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)
OS:           Linux 7.0.0-44-generic amd64

$ ./gradlew clean build
BUILD SUCCESSFUL
141 testes, 0 falhas (60 da Fase 3 + 81 novos)
```

### 5.3 Roteiro de validação

Executado no Linux, com JDK 17, num servidor X separado (Xephyr) e teclas enviadas por script. Para o áudio, o OpenAL rodou com o driver nulo: os sons carregam e "tocam" sem sair nas caixas de som.

| # | Passo | Resultado |
|---|---|---|
| 1 | `gradlew --version` | Gradle 8.7, JVM 17 ✔ |
| 2 | `gradlew clean build` | `BUILD SUCCESSFUL`, 141 testes ✔ |
| 3 | `gradlew :lwjgl3:run` | Janela abre; log `[Recursos] carregados: 18 imagens e 8 sons`; nenhuma exceção ✔ |
| 4 | Menu com fundo e nave animada; música; `M` | Fundo e nave flutuando ✔; `M` alterna (log `som desligado`/`som ligado`, HUD "Som: mudo") ✔; música: carregada e iniciada sem erro. **Falta ouvir num computador com som** |
| 5 | Nova partida: digitar `m` no nome | A letra entra no nome ("pedro m") e o som não muda ✔ |
| 6 | Mapa com sprites; nave gira e desliza | ✔ (capturas abaixo) |
| 7 | Segurar `D` | 0,62 s segurando = 1 turno + 3 repetições (aos 0,28, 0,42 e 0,56 s); pontos 19 → 15, um por turno ✔ |
| 8 | Embarque | Brilho, "+15", ícone de vaga preenchido, barra avança ✔ |
| 9 | Entrega | "Entregue!", brilho e faíscas na plataforma ✔ |
| 10 | Colisão | Explosão, tremor, flash vermelho, nave piscando, "-1 vida", ícone de vida cinza ✔ |
| 11 | Vitória e derrota | Caixa de vitória → ranking com resumo ✔; derrota por pontuação zerada → caixa → menu ✔ |
| 12 | Tempo do resumo = tempo gravado | Caixa "Tempo: 14 s", log `tempo=14s`, resumo "14 segundos" ✔ |
| 13 | Mesma semente duas vezes | Semente 4 em 3 execuções: mesmo mapa e mesma sequência de ocorrências, turno a turno ✔ |
| 14 | `-Dmissaomarte.semaudio=true` | Log `18 imagens e 0 sons (áudio desativado)`, HUD "Som: desativado", sem exceção ✔ |
| 15 | Redimensionar e minimizar | Janela 760 x 420 mantém a proporção com faixas pretas ✔. Minimizar não foi testado nesta fase (o Xephyr não tem gerenciador de janelas); foi testado na Fase 3 |
| 16 | `com.badlogic` fora de `gdx`/`lwjgl3` | Nenhum arquivo ✔ |
| 17 | Fases anteriores e hashes | `git status` sem mudanças nas fases 0–3; hashes na seção 5.6 ✔ |

**Áudio:** os sons foram escolhidos pela duração (lida no cabeçalho de cada OGG) e pelo nome no pacote. Volume, mistura e se cada som combina com o evento ainda precisam ser confirmados ouvindo.

### 5.4 Capturas de tela

| Menu | Nome com "m" | Partida |
|---|---|---|
| ![Menu](img/menu.png) | ![Nome](img/nome-com-m.png) | ![Partida](img/partida-inicio.png) |

| Embarque | Colisão | Vitória |
|---|---|---|
| ![Embarque](img/embarque.png) | ![Colisão](img/colisao.png) | ![Vitória](img/vitoria.png) |

| Ranking após a vitória | Derrota | Pausa |
|---|---|---|
| ![Ranking](img/ranking-apos-vitoria.png) | ![Derrota](img/derrota.png) | ![Pausa](img/pausa.png) |

| Janela redimensionada | Sem áudio |
|---|---|
| ![Redimensionada](img/janela-redimensionada.png) | ![Sem áudio](img/sem-audio.png) |

A tela de carregamento não aparece nas capturas: ela fica na tela só 0,6 s.

### 5.5 Sequência de ocorrências com semente fixa

Comando: `gradlew :lwjgl3:run -Dmissaomarte.semente=4`, primeira partida, dificuldade Médio, teclas `SSDDDDDEWWWWWAEAEWAESSSAAAAAAAESDDDDD` (o mesmo roteiro do `RoteiroComSementeTest`). Trechos do log da `TelaPartida`:

```text
 1 BAIXO     [MOVIMENTO]                   movimentos=1  pontos=19 vidas=3
 2 BAIXO     [MOVIMENTO]                   movimentos=2  pontos=18 vidas=3
 3 DIREITA   [MOVIMENTO]                   movimentos=3  pontos=17 vidas=3
 ...
 7 DIREITA   [MOVIMENTO]                   movimentos=7  pontos=13 vidas=3
 8 EMBARCAR  [EMBARQUE]                    movimentos=7  pontos=28 vidas=3
 ...
31 EMBARCAR  [EMBARQUE, COLISAO]           movimentos=26 pontos=64 vidas=2
32 BAIXO     [MOVIMENTO, COLISAO]          movimentos=27 pontos=63 vidas=1
33 DIREITA   [MOVIMENTO]                   movimentos=28 pontos=62 vidas=1
 ...
37 DIREITA   [MOVIMENTO, ENTREGA, VITORIA] movimentos=32 pontos=58 vidas=1  status=CUMPRIDA
```

Três execuções seguidas com a semente 4 produziram exatamente as mesmas linhas.

### 5.6 Comparação por hash

`sha256sum` de cada arquivo `.java`, comparado entre `fase-3-libgdx` e `fase-4-interface-grafica`. Para cada pacote, o hash é o da lista de hashes:

| Pacote | Fase 3 | Fase 4 | |
|---|---|---|---|
| `dominio` (19 arquivos) | `ed86bbdffbfcaa3c` | `ed86bbdffbfcaa3c` | idêntico |
| `infraestrutura` (1 arquivo) | `31c77ccc1135933d` | `31c77ccc1135933d` | idêntico |
| `aplicacao` | — | — | 7 arquivos idênticos, 1 alterado, 2 novos |

Arquivos de `aplicacao` que diferem, e por quê:

| Arquivo | Situação | Justificativa |
|---|---|---|
| `Partida.java` | alterado (`f30aa197bec9` → `70ef2513a4b3`) | Ganhou `executar(Acao)` e `getDuracaoSegundos()`. `mover`, `embarcar` e `abortar` registram o instante do fim. `concluir()` usa a duração parada. Nenhuma regra mudou |
| `OcorrenciaTurno.java` | novo | O que a tela precisa para tocar sons e mostrar efeitos |
| `ResultadoTurno.java` | novo | Eventos do domínio + ocorrências do turno |

---

## 6. Desafios opcionais

| # | Desafio | Situação |
|---|---|---|
| 1 | Fonte própria | **Não feito.** O `gdx-freetype` é uma dependência nova (o enunciado pede nenhuma), e o Hiero é uma ferramenta gráfica fora do build. Fica como limitação |
| 2 | Tela de carregamento com `update()` | **Feito**: `TelaCarregamento`, com barra e porcentagem (seção 2.2) |
| 3 | Pausa com `P` | **Feito**: `TelaPausa`. O jogo troca de tela sem descartar a `TelaPartida` (`trocarTelaMantendo`) e volta para a mesma instância, com o estado intacto |
| 4 | Propulsor mais forte ao segurar | **Feito**: com a repetição ativa, a chama fica 1,5x maior e a animação, mais rápida (`DesenhistaDoMundo.desenharNave`) |
| 5 | Faíscas na entrega | **Feito**: `faiscas.png` (5 quadros) com o mesmo `EfeitoAnimado` da explosão e do brilho |
| 6 | Sequência com semente fixa: 2 colisões e vitória | **Feito**: `RoteiroComSementeTest` e seção 5.5. A sequência foi achada com uma busca em largura que usa as próprias classes do domínio (os inimigos sorteiam uma direção por turno, independentemente do jogador, então o caminho deles depende só da semente) |
| 7 | Colisão com `Intersector` | **Não feito, de propósito.** Criaria a segunda regra de colisão que a seção 2.6 explica por que evitar |
| 8 | Mensagens da aplicação acentuadas | **Já atendido desde a Fase 3**: o domínio devolve eventos com dados (`Evento`), e quem monta o texto acentuado é a `MensagensDoTurno`, no `gdx`. A `aplicacao` não tem texto de interface |

---

## 7. Limitações e próximos passos

1. **O tempo continua correndo durante a pausa.** A `Partida` mede o tempo pelo relógio, e a pausa é só da interface. Isso afeta o tempo gravado no ranking. Na **Fase 5**, o tempo vai para o servidor de ranking, então vale a `Partida` ganhar `pausar()`/`retomar()` antes disso.
2. **Fonte padrão serrilhada quando ampliada** (títulos em escala 2). Na **Fase 6**, telas de celular com alta densidade deixam isso mais visível; uma fonte gerada no tamanho certo resolve.
3. **Teclado e repetição de tecla só no desktop.** O `RepeticaoDeTecla` e o `TecladoParaAcao` pensam em teclas. Na **Fase 6**, os botões de toque devem produzir as mesmas `Acao`s e reaproveitar a repetição ao manter o dedo no botão.
4. **Arte gerada por código é simples** (passageiros, plataforma, explosão), e não há créditos de autor para trocar. Pode ser substituída por arte melhor sem mudar código: basta manter os tamanhos do catálogo.
5. **Ranking só local** (`ranking.json`). A **Fase 5** leva o ranking para o servidor; o `ResumoPartida` e o tempo parado no fim já estão prontos para isso.
6. **Áudio validado só por carregamento.** Falta ouvir numa máquina com som para ajustar os volumes (`TocadorDeSom.VOLUME_EFEITOS` e `VOLUME_MUSICA`).
