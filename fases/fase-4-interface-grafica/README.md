# Fase 4 — Interface gráfica

O jogo da Fase 3 ganhou **aparência e resposta de jogo**:
- sprites, animações e movimento suave entre as casas;
- repetição ao segurar a tecla;
- explosão, tremor e flash nas colisões;
- efeitos sonoros e música;
- um HUD com vidas, vagas e progresso do resgate.

As **regras não mudaram**. O jogo continua por turnos, `dominio` e `infraestrutura` são idênticos aos da Fase 3 (conferido por hash) e `aplicacao` só ganhou acréscimos.

Conceitos, decisões, passo a passo e evidências: [docs/tutorial.md](docs/tutorial.md). Origem e licença das imagens e sons: [CREDITOS.md](CREDITOS.md).

![Partida com sprites](docs/img/partida-inicio.png)

## Requisitos

- **JDK 17** (`java -version` e `JAVA_HOME`). O Gradle 8.7 não roda em JDKs muito novos (ex.: 25 ou 26).
- Placa de vídeo com **OpenGL 2.0** ou superior.
- Dispositivo de som para ouvir o jogo. Sem ele, use a opção `semaudio` (abaixo).
- Acesso ao Maven Central na primeira execução. Nenhuma dependência nova em relação à Fase 3.

## Comandos

Execute dentro de `fases/fase-4-interface-grafica`.

Linux/macOS:

```bash
./gradlew --version                                             # Gradle 8.7 e JVM 17
./gradlew clean build                                           # compila e roda os 141 testes
./gradlew :lwjgl3:run --console=plain                           # abre a janela
./gradlew :lwjgl3:run -Dmissaomarte.semente=4 --console=plain   # cenário reprodutível
./gradlew :lwjgl3:run -Dmissaomarte.semaudio=true --console=plain   # sem áudio
```

Windows (PowerShell): troque `./gradlew` por `.\gradlew.bat`.

### Opções de execução

| Opção | Efeito |
|---|---|
| `-Dmissaomarte.semente=N` | Fixa a semente do sorteio. Com a mesma semente e as mesmas teclas, o mapa e os movimentos dos inimigos se repetem (vale para a primeira partida depois de abrir o jogo). |
| `-Dmissaomarte.semaudio=true` | Não abre o dispositivo de som e não carrega os sons. O HUD mostra "Som: desativado". |

### Regerar as imagens e os sons

Os arquivos de `core/assets` já estão versionados. Para gerá-los de novo, por exemplo depois de mudar uma cor no gerador, execute na pasta da fase:

```bash
java tools/GeradorDeAssets.java
```

## Controles

| Tela | Teclas |
|---|---|
| Qualquer tela (menos a de nome) | `M` liga e desliga o som |
| Menu | `1` jogar · `2` ver ranking · `3` limpar ranking · `4` ou `Esc` sair |
| Nova missão | digitar o nome (o `M` é letra aqui) · `Backspace` apaga · `←`/`→` dificuldade · `Enter` decola · `Esc` volta |
| Partida | `W A S D` ou setas movem (1 ponto por movimento; **segurar repete**) · `E` (ou `C`) embarca · `P` pausa · `Q` ou `Esc` abortam |
| Pausa | `P`, `Enter` ou `Esc` voltam à mesma partida |
| Fim da partida | `Enter`: ranking (vitória) ou menu (derrota) |
| Ranking | `Enter` ou `Esc` voltam ao menu |

Teclas sem ação são ignoradas e **não gastam turno**. Cada repetição ao segurar uma tecla é um turno completo e custa um ponto, como se a tecla fosse apertada de novo.

## Estrutura

```text
fase-4-interface-grafica/
├── settings.gradle, build.gradle, gradlew, gradlew.bat, gradle/wrapper/   (Gradle 8.7, libGDX 1.12.1)
├── CREDITOS.md              origem e licença de cada imagem e som
├── tools/
│   ├── GeradorDeAssets.java gera core/assets (java tools/GeradorDeAssets.java)
│   └── kenney/              originais do Kenney usados (CC0), com o License.txt de cada pacote
├── core/
│   ├── assets/imagens, assets/sons    18 imagens e 8 sons
│   └── src/
│       ├── main/java/br/unifor/missaomarte/
│       │   ├── dominio/         idêntico ao da Fase 3
│       │   ├── aplicacao/       Fase 3 + OcorrenciaTurno, ResultadoTurno e Partida.executar
│       │   ├── infraestrutura/  idêntico ao da Fase 3
│       │   └── gdx/             telas, Recursos, catálogo, desenho do mundo, HUD, efeitos, sons
│       └── test/java/...    141 testes JUnit 5 (60 da Fase 3 + 81 novos), sem janela, OpenGL nem áudio
├── lwjgl3/                  launcher desktop; core/assets entra no classpath
└── docs/tutorial.md, docs/img/
```

Só o pacote `gdx` e o módulo `lwjgl3` importam `com.badlogic`.
