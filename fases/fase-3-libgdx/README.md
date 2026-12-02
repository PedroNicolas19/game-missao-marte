# Fase 3 — Introdução ao libGDX

O jogo da Fase 2 agora roda numa **janela gráfica** com libGDX 1.12.1. As regras são as mesmas: `dominio`, `aplicacao` e `infraestrutura` foram copiados da Fase 2 (conferido por hash), e só a interface mudou. O console deu lugar a telas `Screen` desenhadas com `ShapeRenderer` e `BitmapFont`. Nesta fase o visual é simples, com formas e a fonte padrão. Sprites e sons ficam para a Fase 4.

Passo a passo, conceitos de libGDX, decisões e evidências: [docs/tutorial.md](docs/tutorial.md).

## Requisitos

- **JDK 17** (`java -version` e `JAVA_HOME`). O Gradle 8.7 não roda em JDKs muito novos (ex.: 25 ou 26).
- Placa de vídeo com **OpenGL 2.0** ou superior.
- Acesso ao Maven Central na primeira execução (libGDX e LWJGL3).
- Não é preciso instalar o Gradle: o projeto traz o **Gradle Wrapper 8.7**.

## Comandos

Execute dentro de `fases/fase-3-libgdx`.

Linux/macOS:

```bash
./gradlew --version                      # Gradle 8.7 e JVM 17
./gradlew clean build                    # compila os dois módulos e roda os 60 testes
./gradlew :lwjgl3:run --console=plain    # abre a janela (o log do ciclo de vida aparece no terminal)
```

Windows (PowerShell): troque `./gradlew` por `.\gradlew.bat`.

O `ranking.json` é gravado em `fases/fase-3-libgdx/`, porque a tarefa `run` usa a raiz da fase como diretório de trabalho. O arquivo é ignorado pelo Git.

## Controles

| Tela | Teclas |
|---|---|
| Menu | `1` jogar · `2` ver ranking · `3` limpar ranking · `4` ou `Esc` sair |
| Nova missão | digitar o nome · `Backspace` apaga · `←`/`→` dificuldade · `Enter` decola · `Esc` volta |
| Partida | `W A S D` ou setas movem (1 ponto por movimento) · `E` (ou `C`) embarca · `Q` ou `Esc` abortam |
| Fim da partida | `Enter`: ranking (vitória) ou menu (derrota) |
| Ranking | `Enter` ou `Esc` voltam ao menu |

Teclas sem ação são ignoradas e **não gastam turno**.

## Estrutura

```text
fase-3-libgdx/
├── settings.gradle          inclui os módulos core e lwjgl3
├── build.gradle             versão do libGDX (num só lugar), Java 17, UTF-8, mavenCentral
├── gradlew, gradlew.bat, gradle/wrapper/   (Gradle 8.7)
├── core/                    o jogo, sem saber em que plataforma roda
│   ├── build.gradle         api gdx + JUnit 5
│   └── src/
│       ├── main/java/br/unifor/missaomarte/
│       │   ├── dominio/         regras (cópia da Fase 2 + ObjetoRenderizavel e PlataformaDePouso)
│       │   ├── aplicacao/       casos de uso (cópia da Fase 2 + Acao)
│       │   ├── infraestrutura/  ranking em JSON (cópia da Fase 2)
│       │   └── gdx/             jogo libGDX, telas, teclado → ação, geometria do mapa
│       └── test/java/...    60 testes JUnit 5 (36 da Fase 2 + 24 novos), sem janela nem OpenGL
├── lwjgl3/                  launcher desktop (janela 800 x 600)
│   └── src/main/java/br/unifor/missaomarte/lwjgl3/Lwjgl3Launcher.java
└── docs/tutorial.md, docs/img/
```

Só o pacote `gdx` e o módulo `lwjgl3` importam `com.badlogic`. O pacote `console` e a classe `Main` continuam na Fase 2.
