# Missão Marte Unifor — Projeto Integrador

Projeto final da disciplina **Projeto de Arquitetura de Sistemas** (Unifor).

A equipe evolui o jogo **Missão Marte Unifor** em fases: começa com uma aplicação Java de console e termina com um jogo gráfico multiplataforma (desktop e Android, com libGDX), um servidor de ranking (Spring Boot + API REST) e uma melhoria definida pela equipe.

## Equipe

| Integrante | GitHub |
| --- | --- |
| Levi Costa Queiroz | [@levicostaq](https://github.com/levicostaq) |
| Pedro Nicolas | [@PedroNicolas19](https://github.com/PedroNicolas19) |
| Leonardo de Norões Milfont | [@leomilfont](https://github.com/leomilfont) |

## Fases

Cada fase fica numa pasta própria em `fases/`. Uma fase nova começa como cópia da anterior, e **as fases anteriores não são alteradas depois de concluídas**.

| Fase | Pasta | Conteúdo | Situação |
| --- | --- | --- | --- |
| 0 | `fases/fase-0-inicial` | Projeto inicial em modo texto (versão base) | Concluído |
| 1 | `fases/fase-1-refatoracao` | Refatoração em camadas (domínio, aplicação, console, infraestrutura) | Concluído |
| 2 | `fases/fase-2-gradle` | Build com Gradle Wrapper e testes com JUnit 5 | Concluído |
| 3 | `fases/fase-3-libgdx` | Introdução ao libGDX (módulos `core` e `lwjgl3`) | Concluído |
| 4 | `fases/fase-4-interface-grafica` | Interface gráfica com sprites, HUD, animações e áudio | Concluído |
| 5 | `fases/fase-5-servidor-ranking` | Servidor Spring Boot com ranking global e integração com o cliente | Concluído |
| 6 | `fases/fase-6-android` | Módulo Android, controles por toque e servidor configurável no jogo | Concluído |
| 7 | `fases/fase-7-evolucao-livre` | Melhoria da equipe: inimigos perseguidores (modo Perseguição) | Concluído |

## Requisitos de ambiente

- **JDK 17** no `PATH` e em `JAVA_HOME`. Confira com `java -version`.
- Git.
- A partir da Fase 2, o Gradle **não** precisa estar instalado: usamos o Gradle Wrapper (`./gradlew`).
- A partir da Fase 3: placa de vídeo com OpenGL 2.0 ou superior.
- Fases 6 e 7: Android SDK (plataforma 35 e build-tools 34.0.0) só para gerar o APK; sem ele, o desktop compila normalmente.

## Como executar

### Fase 0 — projeto inicial (console)

Linux/macOS:

```bash
cd fases/fase-0-inicial
javac -encoding UTF-8 -d out $(find src -name '*.java')
java -cp out Main
```

Windows (PowerShell):

```powershell
cd fases\fase-0-inicial
$files = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName
javac -encoding UTF-8 -d out $files
java -cp out Main
```

### Fase 1 — refatoração em camadas (console)

Linux/macOS:

```bash
cd fases/fase-1-refatoracao
javac -encoding UTF-8 -d out $(find src test -name '*.java')
java -cp out br.unifor.missaomarte.TestesRegras      # testes
java -cp out br.unifor.missaomarte.console.Main      # jogo
```

Windows (PowerShell):

```powershell
cd fases\fase-1-refatoracao
$files = Get-ChildItem -Recurse src, test -Filter *.java | ForEach-Object FullName
javac -encoding UTF-8 -d out $files
java -cp out br.unifor.missaomarte.TestesRegras
java -cp out br.unifor.missaomarte.console.Main
```

Arquitetura, decisões e diagramas: [fases/fase-1-refatoracao/docs/arquitetura.md](fases/fase-1-refatoracao/docs/arquitetura.md).

### Fase 2 — Gradle e testes JUnit 5 (console)

Requer JDK 17. O Gradle não precisa estar instalado: o wrapper baixa a versão 8.7.

Linux/macOS:

```bash
cd fases/fase-2-gradle
./gradlew build                 # compila e roda os 36 testes
./gradlew run --console=plain   # jogo
```

Windows (PowerShell):

```powershell
cd fases\fase-2-gradle
.\gradlew.bat build
.\gradlew.bat run --console=plain
```

Tutorial da migração, conceitos de Gradle e evidências: [fases/fase-2-gradle/docs/tutorial.md](fases/fase-2-gradle/docs/tutorial.md).

### Fase 3 — libGDX (janela desktop)

Requer JDK 17 e placa de vídeo com OpenGL 2.0 ou superior. Na primeira execução, o Gradle baixa o libGDX e o LWJGL3 do Maven Central.

Linux/macOS:

```bash
cd fases/fase-3-libgdx
./gradlew clean build                   # compila core e lwjgl3 e roda os 60 testes
./gradlew :lwjgl3:run --console=plain   # abre a janela
```

Windows (PowerShell):

```powershell
cd fases\fase-3-libgdx
.\gradlew.bat clean build
.\gradlew.bat :lwjgl3:run --console=plain
```

Controles, estrutura e conceitos de libGDX: [fases/fase-3-libgdx/README.md](fases/fase-3-libgdx/README.md) e [fases/fase-3-libgdx/docs/tutorial.md](fases/fase-3-libgdx/docs/tutorial.md).

### Fase 4 — interface gráfica (sprites, animações, sons e HUD)

Mesmos requisitos da Fase 3, mais um dispositivo de som (ou a opção `semaudio`).

Linux/macOS:

```bash
cd fases/fase-4-interface-grafica
./gradlew clean build                                           # compila e roda os 141 testes
./gradlew :lwjgl3:run --console=plain                           # abre a janela
./gradlew :lwjgl3:run -Dmissaomarte.semente=4 --console=plain   # cenário reprodutível
./gradlew :lwjgl3:run -Dmissaomarte.semaudio=true --console=plain   # sem áudio
```

Windows (PowerShell):

```powershell
cd fases\fase-4-interface-grafica
.\gradlew.bat clean build
.\gradlew.bat :lwjgl3:run --console=plain
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.semente=4" --console=plain
```

Controles, opções, créditos dos assets e tutorial: [fases/fase-4-interface-grafica/README.md](fases/fase-4-interface-grafica/README.md) e [fases/fase-4-interface-grafica/docs/tutorial.md](fases/fase-4-interface-grafica/docs/tutorial.md).

### Fase 5 — servidor de ranking (Spring Boot) e cliente com ranking global

Dois aplicativos independentes, cada um com o seu wrapper: o servidor usa Gradle 9.8.2 e Spring Boot 4.1.2; o cliente continua no Gradle 8.7. Use dois terminais.

Windows (PowerShell):

```powershell
# terminal 1: servidor
cd fases\fase-5-servidor-ranking\servidor
.\gradlew.bat test                          # 54 testes da API
$env:MISSAOMARTE_TOKEN_SEGREDO = "troque-por-um-texto-aleatorio-de-32-ou-mais-caracteres"
.\gradlew.bat bootRun --console=plain       # http://localhost:8080

# terminal 2: cliente
cd fases\fase-5-servidor-ranking\cliente
.\gradlew.bat clean build                   # 184 testes
.\gradlew.bat :lwjgl3:run --console=plain
```

Linux/macOS: `./gradlew` no lugar de `.\gradlew.bat` e `export MISSAOMARTE_TOKEN_SEGREDO=...`.

Com o servidor no ar, a documentação interativa da API (Swagger UI) fica em http://localhost:8080/swagger-ui.html.

API, configuração, controles e tutorial: [fases/fase-5-servidor-ranking/README.md](fases/fase-5-servidor-ranking/README.md) e [fases/fase-5-servidor-ranking/docs/tutorial.md](fases/fase-5-servidor-ranking/docs/tutorial.md).

### Fase 6 — Android e controles por toque

O mesmo jogo da Fase 5 no Android, com botões virtuais, toque nos menus e uma tela para configurar o servidor (menu, opção 6). O módulo `android` só entra no build se o Android SDK estiver configurado em `cliente/local.properties` (`sdk.dir=...`) ou em `ANDROID_HOME`.

Windows (PowerShell):

```powershell
# terminal 1: servidor
cd fases\fase-6-android\servidor
.\gradlew.bat test                          # 59 testes da API
$env:MISSAOMARTE_TOKEN_SEGREDO = "troque-por-um-texto-aleatorio-de-32-ou-mais-caracteres"
.\gradlew.bat bootRun --console=plain       # http://localhost:8080

# terminal 2: cliente
cd fases\fase-6-android\cliente
.\gradlew.bat clean build                   # 242 testes (e os APKs, se houver SDK)
.\gradlew.bat :lwjgl3:run --console=plain
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true" --console=plain   # simula o celular: o mouse é o dedo
.\gradlew.bat :android:assembleDebug        # APK em android\build\outputs\apk\debug\
```

Linux/macOS: `./gradlew` no lugar de `.\gradlew.bat` e `export MISSAOMARTE_TOKEN_SEGREDO=...`.

Instalação no celular ou emulador, controles, opções e tutorial: [fases/fase-6-android/README.md](fases/fase-6-android/README.md) e [fases/fase-6-android/docs/tutorial.md](fases/fase-6-android/docs/tutorial.md). Publicação do servidor (Wi-Fi local ou contêiner): [fases/fase-6-android/servidor/DEPLOY.md](fases/fase-6-android/servidor/DEPLOY.md).

### Fase 7 — Evolução livre: inimigos perseguidores

A melhoria da equipe: na Nova missão, o jogador escolhe os **inimigos**. Os **Clássicos** andam ao acaso, como antes; os **Perseguidores** andam em direção à nave, em turnos alternados. O modo clássico continua idêntico ao da Fase 6, e o servidor não mudou.

Windows (PowerShell):

```powershell
# terminal 1: servidor (igual à Fase 6)
cd fases\fase-7-evolucao-livre\servidor
.\gradlew.bat test                          # 59 testes da API
.\gradlew.bat bootRun --console=plain       # http://localhost:8080

# terminal 2: cliente
cd fases\fase-7-evolucao-livre\cliente
.\gradlew.bat clean build                   # 284 testes (e os APKs, se houver SDK)
.\gradlew.bat :lwjgl3:run --console=plain   # Nova missão: setas para cima/baixo escolhem os inimigos
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true" --console=plain
.\gradlew.bat :android:assembleDebug
```

Linux/macOS: `./gradlew` no lugar de `.\gradlew.bat`.

Como jogar, decisões de arquitetura (padrão Strategy), testes, evidências e limitações: [fases/fase-7-evolucao-livre/README.md](fases/fase-7-evolucao-livre/README.md) e [fases/fase-7-evolucao-livre/docs/tutorial.md](fases/fase-7-evolucao-livre/docs/tutorial.md).

## Organização do trabalho

- **Trello:** [Missão Marte Unifor — Projeto Integrador](https://trello.com/b/3FImjvV9/miss%C3%A3o-marte-unifor-projeto-integrador)
- Colunas: **Backlog** → **Em andamento** → **Em revisão** → **Concluído**.
- Cada tarefa tem um responsável, a sprint e critérios de aceite.
- Fluxo de cada fase:
  1. Criar a branch da fase **a partir da branch da fase anterior** (ex.: `fase3/libgdx` sai de `fase2/gradle`).
  2. Fazer commits pequenos e descritivos; cada commit deve compilar e passar nos testes.
  3. O dono da fase abre o Pull Request com a **branch da fase anterior como base**.
  4. **Outro integrante revisa** (o dono da fase seguinte).
  5. Os merges seguem a ordem das fases; depois, mover o cartão para **Concluído**.
- Todas as fases (0 a 7) entraram na `main` por Pull Request revisado e aprovado por outro integrante.
- Padrão das mensagens de commit: `tipo(escopo): descrição`, com tipo `feat`, `fix`, `refactor`, `test`, `docs`, `build` ou `chore`.

## Segurança

Senhas, tokens, chaves e outros segredos **nunca** são versionados. Configurações sensíveis (como o segredo do token do servidor) vêm de variáveis de ambiente.

## Créditos

A **Fase 0** usa o projeto inicial disponibilizado pelo professor no repositório [T200-ProjArqSist](https://github.com/marcelobezerra-dotcom/T200-ProjArqSist/tree/main/missaoMarteUnifor/projetoExtensaoFinal) (pasta `exercicio10/fases/fase-0-oopuro`). Essa pasta é mantida como ponto de partida e não é alterada. As fases seguintes são desenvolvidas pela equipe.
