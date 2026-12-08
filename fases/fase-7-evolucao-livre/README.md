# Fase 7 — Evolução livre: inimigos perseguidores

A melhoria escolhida pela equipe é um **novo comportamento de inimigo**. Na tela **Nova missão**, o jogador escolhe agora, além da dificuldade, os **inimigos**:

- **Clássicos**: andam uma casa por turno numa direção sorteada, como nas Fases 0 a 6;
- **Perseguidores** (modo Perseguição): andam uma casa **em direção à nave**, em turnos alternados (andam, descansam, andam...). Aparecem no mapa como um disco roxo com uma mira amarela.

O resto do jogo não mudou: o **modo clássico** é o padrão e se comporta exatamente como na Fase 6 (a partida da semente 4 dá a mesma vitória, e a tela é idêntica pixel por pixel), e o **servidor** é uma cópia sem alteração da Fase 6.

A melhoria usa o padrão **Strategy**: o `Inimigo` passou a delegar o passo a um `MovimentoDoInimigo` (`MovimentoAleatorio` ou `MovimentoPerseguidor`). Diagnóstico, decisões, passo a passo, testes e evidências: [docs/tutorial.md](docs/tutorial.md).

![Partida no modo Perseguição](docs/img/perseguicao-inicio.png)

## Estrutura

```text
fase-7-evolucao-livre/
  cliente/
    core/        o jogo (dominio, aplicacao, infraestrutura sem libGDX; gdx com as telas)
    lwjgl3/      launcher desktop
    android/     launcher Android
    tools/       geradores de assets e de ícone, verificador de API do Android
                 (GeradorDeNovosAssets.java é da Fase 7: gera o perseguidor.png)
  servidor/      igual à Fase 6 (API do ranking, Swagger, Dockerfile, DEPLOY.md)
  docs/          tutorial.md e capturas de tela
  README.md
```

São **dois builds Gradle independentes**, cada um com o seu wrapper (cliente: Gradle 8.7; servidor: Gradle 9.8.2).

## Requisitos

Os mesmos da Fase 6:

- **JDK 17** no `PATH` e em `JAVA_HOME` (`java -version` precisa mostrar 17).
- **Android SDK**, só para o módulo `android` (plataforma 35 e build-tools 34.0.0), em `cliente/local.properties` (`sdk.dir=...`, com `/` mesmo no Windows) ou em `ANDROID_HOME`. Sem o SDK, o módulo `android` fica fora do build, e o desktop compila e roda normalmente.

## Comandos

Windows (PowerShell):

```powershell
# servidor
cd fases\fase-7-evolucao-livre\servidor
.\gradlew.bat --version                     # Gradle 9.8.2 e JVM 17
.\gradlew.bat test                          # 59 testes (os mesmos da Fase 6)
.\gradlew.bat bootRun --console=plain       # http://localhost:8080

# cliente (outro terminal)
cd fases\fase-7-evolucao-livre\cliente
.\gradlew.bat --version                     # Gradle 8.7 e JVM 17
.\gradlew.bat clean build                   # 284 testes; gera também os APKs se houver SDK
.\gradlew.bat :lwjgl3:run --console=plain
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.semente=4" --console=plain
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true" --console=plain   # o mouse é o dedo
.\gradlew.bat :android:assembleDebug
```

Linux/macOS: troque `.\gradlew.bat` por `./gradlew`.

Para regerar a imagem do perseguidor (não é preciso: ela já está em `core/assets`), na pasta `cliente`: `java tools/GeradorDeNovosAssets.java`. O programa não altera nenhuma das imagens anteriores.

As opções do desktop (`-Dmissaomarte.toque`, `-Dmissaomarte.servidor`, `-Dmissaomarte.semente`, `-Dmissaomarte.semaudio`), a instalação do APK e a configuração do servidor no jogo são as da Fase 6: veja o README dela.

## Como jogar no modo Perseguição

1. Menu → **1. Iniciar nova missão**.
2. Na linha **Inimigos**, troque para **Perseguidores**: setas **↑** e **↓** no teclado, ou os botões **<** e **>** da segunda linha no modo toque. A dificuldade continua nas setas **←** e **→** (ou nos botões da primeira linha).
3. **Decolar** (`Enter`).

Durante a partida, o painel lateral mostra **Inimigos: Perseguidores**. Cada perseguidor anda uma casa em direção à nave, pelo eixo em que está mais longe (no empate, na horizontal), em turnos alternados. Fugindo, a nave não é alcançada; parada (embarcando um passageiro, por exemplo), ela é. Um perseguidor em cima de uma nave parada bate nela de novo a cada turno.

## Controles

Os da Fase 6, com uma linha nova na Nova missão:

| Tela | Teclado | Toque |
|---|---|---|
| Nova missão | digitar o nome · **←** **→** dificuldade · **↑** **↓** inimigos · `Enter` decolar · `Esc` volta | tocar no nome · **<** e **>** da linha **Dificuldade** · **<** e **>** da linha **Inimigos** · **Decolar**, **Voltar** |
| Partida | `WASD`/setas · `E` embarca · `P` pausa · `M` som · `Q`/`Esc` sai | setas · **Embarcar** · **Som** · **Abortar** |

## Limitações principais

- **O ranking mistura os modos.** O servidor (e o ranking local) não sabem em que modo a partida foi jogada: vitórias no modo Perseguição e no clássico entram na mesma lista.
- **Perseguidores se juntam.** Como todos seguem a mesma regra, dois perseguidores que chegam à mesma casa passam a andar juntos e parecem um só.
- **Perseguidores atravessam asteroides**, como os inimigos clássicos.
- **A escolha do modo não é lembrada**: cada Nova missão começa em **Clássicos**.

O que foi e o que **não** foi verificado, e as próximas melhorias, estão nas seções 4 a 6 do [tutorial](docs/tutorial.md).
