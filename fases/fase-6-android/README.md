# Fase 6 — Android e toque

Até a Fase 5, o jogo só rodava no desktop, com teclado, e o endereço do servidor era fixo (`-Dmissaomarte.servidor`). Nesta fase o **mesmo código** passa a rodar no **Android**:

- **cliente**: novo módulo `android` (launcher, manifesto, ícone gerado por código); **controles por toque** (botões virtuais na partida, toque nos menus, tecla Voltar); **caixa de texto nativa** para digitar no celular; e uma **tela para configurar o servidor** dentro do jogo, com teste de conexão;
- **servidor**: mudanças mínimas para publicação: `GET /api/saude` (também no Swagger UI, herdado da Fase 5), porta também pela variável `PORT`, JAR com nome fixo, encerramento gracioso, `Dockerfile` e o roteiro [servidor/DEPLOY.md](servidor/DEPLOY.md).

O desktop continua igual à Fase 5. Com `-Dmissaomarte.toque=true`, ele simula o celular: o mouse faz o papel do dedo.

As **regras do jogo não mudaram**: o `dominio` é idêntico ao da Fase 5 (conferido por hash), e as rotas da Fase 5 respondem como antes.

Conceitos, decisões, segurança, passo a passo e evidências: [docs/tutorial.md](docs/tutorial.md).

![Partida no modo toque, com os botões virtuais na faixa à direita](docs/img/partida-toque.png)

## Estrutura

```text
fase-6-android/
  cliente/
    core/        o jogo, compartilhado (não conhece a plataforma)
    lwjgl3/      launcher desktop
    android/     launcher Android, manifesto e recursos (ícone)
    tools/       GeradorDeAssets.java (Fase 4) e GeradorDeIcone.java (Fase 6)
  servidor/      API da Fase 5 + publicação (Dockerfile, DEPLOY.md)
  docs/          tutorial.md e capturas de tela
  README.md
```

São **dois builds Gradle independentes**, cada um com o seu wrapper (cliente: Gradle 8.7; servidor: Gradle 9.8.2).

## Requisitos

- **JDK 17** no `PATH` e em `JAVA_HOME` (`java -version` precisa mostrar 17).
- **Android SDK** (só para o módulo `android`): plataforma 35 e build-tools 34.0.0. Informe o caminho em `cliente/local.properties` (`sdk.dir=...`, com `/` mesmo no Windows) ou na variável `ANDROID_HOME`. **Sem o SDK, o módulo `android` fica fora do build** e o desktop compila e roda normalmente.
- Para jogar no Android: celular com Android 8.0 (API 26) ou mais novo e depuração USB, ou um emulador.
- Docker: opcional, só para gerar a imagem do servidor.

Exemplo de `cliente/local.properties` (não vai para o git):

```properties
# Windows
sdk.dir=C:/Users/<usuario>/AppData/Local/Android/Sdk
# Linux
sdk.dir=/home/<usuario>/Android/sdk
```

## Comandos

Windows (PowerShell):

```powershell
# servidor
cd fases\fase-6-android\servidor
.\gradlew.bat --version                     # Gradle 9.8.2 e JVM 17
.\gradlew.bat test                          # 59 testes (54 da Fase 5 + 5 novos)
.\gradlew.bat bootRun --console=plain       # http://localhost:8080

# cliente (outro terminal)
cd fases\fase-6-android\cliente
.\gradlew.bat --version                     # Gradle 8.7 e JVM 17
.\gradlew.bat clean build                   # 242 testes; gera também os APKs se houver SDK
.\gradlew.bat :lwjgl3:run --console=plain
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true" --console=plain
.\gradlew.bat :android:assembleDebug
.\gradlew.bat :android:assembleDebug "-PservidorPadrao=http://10.0.2.2:8080"
```

Linux/macOS: troque `.\gradlew.bat` por `./gradlew` e use `/` nos caminhos.

O APK de debug fica em `cliente/android/build/outputs/apk/debug/android-debug.apk`. Para instalar e abrir num celular (ou emulador) ligado ao computador:

```bash
adb install -r android/build/outputs/apk/debug/android-debug.apk
adb reverse tcp:8080 tcp:8080          # o localhost:8080 do celular passa a ser o do computador
adb shell am start -n br.unifor.missaomarte/br.unifor.missaomarte.android.AndroidLauncher
```

Para o celular alcançar o servidor pelo Wi-Fi, ou para publicar o servidor num contêiner, veja o [DEPLOY.md](servidor/DEPLOY.md).

### Opções do cliente desktop

| Opção | Efeito |
|---|---|
| `-Dmissaomarte.toque=true` | **Modo toque**: botões virtuais, toque nos menus, `ExtendViewport` e janela 1200 x 540 (20:9, como um celular deitado). O mouse faz o papel do dedo |
| `-Dmissaomarte.servidor=URL` | Servidor **padrão** (sem ela, `http://localhost:8080`). O endereço salvo no jogo tem precedência |
| `-Dmissaomarte.semente=N` | Fixa o sorteio do mapa (só a primeira partida depois de abrir o jogo se repete) |
| `-Dmissaomarte.semaudio=true` | Não abre o dispositivo de som |

### Opção do build Android

| Opção | Efeito |
|---|---|
| `-PservidorPadrao=URL` | Servidor padrão do APK, gravado em `BuildConfig.SERVIDOR_PADRAO`. Validado por expressão regular: um valor inválido faz o **build falhar**. Sem ela, `http://localhost:8080` (use `adb reverse`). No emulador, o computador é `http://10.0.2.2:8080` |

### Servidor em uso: qual vale?

1. O endereço **salvo** na tela de configuração (menu, opção 6);
2. senão, o padrão do lançador (`-Dmissaomarte.servidor` no desktop, `-PservidorPadrao` no Android);
3. senão, `http://localhost:8080`.

O jogo grava **só** endereço, porta e HTTPS, nas Preferences do libGDX (desktop: `~/.prefs/br.unifor.missaomarte`; Android: pasta privada do aplicativo). **Senha e token nunca são gravados.** Trocar de servidor encerra a sessão, porque o token só vale no servidor que o emitiu.

## Controles

Teclado (desktop, como na Fase 5) e toque (Android e desktop com `-Dmissaomarte.toque=true`). Cada botão de toque chama o mesmo código da tecla correspondente.

| Tela | Teclado | Toque |
|---|---|---|
| Menu | `1` a `6`, `Esc` sai, `M` som | tocar na opção · botão **Som** |
| Configurar servidor (opção 6) | digitar · `Tab`/`↑`/`↓` campo · `Espaço` liga/desliga HTTPS · `F5` testar · `Enter` salvar · `F6` restaurar padrão · `Esc` volta | tocar no campo (no Android abre a caixa de texto) · tocar em HTTPS · **Testar conexão**, **Salvar**, **Restaurar padrão**, **Voltar** |
| Entrar ou criar conta | como na Fase 5, e `F3` abre a configuração do servidor | tocar no campo (a senha abre vazia, com teclado de senha) · **Entrar**, **Criar conta**, **Servidor**, **Voltar** |
| Nova missão | como na Fase 5 | tocar no nome · **<** e **>** dificuldade · **Decolar**, **Voltar** |
| Partida | `WASD`/setas · `E` · `P` · `M` · `Q`/`Esc` | **setas** (repetem enquanto o dedo está apoiado) · **Embarcar** · **Som** · **Abortar** |
| Fim de partida | `Enter` · `R` | **Continuar** · **Tentar de novo** (se o envio falhou) |
| Ranking, histórico, pausa | `Enter`/`Esc` · `R` | **Voltar ao menu** · **Tentar de novo** · **Continuar** |
| Qualquer tela (Android) | tecla **Voltar** = `Esc`: volta à tela anterior, aborta a partida e, no menu, sai do jogo | |
| Controle Bluetooth (Android) | direcional move · **A** embarca · **B** aborta (não verificado com um controle real) | |

## API

Igual à Fase 5, mais uma rota pública:

| Método e rota | Token | Resposta |
|---|---|---|
| `GET /api/saude` | não | 200 `{"status":"ok"}` |

As demais rotas, os limites e os exemplos (PowerShell e curl) estão no README da Fase 5 e em [servidor/requests.http](servidor/requests.http).

Com o servidor no ar, a documentação interativa (Swagger UI) fica em **http://localhost:8080/swagger-ui.html**, agora com a seção **Saúde**. O uso (cadastro, login, **Authorize** com o token) está no README da Fase 5. Num servidor publicado, desligue-a: [servidor/DEPLOY.md](servidor/DEPLOY.md).

## Limitações principais

- **HTTP só no debug e na rede de confiança.** O APK de release aceita apenas HTTPS, e o HTTPS de ponta a ponta depende do provedor (caminho B do DEPLOY.md). Não houve publicação real na nuvem.
- **Sem assinatura de release**: o APK de release não é assinado, e só o de debug foi instalado.
- **Pontuação vem do cliente** e **não há limite de tentativas de login**, como na Fase 5.
- **Telas 4:3**: não há faixa extra; os botões virtuais ficam por cima da parte de baixo do painel lateral, cobrindo as mensagens do turno.

O que foi verificado (emuladores Android 8.0 e 15, e um celular de verdade com Android 13 acessando o servidor pelo Wi-Fi) e o que **não** foi (outros aparelhos, controle Bluetooth, `docker build`, som no Android), e a relação com a Fase 7, estão nas seções 6 a 8 do [tutorial](docs/tutorial.md).
