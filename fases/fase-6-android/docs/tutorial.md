# Fase 6 — Tutorial do Android e dos controles por toque

Nesta fase, o **mesmo código** do jogo da Fase 5 passa a rodar no **Android**. O jogo ganhou controles por toque, uma caixa de texto nativa para digitar no celular e uma **tela para configurar o servidor** dentro do jogo. O servidor recebeu só o necessário para ser publicado numa rede Wi-Fi ou num contêiner. As regras do jogo não mudaram: o `dominio` é idêntico ao da Fase 5 (seção 6.8).

Como rodar, controles e opções: [README da fase](../README.md). Publicação do servidor: [servidor/DEPLOY.md](../servidor/DEPLOY.md).

Sumário:

1. [Estado de origem e destino](#1-estado-de-origem-e-destino)
2. [Conceitos aplicados](#2-conceitos-aplicados)
3. [Segurança: decisões e limitações](#3-segurança-decisões-e-limitações)
4. [Decisões de projeto](#4-decisões-de-projeto)
5. [Passo a passo](#5-passo-a-passo)
6. [Testes e evidências](#6-testes-e-evidências)
7. [O que não foi verificado](#7-o-que-não-foi-verificado)
8. [Limitações e próximos passos](#8-limitações-e-próximos-passos)

---

## 1. Estado de origem e destino

### 1.1 Como era (Fase 5)

- O jogo só rodava no **desktop**, com **teclado**. O mouse era ignorado.
- O endereço do servidor era **fixo** ao abrir o jogo (`-Dmissaomarte.servidor`, padrão `http://localhost:8080`). Para trocar, era preciso fechar o jogo e abrir de novo com outra opção.
- O servidor escutava só em `127.0.0.1`: nenhum outro aparelho conseguia falar com ele.
- Um build Gradle para o cliente (`core` e `lwjgl3`) e outro para o servidor.

### 1.2 Como ficou (Fase 6)

- **Cliente:**
  - Novo módulo **`android`**: um `AndroidLauncher` que monta as mesmas peças do desktop. O módulo só entra no build se o Android SDK existir.
  - **Controles por toque**: sete botões virtuais na partida (quatro setas, Embarcar, Som e Abortar), toque em todas as opções e botões dos menus, e a tecla **Voltar** do Android.
  - **Caixa de texto nativa**: no celular, tocar num campo abre o diálogo de texto do sistema.
  - **Tela "Servidor de ranking"** (menu, opção 6, e botão **Servidor** na tela de conta): endereço, porta, HTTPS, **Testar conexão**, **Salvar** e **Restaurar padrão**. O valor salvo fica nas Preferences do libGDX.
  - **Modo toque no desktop** (`-Dmissaomarte.toque=true`): o mouse faz o papel do dedo, para testar sem celular.
- **Servidor:** `GET /api/saude` público, porta também pela variável `PORT`, encerramento gracioso, JAR de nome fixo, `Dockerfile` e o roteiro `DEPLOY.md`.

### 1.3 Equivalências

| Fase 5 | Fase 6 |
|---|---|
| Só `lwjgl3/Lwjgl3Launcher` | Também `android/AndroidLauncher`, que monta as mesmas peças |
| Teclado | Teclado, toque (botões virtuais e menus), tecla Voltar e botões de controle (gamepad) |
| `FitViewport` 800 x 600 | Igual sem o modo toque; `ExtendViewport` 800 x 600 no modo toque, com os botões na faixa extra à direita |
| Digitação pelo teclado (`keyTyped`) | No Android, caixa de texto nativa; o texto passa pelas mesmas regras (`definirTexto`) |
| `-Dmissaomarte.servidor` fixo, lido no launcher | `ConfiguracaoDoServidor` (objeto de valor) + `EnderecoDoServidor` (salvo > padrão do lançador > `localhost:8080`), trocado pela tela de configuração |
| `ServidorHttp(String url)` | `ServidorHttp(Supplier<ConfiguracaoDoServidor>)`: pergunta o endereço a cada requisição |
| `ranking.json` na pasta onde o jogo roda | Igual no desktop; no Android, na pasta privada do aplicativo (`getFilesDir()`) |
| Servidor só em `127.0.0.1:8080` | Endereço e porta por variável de ambiente (`MISSAOMARTE_ENDERECO`, `MISSAOMARTE_PORTA` ou `PORT`) |
| Nenhuma rota pública além de cadastro e login | `GET /api/saude` → `{"status":"ok"}` |
| JAR `missao-marte-servidor-5.0.jar` | JAR `missao-marte-servidor.jar` e imagem Docker |

### 1.4 Arquitetura

```mermaid
flowchart LR
    subgraph cliente [cliente: um build Gradle]
      L[lwjgl3<br/>Lwjgl3Launcher<br/>Plataforma.desktop toque?] --> G
      AN[android<br/>AndroidLauncher<br/>Plataforma.ANDROID<br/>BuildConfig.SERVIDOR_PADRAO] --> G
      subgraph core [core: não conhece a plataforma]
        subgraph G [gdx]
          T[Telas<br/>Menu, Conta, Servidor,<br/>Partida, Rankings...]
          TQ[toque, sem libGDX:<br/>ControleDeToque, BotaoVirtual,<br/>AreaDeToque, Retangulo]
          F[sem libGDX:<br/>FormularioDeServidor,<br/>FormularioDeConta, TeclaDoSistema]
          PR[PreferenciasComoArmazem<br/>adaptador]
          R[rede<br/>ServidorHttp adaptador]
          T --> TQ
          T --> F
        end
        subgraph A [aplicacao]
          AP[Partida, ServicoRanking]
          S[servidor<br/>ServidorDoJogo porta<br/>ArmazemDeTexto porta<br/>ConfiguracaoDoServidor<br/>EnderecoDoServidor]
        end
        D[dominio<br/>idêntico à Fase 5]
        I[infraestrutura<br/>RepositorioRankingJson]
        T --> AP
        T --> S
        R -- implementa --> S
        PR -- implementa --> S
        AP --> D
        I --> AP
      end
    end
    subgraph servidor [servidor: Spring Boot]
      SA[SaudeController<br/>GET /api/saude]
      API[rotas da Fase 5]
    end
    R == HTTP ou HTTPS + JSON ==> SA
    R == HTTP ou HTTPS + JSON ==> API
    PR --> P[(Preferences<br/>desktop: ~/.prefs<br/>Android: pasta privada)]
    I --> J[(ranking.json)]
```

A **regra de dependência** não mudou: as setas apontam para dentro (`gdx` → `aplicacao` → `dominio`). Só `gdx`, `lwjgl3` e `android` importam `com.badlogic` (verificado por busca, seção 6.6, passo 14). O `core` não importa nada do Android. Tudo o que muda entre plataformas chega pronto do lançador: a `Plataforma` (toque e caixa de texto nativa), o `EnderecoDoServidor` com o padrão daquela plataforma e o arquivo do ranking local.

---

## 2. Conceitos aplicados

### 2.1 Os módulos, e por que o `core` não conhece a plataforma

| Módulo | O que tem | Depende de |
|---|---|---|
| `core` | O jogo inteiro: regras (`dominio`), casos de uso (`aplicacao`), arquivo do ranking (`infraestrutura`) e telas (`gdx`) | `gdx` (a biblioteca, sem backend) |
| `lwjgl3` | Só o `Lwjgl3Launcher`: lê as opções `-Dmissaomarte.*`, abre a janela e monta as peças | `core` e o backend LWJGL3 |
| `android` | Só o `AndroidLauncher`, o manifesto, o ícone e as bibliotecas nativas | `core` e o backend Android |

Os lançadores são a **raiz de composição**: eles criam a `FabricaMissao`, o `ServicoRanking`, o `EnderecoDoServidor` e o `ServidorHttp`, e entregam tudo ao `MissaoMarteJogo`. O que é diferente entre eles cabe numa classe pequena:

```java
// gdx/Plataforma.java
public record Plataforma(boolean toque, boolean caixaDeTextoNativa) {
    public static final Plataforma ANDROID = new Plataforma(true, true);
    public static Plataforma desktop(boolean modoToque) { ... }
}
```

As telas perguntam "tem toque?" e "uso a caixa nativa?", e nunca "estou no Android?". Assim, o mesmo `core` roda no desktop, no Android e, no futuro, em outra plataforma, sem `if` espalhado. Também é por isso que o desktop consegue **simular** o celular: basta montar `Plataforma.desktop(true)`.

### 2.2 Como o Android empacota o aplicativo

O APK é um arquivo ZIP com:

| Parte | No nosso APK |
|---|---|
| `AndroidManifest.xml` | Pacote `br.unifor.missaomarte`, `minSdk 26`, `targetSdk 35`, **só** a permissão `INTERNET`, atividade em paisagem (`sensorLandscape`), ícone próprio |
| `classes.dex` | O bytecode Java convertido para a máquina virtual do Android (ART) pelo **D8** |
| `lib/<arquitetura>/libgdx.so` | A parte nativa do libGDX, uma por arquitetura: `armeabi-v7a`, `arm64-v8a`, `x86` e `x86_64` |
| `assets/` | As 18 imagens e 8 sons de `core/assets`, os **mesmos arquivos** do desktop (`assets.srcDirs = [rootProject.file('core/assets')]`) |
| `res/mipmap-*/ic_launcher.png` | O ícone em 5 densidades, gerado por `tools/GeradorDeIcone.java` |

- **`minSdk 26`** (Android 8.0) é a versão mais antiga em que o aplicativo instala. Isso também limita as **APIs do Java** que o código pode usar (seção 2.3).
- **`targetSdk 35`** (Android 15) diz para qual versão o aplicativo foi testado. O sistema aplica as regras dessa versão, como o bloqueio de HTTP (seção 2.6).
- **ABIs**: cada processador precisa da sua `libgdx.so`. As bibliotecas vêm dentro de `.jar` (`gdx-platform-...-natives-arm64-v8a.jar` etc.). A tarefa `copiarNativos` do `android/build.gradle` extrai os `.so` para `android/libs/<arquitetura>/`, que é a pasta de JNI do módulo. Sem isso, o aplicativo abre e fecha na hora (`UnsatisfiedLinkError`).

### 2.3 O que o compilador converte (linguagem) e o que ele não cria (APIs)

O código é Java 17, mas o Android 8.0 não tem a biblioteca padrão do Java 17. São duas coisas diferentes:

- **Linguagem** (sintaxe): `record`, `switch` com seta, `var`, lambdas. O D8 **reescreve** isso em bytecode que o Android antigo entende. Exemplo: o `record ConfiguracaoDoServidor` vira uma classe comum; no `classes.dex` não há referência a `java.lang.Record`.
- **APIs** (métodos de classes do sistema): `String.isBlank()`, `List.copyOf()`, `Duration.toSeconds()`. Essas classes ficam **no aparelho**, não no APK. Se o Android 8 não tem o método, o jogo compila, instala e só quebra com `NoSuchMethodError` quando aquela linha roda.

O D8 tem uma lista pequena de exceções: alguns métodos que ele **copia para dentro do APK** ("backport"), como `List.of()` e `Optional.isEmpty()`. Fora dessa lista, a troca é nossa.

**Como os usos foram procurados.** Uma busca por nome (`grep isBlank`) não basta: é fácil esquecer um método. Por isso criamos `cliente/tools/VerificadorDeApiAndroid.java`, que:

1. roda o `javap -c` nas classes compiladas do `core` e lista toda chamada a `java.*` e `javax.*`;
2. procura cada uma no `api-versions.xml` do SDK, que diz em que API cada método apareceu;
3. descarta as que o D8 converte ou copia;
4. acusa o que sobrou acima da API pedida.

```text
cliente$ java tools/VerificadorDeApiAndroid.java ~/Android/sdk 26
  reescrito pelo D8 (record): java/lang/Record#<init>()V
  convertido pelo D8: java/util/List#of()Ljava/util/List; (API 30)
  convertido pelo D8: java/util/Optional#isEmpty()Z (API 33)
113 classes, 144 referências a java.*/javax.*, 3 convertidas pelo D8.
Nenhuma API acima da 26 sem conversão.
```

O que foi trocado (tudo fora do `dominio`):

| Antes | Depois | Onde | API do original |
|---|---|---|---|
| `String.isBlank()` | `texto.trim().isEmpty()` (método `vazio` no `JsonDoServidor`) | `JsonDoServidor`, `RepositorioRankingJson` | 33 (Java 11) |
| `List.copyOf(lista)` | `Collections.unmodifiableList(new ArrayList<>(lista))` | `ResultadoTurno` | 33 (Java 10) |
| `Map.of(...)` | `HashMap` preenchido + `Collections.unmodifiableMap` | `ImagemDoSimbolo` | 30 (Java 9) |
| `List.of()` | `Collections.emptyList()` | `Acao`, `ResultadoTurno` | 30, mas o D8 converte; trocado mesmo assim, por clareza |
| `Duration.toSeconds()` | `Duration.getSeconds()` (mesmo valor) | `Partida` | **31**. Achado pelo verificador, não pela busca |

O `dominio` usa `List.of()` em `Ranking.java`. Ele ficou **intocado**, porque a fase exige o `dominio` idêntico ao da Fase 5: o D8 copia o `List.of` para o APK, e isso foi conferido no verificador e no emulador com Android 8.0 (API 26), sem `NoSuchMethodError` no logcat.

### 2.4 Eventos de toque, `unproject`, ponteiros e repetição

O libGDX entrega o toque em **pixels da tela**, com a origem **em cima** à esquerda. O jogo desenha em **coordenadas do mundo** (800 x 600 ou mais, origem **embaixo**). A conversão é o `unproject`, feito pelo viewport, que conhece a câmera e as faixas pretas:

```java
// gdx/TelaBase.java
private Vector2 paraMundo(int telaX, int telaY) {
    ponto.set(telaX, telaY);
    return jogo.getViewport().unproject(ponto);
}
```

Com o ponto no mundo, a tela procura o botão. Nos menus, cada região tocável é uma `AreaDeToque` ligada a uma **tecla**, e tocar nela chama o mesmo `keyDown` da tecla (`pressionarTecla`). Por isso o toque não duplica nenhuma lógica: "tocar em 6. Configurar servidor" e "apertar 6" são o mesmo código.

Na partida, cada `BotaoVirtual` vira a **mesma `Acao`** do teclado. A `Partida` recebe `Acao.MOVER_CIMA` e não sabe se veio da tecla `W`, da seta, do dedo ou do direcional de um controle.

**Ponteiros.** Cada dedo na tela tem um identificador (`pointer`). O `ControleDeToque` guarda um mapa `ponteiro → botão`: soltar um dedo solta só o botão daquele dedo. Dá para segurar uma seta com um dedo e tocar em Embarcar com outro.

**Repetição.** As setas repetem enquanto o dedo está apoiado, com a mesma `RepeticaoDeTecla` do teclado (primeiro atraso de 0,28 s, depois a cada 0,14 s). Ela para quando:

- chega o `touchUp` do ponteiro que segura a seta;
- o dedo é arrastado para fora da seta (`touchDragged`);
- o `touchUp` nunca chega (por exemplo, o aplicativo foi para segundo plano): a cada quadro, a `TelaPartida` confere `Gdx.input.isTouched(ponteiro)`.

Só as setas repetem (`BotaoVirtual.repete()`). Embarcar, Som e Abortar disparam uma vez por toque.

### 2.5 Viewports: `FitViewport` e `ExtendViewport`

| | `FitViewport(800, 600)` | `ExtendViewport(800, 600)` |
|---|---|---|
| Usado | Desktop sem o modo toque (como na Fase 5) | Android e desktop com `-Dmissaomarte.toque=true` |
| Tela mais larga que 4:3 | Mantém 800 x 600 e põe **faixas pretas** nas laterais | Mantém a altura 600 e **estende a largura** do mundo (num celular 20:9, cerca de 1300) |
| Tela 4:3 | Ocupa tudo | Ocupa tudo, sem área extra |

O mapa e o painel continuam desenhados entre x = 0 e x = 800, como sempre. No modo toque, os botões vão para a **faixa extra** à direita de x = 800 (`ControleDeToque.organizar(larguraDoMundo)`), e o tamanho deles acompanha a largura da faixa. Se a faixa tiver menos de 150 de largura (telas 4:3 ou quase), os botões vão para cima da parte de baixo do painel lateral (seção 8, limitação das telas 4:3, e a captura `desktop-toque-4x3`).

### 2.6 HTTP sem criptografia no Android, e a exceção do debug

Desde o Android 9 (API 28), um aplicativo com `targetSdk` 28 ou mais **recusa HTTP sem criptografia** por padrão: só HTTPS. Isso protege a senha e o token, que com HTTP viajam legíveis por qualquer um na mesma rede.

O servidor de teste da aula usa HTTP (`http://10.0.2.2:8080` no emulador, `http://192.168.x.y:8080` na rede de casa). A solução foi abrir a exceção **só no build de debug**, com um *manifest placeholder*:

```groovy
// android/build.gradle
buildTypes {
    debug   { manifestPlaceholders = [trafegoSemCriptografia: 'true'] }
    release { manifestPlaceholders = [trafegoSemCriptografia: 'false'] }
}
```

```xml
<!-- android/src/main/AndroidManifest.xml -->
<application android:usesCleartextTraffic="${trafegoSemCriptografia}" ...>
```

Prova (seção 6.4): o manifesto do APK de debug tem `usesCleartextTraffic=true`; o do release, `false`. No emulador Android 15, o APK de release mostrou "Não foi possível conectar ao servidor" para `http://localhost:8080`, e o de debug, no mesmo emulador e com o mesmo túnel, conectou.

### 2.7 Variáveis de ambiente, endereço de escuta e verificação de saúde

O servidor lê a configuração de **variáveis de ambiente**, com padrões seguros:

```properties
# servidor/src/main/resources/application.properties
server.address=${MISSAOMARTE_ENDERECO:127.0.0.1}
server.port=${MISSAOMARTE_PORTA:${PORT:8080}}
```

- **`127.0.0.1`** ("só esta máquina"): o servidor só aceita conexões do próprio computador. Mesmo com o firewall liberado, o celular **não** chega nele.
- **`0.0.0.0`** ("todas as interfaces"): aceita conexões pela placa de rede também. É o que se usa para o celular alcançar o servidor pelo Wi-Fi (caminho A do `DEPLOY.md`) e dentro do contêiner.
- **`PORT`**: muitos provedores de nuvem escolhem a porta e a informam nessa variável. `MISSAOMARTE_PORTA` tem precedência.

Assim, a mesma imagem e o mesmo JAR rodam no computador, na rede de casa e na nuvem, mudando só o ambiente, e nenhum valor sensível vai para o código.

A **verificação de saúde** é uma rota simples que responde se o servidor está no ar: `GET /api/saude` → `200 {"status":"ok"}`, sem token. Quem usa:

- o **Testar conexão** do jogo, que chama a rota no endereço **digitado**, antes de salvar;
- o provedor de nuvem, que pode chamá-la de tempos em tempos e reiniciar o contêiner se ela parar de responder.

Ela não revela nada (nem versão, nem banco, nem usuários). Só o `GET` é público: as outras rotas continuam exigindo token (teste `restoDaApiContinuaProtegido`).

### 2.8 Contêiner e o `Dockerfile`

Um **contêiner** é um processo isolado que leva junto tudo de que precisa (aqui, o Java 17 e o JAR). A **imagem** é o pacote, e o contêiner é a imagem rodando. Assim, o servidor roda igual em qualquer máquina ou provedor que tenha Docker.

O `servidor/Dockerfile` tem **duas etapas**:

| Etapa | O que faz | Por quê |
|---|---|---|
| 1. `FROM eclipse-temurin:17-jdk AS build` | Copia primeiro só o wrapper e os scripts do Gradle e roda `./gradlew --version`; depois copia `src` e roda `bootJar -x test` | A camada do Gradle fica em cache e não é baixada de novo quando só o código muda. O `sed` tira o CRLF do `gradlew` se o repositório veio do Windows |
| 2. `FROM eclipse-temurin:17-jre` | Cria o usuário `missao` sem privilégios e a pasta `/dados`; copia **só** o JAR da etapa 1 | A imagem final não leva JDK, Gradle nem o código-fonte: é menor e tem menos coisas que possam ser exploradas |
| `ENV MISSAOMARTE_ENDERECO=0.0.0.0 MISSAOMARTE_DADOS=/dados` + `VOLUME /dados` | Escuta em todas as interfaces e grava o banco H2 num volume | Dentro do contêiner, quem isola é o Docker. O volume mantém os dados quando o contêiner é recriado |
| `USER missao` + `ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", ...]` | Roda sem ser root e respeita o limite de memória do contêiner | Se o processo for invadido, o estrago fica limitado |

O segredo do token **não** está na imagem: ele chega por `MISSAOMARTE_TOKEN_SEGREDO` no `docker run` ou no painel do provedor. O `build` da imagem **não foi executado** nesta fase (seção 7).

### 2.9 Port and Adapter no nosso código

Desde a Fase 5, o servidor do jogo é uma **porta** (`ServidorDoJogo`, na aplicação) com um **adaptador** (`ServidorHttp`, no `gdx`). Nesta fase entraram mais dois exemplos:

| Porta (aplicação, sem libGDX) | Adaptador (`gdx`) | Adaptador nos testes |
|---|---|---|
| `ArmazemDeTexto`: `ler`, `gravar`, `remover`, `confirmar` | `PreferenciasComoArmazem`: as Preferences do libGDX (arquivo XML em `~/.prefs/` no desktop, `SharedPreferences` privadas no Android) | Um mapa na memória |
| `ServidorDoJogo.verificarSaude(alvo, retorno)` | `ServidorHttp` | Um servidor falso |

O `EnderecoDoServidor` decide qual endereço vale (precedência, valor inválido ignorado, o que é gravado) **sem saber** onde ele é gravado. Por isso ele tem 8 testes que rodam sem janela, e trocar as Preferences por outro armazenamento não muda nenhuma linha dele.

Um detalhe obrigou a porta a chegar por um `Supplier`: as Preferences só existem **depois** do `create()` do jogo, e o lançador monta o `EnderecoDoServidor` **antes**. O armazém só é aberto na primeira leitura:

```java
// lwjgl3/Lwjgl3Launcher.java e android/AndroidLauncher.java
EnderecoDoServidor endereco = new EnderecoDoServidor(padrao,
        () -> new PreferenciasComoArmazem(Gdx.app.getPreferences(PreferenciasComoArmazem.NOME)));
ServidorHttp servidor = new ServidorHttp(endereco::atual);
```

O `ServidorHttp` também recebe um `Supplier` (`endereco::atual`) e pergunta o endereço **a cada requisição**. Ao salvar outro servidor, a próxima chamada já vai para ele, sem recriar o adaptador (teste `enderecoEConsultadoACadaUso`).

### 2.10 Caixa de texto nativa e a thread do jogo

No celular não há teclado físico, e o libGDX não tem campo de texto próprio. Ao tocar num campo, o jogo abre o diálogo de texto do sistema (`Gdx.input.getTextInput`), pela classe `CaixaDeTexto`:

- o campo de **senha** abre **vazio** e com o tipo de teclado de senha (os caracteres aparecem como pontos);
- os outros campos abrem com o valor atual e uma dica (por exemplo, "3 a 20: letras, números, _ ou -").

A resposta chega em **outra thread** (a da interface do Android), e não na thread de desenho. Mexer no formulário de lá seria uma condição de corrida. Por isso a `CaixaDeTexto` repassa o texto com `Gdx.app.postRunnable`, como as respostas da rede já faziam desde a Fase 5. Quando ele chega, a tela confere se ainda está visível antes de aplicá-lo.

O texto não é aceito como veio: os formulários ganharam o método **`definirTexto`**, que aplica a **mesma regra da digitação** a cada caractere. O que não passaria pelo teclado também não passa pela caixa (testes `definirTextoAplicaAsMesmasRegrasDaDigitacao`, em `FormularioDeContaTest` e `FormularioDeServidorTest`).

---

## 3. Segurança: decisões e limitações

### 3.1 O que foi tratado

| Ameaça | Tratamento | Onde |
|---|---|---|
| Endereço digitado que esconde outro destino (`http://x/a@b`, espaço, barra, `@`, `:`) | `ConfiguracaoDoServidor` **recusa** em vez de interpretar. O endereço aceita só letras, números, ponto e hífen; IPv4 com octetos até 255; porta de 1 a 65535. O objeto se valida na criação: se existe, é válido | `ConfiguracaoDoServidor`, 15 testes |
| Senha ou token gravados no aparelho | O `EnderecoDoServidor` grava **só** `servidor.endereco`, `servidor.porta` e `servidor.https` (teste `gravaSoEnderecoPortaEHttpsNuncaSenhaOuToken`). A sessão fica só na memória. No emulador, o `shared_prefs` do aplicativo tinha só essas três chaves | `EnderecoDoServidor` |
| Valor salvo editado à mão ou corrompido | Ignorado: vale o padrão | `valorSalvoInvalidoEIgnorado` |
| HTTP sem criptografia no aplicativo publicado | Só o **debug** aceita HTTP; o **release** só aceita HTTPS (seção 2.6) | `android/build.gradle` |
| Jogador mandando a senha por HTTP para fora sem saber | **Aviso** na tela de configuração quando o endereço usa HTTP fora desta máquina e das redes privadas (10.x, 172.16 a 172.31, 192.168.x, 169.254.x) | `ConfiguracaoDoServidor.avisoDeHttp()` |
| Token usado em outro servidor | Trocar de servidor (ou restaurar o padrão, se ele for outro) **encerra a sessão**: o token só vale no servidor que o emitiu, e não deve ser enviado a outro | `MissaoMarteJogo.trocarServidor` |
| Valor de `-PservidorPadrao` que quebra ou injeta código em `BuildConfig.java` (aspas, barra invertida) | Validado por **expressão regular** antes de virar constante; inválido faz o **build falhar** | `android/build.gradle` |
| Outros aplicativos lendo os dados do jogo | Preferences e `ranking.json` na pasta **privada** do aplicativo; `allowBackup="false"` (o backup do Android não copia os dados) | `AndroidManifest.xml`, `AndroidLauncher` |
| Permissões além do necessário | Só `INTERNET` (conferido no `aapt2 dump badging`) | `AndroidManifest.xml` |
| Servidor exposto na rede sem querer | Padrão `127.0.0.1`; a escuta em `0.0.0.0` só com variável de ambiente, e o `DEPLOY.md` manda liberar a porta no firewall **só para a rede privada** | `application.properties`, `DEPLOY.md` |
| Processo do servidor com privilégios demais no contêiner | Usuário `missao` sem privilégios; imagem sem JDK nem código-fonte | `Dockerfile` |

### 3.2 O que não foi tratado

- **HTTPS de ponta a ponta.** O servidor não tem certificado. No caminho B do `DEPLOY.md`, o HTTPS ficaria por conta do provedor de nuvem (ele recebe HTTPS e repassa HTTP ao contêiner). Na rede de casa e no emulador, o tráfego é HTTP. Por isso o release, que só aceita HTTPS, não fala com o servidor local.
- **Força bruta no login.** Nada limita as tentativas (herdado da Fase 5). O BCrypt deixa cada tentativa mais lenta, mas não bloqueia.
- **Assinatura de release.** O APK de release não é assinado com uma chave nossa. Para testar o bloqueio de HTTP, ele foi assinado com a **chave de debug** (`-Pandroid.injected.signing.*`), o que serve só para teste.
- **Pontuação falsificada.** O servidor confere os limites, mas a pontuação vem do cliente (herdado da Fase 5).
- **Dados perdidos na nuvem gratuita.** Em planos com sistema de arquivos efêmero, o banco H2 some a cada novo deploy (aviso no `DEPLOY.md`).

---

## 4. Decisões de projeto

### 4.1 Versões, e por que não as mais novas

| Item | Versão | Por quê |
|---|---|---|
| Gradle do cliente | 8.7 (wrapper, igual às Fases 2 a 5) | Pedido pelo enunciado. Trocar o Gradle de um build que já funciona traria risco sem ganho |
| Android Gradle Plugin | **8.6.1** | Pela tabela de compatibilidade do AGP, é da série que roda no Gradle 8.7 com JDK 17 e suporta até a API 35. Os AGP mais novos exigem Gradle mais novo |
| `compileSdk` / `targetSdk` | 35 | Pedido pelo enunciado; é a API máxima do AGP 8.6 |
| `minSdk` | 26 (Android 8.0) | Pedido pelo enunciado. Testado num emulador com Android 8.0 |
| build-tools | 34.0.0 | Pedido pelo enunciado |
| libGDX | 1.12.1 | A mesma das Fases 3 a 5 |
| Spring Boot / Gradle do servidor | 4.1.2 / 9.8.2 | Iguais aos da Fase 5 |
| Android cmdline-tools | **13114758** (não a mais nova) | A mais nova (17093898) virou um "Android CLI" que travou na instalação. Só afeta a instalação do SDK, não o projeto |

O lint do Android dá **2 avisos**, ambos intencionais:

- **`DiscouragedApi`**: `screenOrientation="sensorLandscape"`. O jogo foi feito para paisagem; em pé, o mapa e os botões não caberiam.
- **`DataExtractionRules`**: `allowBackup="false"` sem regras de extração. Desligamos o backup de propósito, para as Preferences e o ranking local não saírem do aparelho.

### 4.2 Módulo `android` condicional

O `settings.gradle` procura o SDK no `local.properties` (`sdk.dir`) ou nas variáveis `ANDROID_HOME` / `ANDROID_SDK_ROOT`, e só inclui o módulo se a pasta `platforms` existir. Sem o SDK, o Gradle mostra "Android SDK não encontrado ... módulo android fora do build", e o desktop compila e testa normalmente. Assim, quem só tem o desktop (o Levi e o Leonardo, no Windows) continua trabalhando sem instalar o Android.

### 4.3 Modo toque no desktop

O enunciado pede, e na prática foi o que permitiu desenvolver rápido: o desktop com `-Dmissaomarte.toque=true` abre uma janela de 1200 x 540 (20:9, como um celular deitado), usa o `ExtendViewport` e mostra os botões virtuais. O mouse faz o papel do dedo (o clique é um toque com o ponteiro 0). Sem a opção, o desktop é **idêntico** à Fase 5: `touchDown` devolve `false` logo na primeira linha, e o mouse continua ignorado.

O modo toque do desktop não substitui o celular: ele não tem vários dedos, caixa de texto nativa nem tecla Voltar. Esses pontos foram testados nos emuladores e num celular de verdade (seção 6.6).

### 4.4 Servidor com mudanças mínimas

Cada mudança, e o motivo:

| Arquivo | Mudança | Para quê |
|---|---|---|
| `saude/SaudeController.java` (novo) | `GET /api/saude` → `{"status":"ok"}`, com `@Tag` e `@Operation` | Testar conexão pelo jogo e verificação de saúde do provedor. As anotações põem a rota na seção **Saúde** do Swagger UI |
| `seguranca/ConfiguracaoSeguranca.java` | `requestMatchers(HttpMethod.GET, "/api/saude").permitAll()` | A rota é pública, e só o `GET` |
| `documentacao/ConfiguracaoOpenApi.java` | Versão `6.0` na descrição OpenAPI | O resto do Swagger (springdoc, leitura pública, esquema `bearer`) veio pronto da Fase 5 |
| `application.properties` | Porta: `MISSAOMARTE_PORTA`, senão `PORT`, senão 8080; `server.shutdown=graceful` com 20 s | Provedores de nuvem informam a porta em `PORT`; o `docker stop` espera as requisições em andamento |
| `build.gradle` | Versão 6.0; JAR `missao-marte-servidor.jar` (sem versão); o JAR "plain" não é gerado | O `Dockerfile` e o `DEPLOY.md` usam sempre o mesmo nome |
| `Dockerfile`, `.dockerignore`, `DEPLOY.md` (novos) | Imagem e roteiro de publicação | Seção 2.8 e o `DEPLOY.md` |
| `requests.http` | Exemplo do `/api/saude` | Documentação |

O endereço de escuta por variável (`MISSAOMARTE_ENDERECO`) **já existia** desde a Fase 5. As rotas da Fase 5 não mudaram: os 54 testes delas (8 do Swagger) continuam passando sem alteração.

O Swagger UI da Fase 6 (`/swagger-ui.html`), com a versão 6.0 e a seção **Saúde** sem cadeado:

![Swagger UI da Fase 6](img/swagger-saude.png)

### 4.5 Padrões usados, e onde

| Padrão | Onde | Segue de fato? |
|---|---|---|
| **Port and Adapter** | `ArmazemDeTexto` / `PreferenciasComoArmazem`; `ServidorDoJogo` / `ServidorHttp` | Sim: a porta fica na aplicação, sem libGDX, e há adaptadores diferentes para o jogo e para os testes |
| **Raiz de composição** (injeção de dependência manual) | `Lwjgl3Launcher` e `AndroidLauncher` | Sim: só eles criam as peças; o `core` recebe tudo pronto |
| **Objeto de valor** | `ConfiguracaoDoServidor` (`record` imutável, validado no construtor, igualdade por valor) | Sim |
| **Command** | `BotaoVirtual.acao()` devolve a mesma `Acao` do teclado | Sim: o mesmo comando, de três origens (teclado, toque, controle) |
| **Strategy** (parecido) | `FitViewport` ou `ExtendViewport` conforme a `Plataforma` | Só **parece**: a escolha é um `if` no `create()`, sem interface nossa. Quem tem as estratégias é o libGDX (`Viewport`) |
| **Adapter** (de entrada) | `TeclaDoSistema` (Voltar → Esc) e `AreaDeToque` (toque → tecla) | Parecido: traduzem um evento em outro para as telas não mudarem; são funções simples, não objetos que embrulham uma interface |

### 4.6 Lógica de toque sem libGDX

O enunciado pede, e nós fizemos: layout e tradução ficam em classes **sem libGDX** (`gdx/toque`: `Retangulo`, `BotaoVirtual`, `ControleDeToque`, `AreaDeToque`; e `TeclaDoSistema`). Elas usam só números e os códigos `int` de `Input.Keys`, que são constantes. Assim, "os botões não se sobrepõem em nenhuma largura" virou um teste (`botoesFicamDentroDaAreaESemSobreposicaoEmTodasAsLarguras`, com as larguras de 4:3, 16:10, 16:9, 20:9 e mais largas, de 800 a 1500), e não uma conferência no olho.

### 4.7 Textos de ajuda por modo

As dicas do rodapé falavam de teclas ("Enter: ver o ranking global", "Som: ligado (M)"), que não existem no celular. A `TelaBase` ganhou `dica(teclado, toque)`, e cada tela mostra o texto do modo em uso: por exemplo, "Toque em Continuar para ver o ranking global" e "Som: ligado", sem o "(M)". No desktop sem toque, os textos são os da Fase 5 (captura `desktop-teclado-partida`).

---

## 5. Passo a passo

Na ordem em que foi feito:

**03/12/2026**

1. **Leitura do enunciado** e decisões aprovadas pelo grupo: `dominio` idêntico (deixar o D8 converter o `List.of` e provar num emulador API 26), emuladores API 26 e 35 para o desenvolvimento. O Swagger ficou fora desta fase (depois, foi feito na Fase 5: passo 14).
2. **Estrutura**: `fases/fase-6-android` copiada da Fase 5, sem `build`, `.gradle`, `dados` e `ranking.json`.
3. **Android SDK** em `~/Android/sdk`: cmdline-tools, platform-tools, `platforms;android-35`, `build-tools;34.0.0`, emulador e as imagens `android-26` e `android-35` (x86_64). Licenças aceitas pelo Pedro. AVDs `mm-api26` e `mm-api35` (Pixel 5).
4. **Build**: `settings.gradle` com o módulo condicional, `build.gradle` da raiz com `allprojects` (o plugin `java` só em `core` e `lwjgl3`), `android/build.gradle` com AGP 8.6.1, `copiarNativos` e `-PservidorPadrao` validado.
5. **Compatibilidade**: o `VerificadorDeApiAndroid` e as trocas da seção 2.3.
6. **Configuração do servidor**: `ConfiguracaoDoServidor`, `ArmazemDeTexto`, `EnderecoDoServidor`, `PreferenciasComoArmazem`, `ServidorHttp` com `Supplier`, `FormularioDeServidor` e `TelaServidor`.
7. **Toque**: `Plataforma`, `gdx/toque`, `TelaBase` (toque, `unproject`, `AreaDeToque`), botões em todas as telas, `TeclaDoSistema` e o `setCatchKey(BACK)`, `CaixaDeTexto` e `definirTexto`.
8. **`AndroidLauncher`**, manifesto, tema e ícone (`tools/GeradorDeIcone.java`).
9. **Servidor**: `/api/saude`, porta, encerramento gracioso, JAR, `Dockerfile` e `DEPLOY.md`.
10. **Testes** (58 novos no cliente, 4 no servidor) e **validação** no desktop (Xephyr, modo toque e teclado) e nos dois emuladores.

**05/12/2026**

11. **Ajuste dos textos** de ajuda por modo (seção 4.7), `clean build` e o verificador de novo.
12. **Capturas** novas nos emuladores e no desktop, e a revalidação do roteiro da seção 6.6.
13. **Documentação**: este tutorial e os READMEs.
14. **Swagger**: feito na Fase 5 (tutorial da Fase 5, seção 2.9) e trazido para cá junto com a cópia. Aqui, só a versão `6.0`, a seção **Saúde** e o aviso do `DEPLOY.md`; um teste novo confere o `/api/saude` na descrição OpenAPI, sem cadeado.

**08/12/2026**

15. **Celular de verdade** (Samsung Galaxy A32, Android 13), na rede Wi-Fi de casa: instalação pelo `adb`, partida vencida só com toques e resultado enviado ao servidor pelo Wi-Fi, sem `adb reverse` (seção 6.6, passos 15 e 16).

### Problemas reais encontrados

Dois pontos de atenção do enunciado foram evitados desde o início: o `gdx` declarado também no módulo `android` ("cannot access Application") e o `setCatchKey(BACK)` (senão o Android fecha o aplicativo). Os problemas abaixo apareceram de fato:

| Problema | Causa | Solução |
|---|---|---|
| O `sdkmanager` mais novo travava na instalação | As cmdline-tools 17093898 viraram um "Android CLI" diferente | Usar as cmdline-tools 13114758 |
| `Duration#toSeconds` (API 31) no `Partida` | Método do Java 9, que o Android 8 não tem. A busca por nome não achou, porque não estava na lista de suspeitos | O `VerificadorDeApiAndroid` acusou. Trocado por `getSeconds()`, que dá o mesmo valor aqui. Como controle, o verificador rodado nas classes da Fase 5 acusa esse mesmo método |
| `Map.of`, `List.copyOf` e `isBlank` fora do `dominio` | APIs do Java 9 a 11 | Trocadas (seção 2.3) |
| No modo toque, as dicas mandavam apertar teclas ("Enter", "(M)") | Textos herdados do desktop | Dicas por modo (seção 4.7) |
| No Android 15, a caixa de texto nativa ocupa a tela toda em paisagem | Comportamento do teclado virtual do sistema em paisagem | Nenhuma: é o sistema. O texto volta ao jogo normalmente. Registrado para o tutorial |
| No primeiro boot do emulador, "System UI isn't responding" | O emulador ainda terminando de iniciar o Android (não é o jogo) | Tocar em "Wait" |
| No teste do Wi-Fi, o celular não alcançava o computador (o `ping` dele para o IP do computador não respondia) | Os dois estavam em redes Wi-Fi **diferentes** da mesma casa (faixas `192.168.0.x` e `192.168.100.x`) | Conectar o celular na mesma rede do computador. O `ping` passou a responder, e o teste seguiu sem mudar nada no jogo nem no servidor |

---

## 6. Testes e evidências

### 6.1 O que cada teste cobre

**Servidor: 59 testes** (os 54 da Fase 5, sem alteração, e mais 5):

| Classe | Testes | O que verifica |
|---|---|---|
| `SaudeApiTest` (novo) | 5 | `/api/saude` responde 200 `{"status":"ok"}` sem token; com token também; só o `GET` é público (outro método → 401); aparece na descrição OpenAPI sem exigir token; o resto da API continua protegido (401 sem token) |
| As 8 classes da Fase 5 | 54 | Iguais à Fase 5 (tutorial da Fase 5, seção 6.1): as rotas não mudaram de comportamento |

**Cliente: 242 testes** (os 184 da Fase 5 e mais 58). Nenhum abre janela, usa OpenGL, rede ou o SDK do Android:

| Classe | Testes | O que verifica |
|---|---|---|
| `ConfiguracaoDoServidorTest` (novo) | 15 | URL montada; normalização (espaços, maiúsculas, ponto final); endereço vazio; **URL, caminho, usuário, espaço e dois-pontos recusados em vez de interpretados**; rótulo vazio ou hífen na ponta; IP com octeto acima de 255 ou quantidade errada; IP nos limites; porta fora da faixa; `lerPorta` só com dígitos; `deUrl` com e sem porta e recusando outro protocolo; redes privadas; aviso só quando o HTTP sai da rede local; igualdade por valor |
| `EnderecoDoServidorTest` (novo) | 8 | Sem valor salvo usa o padrão; valor salvo tem precedência; padrão do lançador vazio ou inválido vira `localhost`; o armazém **só é aberto na primeira leitura**; salvar grava, confirma e vale na hora; restaurar apaga e volta ao padrão; valor salvo inválido é ignorado; **só endereço, porta e HTTPS são gravados** |
| `ControleDeToqueTest` (novo) | 11 | O retângulo contém o ponto, inclusive nas bordas; retângulos que só encostam não se sobrepõem; **botões dentro da área e sem sobreposição em seis larguras, de 800 (4:3) a 1500**; tela larga usa a faixa extra sem cobrir o mundo; tela 4:3 usa a área sobre o painel; cada botão vira a mesma ação da tecla; só as setas repetem; tocar no centro acha o botão; **cada ponteiro solta só o próprio botão**; toque fora não segura nada; `AreaDeToque` devolve a primeira que contém o ponto |
| `FormularioDeServidorTest` (novo) | 10 | Preenche com o servidor em uso; endereço só com letras, números, ponto e hífen; porta até 5 dígitos; limite de 253 do DNS; HTTPS alterna por comando; **`definirTexto` com as mesmas regras da digitação**; apagar; troca de campo nos dois sentidos; montar devolve a configuração validada; montar recusa endereço vazio, IP inválido e porta fora da faixa |
| `PreferenciasComoArmazemTest` (novo) | 3 | Chave ausente devolve `null`; grava, lê e remove; `confirmar` chama o `flush` (com uma `Preferences` falsa, sem libGDX rodando) |
| `TeclaDoSistemaTest` (novo) | 2 | Voltar vira Esc; as demais teclas passam sem mudança |
| `FormularioDeContaTest` | 10 → 14 | Mais: `definirTexto` com as mesmas regras; a senha é substituída e descarta caracteres de controle; `definirTexto` não muda o campo ativo; `selecionar` escolhe o campo tocado |
| `JsonDoServidorTest` | 14 → 16 | Mais: leitura do `status` da saúde; o `vazio` faz o papel do `isBlank` |
| `ServidorHttpConversaoTest` | 6 → 7 | Mais: o endereço é **consultado a cada uso** (troca vale na hora) |
| `TecladoParaAcaoTest` | 5 → 7 | Mais: direcional do controle move como as setas; botão A embarca e B aborta |

As demais classes são as da Fase 5, sem alteração. O `RoteiroComSementeTest` (semente 4, mesmas teclas, 58 pontos) continua passando, o que reforça que as regras não mudaram.

### 6.2 `gradlew --version`, `gradlew test` e `gradlew clean build`

Linux, JDK 17 (Temurin 17.0.21.1), 05/12/2026:

```text
servidor$ ./gradlew --version
Gradle 9.8.2
Launcher JVM:  17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)

servidor$ ./gradlew clean test
BUILD SUCCESSFUL in 38s          (59 testes, 0 falhas)

cliente$ ./gradlew --version
Gradle 8.7

cliente$ ./gradlew clean build
> Task :android:lintReportDebug
...
BUILD SUCCESSFUL in 1m 7s        (242 testes, 0 falhas; APKs de debug e release gerados)
```

Sem o SDK (`local.properties` ausente e sem `ANDROID_HOME`), o `clean build` mostra "Android SDK não encontrado ... módulo android fora do build" e compila e testa `core` e `lwjgl3` normalmente.

### 6.3 Inspeção do APK

```text
cliente$ aapt2 dump badging android/build/outputs/apk/debug/android-debug.apk
package: name='br.unifor.missaomarte' versionCode='6' versionName='6.0' ... compileSdkVersion='35'
sdkVersion:'26'
targetSdkVersion:'35'
uses-permission: name='android.permission.INTERNET'
application-label:'Missão Marte'
application: label='Missão Marte' icon='res/mipmap-mdpi-v4/ic_launcher.png'
launchable-activity: name='br.unifor.missaomarte.android.AndroidLauncher'
native-code: 'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'

cliente$ unzip -l android/build/outputs/apk/debug/android-debug.apk
lib/arm64-v8a/libgdx.so
lib/armeabi-v7a/libgdx.so
lib/x86/libgdx.so
lib/x86_64/libgdx.so
assets/imagens/... (18 imagens)  assets/sons/... (8 sons)
res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}-v4/ic_launcher.png
```

O APK de debug tem 2,9 MB. **Só uma permissão** (`INTERNET`), as **quatro ABIs**, os 26 assets de `core/assets` e o ícone em 5 densidades.

**`-PservidorPadrao`:**

```text
cliente$ ./gradlew :android:generateDebugBuildConfig '-PservidorPadrao=http://x/a"b'
> -PservidorPadrao inválido: use http(s)://endereço[:porta], só com letras, números, ponto e hífen no endereço (ex.: http://10.0.2.2:8080).
BUILD FAILED

cliente$ ./gradlew :android:generateDebugBuildConfig -PservidorPadrao=http://10.0.2.2:8080
BuildConfig.java:  public static final String SERVIDOR_PADRAO = "http://10.0.2.2:8080";
```

### 6.4 `usesCleartextTraffic` no debug e no release

```text
cliente$ aapt2 dump xmltree android/build/outputs/apk/debug/android-debug.apk --file AndroidManifest.xml
  A: http://schemas.android.com/apk/res/android:usesCleartextTraffic(0x010104ec)=true

cliente$ grep -o 'usesCleartextTraffic="[a-z]*"' android/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml
usesCleartextTraffic="false"

cliente$ aapt2 dump xmltree android/build/outputs/apk/release/android-release-unsigned.apk --file AndroidManifest.xml
  A: http://schemas.android.com/apk/res/android:usesCleartextTraffic(0x010104ec)=false
```

No emulador Android 15, com o mesmo servidor HTTP e o mesmo túnel, o release mostrou "Não foi possível conectar ao servidor" (captura `android-release-recusa-http`) e o debug conectou.

### 6.5 `/api/saude`, endereço de escuta e porta

Servidor iniciado pelo JAR, com banco vazio:

```text
$ MISSAOMARTE_ENDERECO=0.0.0.0 MISSAOMARTE_PORTA=9090 java -jar build/libs/missao-marte-servidor.jar
$ curl -i localhost:9090/api/saude              → 200 {"status":"ok"}
$ curl -i http://<IP da máquina>:9090/api/saude → 200 {"status":"ok"}
$ curl -i localhost:9090/api/ranking            → 401 (sem token)
$ ss -ltn → LISTEN *:9090

$ PORT=7070 java -jar build/libs/missao-marte-servidor.jar     (sem MISSAOMARTE_ENDERECO)
$ curl localhost:7070/api/saude                 → 200 {"status":"ok"}
$ curl http://<IP da máquina>:7070/api/saude    → conexão recusada
$ ss -ltn → LISTEN [::ffff:127.0.0.1]:7070
```

O segundo caso mostra os dois pontos ao mesmo tempo: a porta veio da variável `PORT`, e, sem `MISSAOMARTE_ENDERECO`, o servidor só escuta em `127.0.0.1`, então o IP da máquina é recusado. Ao parar o processo, o log mostra `Commencing graceful shutdown` e `Graceful shutdown complete`.

### 6.6 Roteiro de validação

Desktop no Linux (Xephyr) e emuladores Android 8.0 (API 26) e Android 15 (API 35), com o servidor local. Em 08/12, também num celular de verdade, um Samsung Galaxy A32 com Android 13 (passos 15 e 16).

| # | Passo | Resultado |
|---|---|---|
| 1 | `gradlew --version` nos dois subprojetos | OK: Gradle 8.7 e 9.8.2, JVM 17 (seção 6.2) |
| 2 | `gradlew test` (servidor) e `gradlew clean build` (cliente) | OK: 59 e 242 testes, `BUILD SUCCESSFUL` |
| 3 | Desktop **sem** o modo toque | OK: janela 800 x 600, teclado, HUD "Som: ... (M)" e rodapé de teclas como na Fase 5; o mouse é ignorado (`desktop-teclado-partida`) |
| 4 | Desktop **com** `-Dmissaomarte.toque=true`, partida vencida só com cliques | OK: semente 4, Médio, 37 cliques: 5 resgates, 2 colisões, **58 pontos**, o mesmo resultado do roteiro das Fases 4 e 5 (`desktop-toque-partida`, `desktop-toque-fim`, `desktop-toque-ranking-local`) |
| 5 | Testar conexão com o servidor no ar e sem servidor | OK: "Conexão OK: http://... respondeu (status ok)" (`android-configurar-servidor`); com o servidor desligado, "Falha no teste: Não foi possível conectar ao servidor", sem exceção (`desktop-servidor-teste-falha`) |
| 6 | HTTP com nome público; endereço vazio ou IP inválido | OK: o aviso aparece para `jogo.exemplo.com` (`android-aviso-http`, Android 8); `192.168.0.300` mostra "IP inválido: use quatro números de 0 a 255" (`desktop-servidor-ip-invalido`). Que nada é salvo é garantido pelo `montar` recusar (teste `montarRecusaEnderecoVazioIpInvalidoEPortaForaDaFaixa`) |
| 7 | Salvar, fechar e abrir; Restaurar padrão | OK no desktop (salvou `127.0.0.1`, reabriu com ele, restaurou `localhost:8080`) e no Android 15 (salvou `10.0.2.2:8080`, `force-stop`, reabriu com ele). O `shared_prefs` do aplicativo tinha só endereço, porta e HTTPS |
| 8 | Trocar de servidor logado encerra a sessão | OK: "Salvo. Sua sessão foi encerrada: entre de novo neste servidor." (`desktop-servidor-troca-encerra-sessao`) |
| 9 | `assembleDebug`, `aapt2 dump badging`, ABIs e assets | OK (seção 6.3) |
| 10 | `usesCleartextTraffic` no debug e no release | OK: `true` e `false` (seção 6.4) |
| 11 | `-PservidorPadrao` inválido e válido | OK: o build falha; o válido vai para `BuildConfig` (seção 6.3) |
| 12 | `/api/saude` sem token; `/api/ranking` sem token | OK: 200 e 401 (seção 6.5) |
| 13 | Escuta em todas as interfaces e outra porta | OK: respondeu por `localhost` e pelo IP da máquina na porta 9090 (seção 6.5) |
| 14 | `com.badlogic` restrito; `dominio` e fases anteriores intactos | OK: nenhum arquivo fora de `gdx` importa `com.badlogic` no `core`; `dominio` idêntico por hash (seção 6.8); `git status` mostra só `fases/fase-6-android/` como novo |
| 15 | No celular | OK num **celular de verdade** (Galaxy A32, Android 13, teclado Samsung), em 08/12: `adb install -r android-debug.apk` sem erro; o jogo abriu sem erro no logcat; endereço do servidor e conta digitados pelas caixas nativas; partida vencida **só com toques** (Difícil, 77 pontos), sem travamentos percebidos; tecla Voltar e botão Som como nos emuladores. Antes, nos **emuladores**: no Android 15, conta criada pelas caixas nativas (a senha abre vazia e aparece mascarada), partida vencida **só com toques** (Fácil, 50 pontos), resultado enviado ("Resultado enviado ao servidor."; `POST /api/partidas` → 201 no log do servidor em 03/12) e mostrado no ranking global e no histórico; no Android 8.0, partida com a seta segurada (8 movimentos em 1,2 s) e nenhum `FATAL`, `NoSuchMethodError` ou `NoClassDefFoundError` no logcat. No Android 8.0, a tecla Voltar abortou a partida e, no menu, fechou o jogo; no Android 15, Home e voltar ao jogo mantiveram a tela, sem recriar o jogo |
| 16 | Celular alcançando o servidor **pelo Wi-Fi** (caminho A do `DEPLOY.md`) | OK em 08/12, na rede de casa, sem `adb reverse`: servidor com `MISSAOMARTE_ENDERECO=0.0.0.0` e `MISSAOMARTE_TOKEN_SEGREDO`; celular e computador na mesma rede Wi-Fi; `GET /api/saude` pedido **pelo celular** → 200; na tela de configuração, o IP do computador e a porta 8080, com "Testar conexão" OK; o menu mostrou "Piloto: ... (conectado ao ranking global)" e a vitória do passo 15 apareceu em `GET /api/ranking` |

### 6.7 Capturas de tela

Android 15 (emulador, 2340 x 1080, reduzidas pela metade):

| | |
|---|---|
| ![Menu logado](img/android-menu-logado.png) | ![Partida no modo toque](img/partida-toque.png) |
| ![Caixa nativa do nome](img/android-caixa-nome.png) | ![Caixa nativa da senha, mascarada](img/android-caixa-senha.png) |
| ![Vitória enviada](img/android-vitoria-enviada.png) | ![Ranking global](img/android-ranking-global.png) |
| ![Histórico](img/android-historico.png) | ![Configurar servidor: conexão OK e sessão encerrada](img/android-configurar-servidor.png) |
| ![Release recusa HTTP](img/android-release-recusa-http.png) | |

Android 8.0 (API 26):

| | |
|---|---|
| ![Aviso de HTTP fora da rede local](img/android-aviso-http.png) | ![Partida no Android 8.0](img/android8-partida.png) |

Desktop com `-Dmissaomarte.toque=true` (janela 1200 x 540):

| | |
|---|---|
| ![Menu](img/desktop-toque-menu.png) | ![Partida](img/desktop-toque-partida.png) |
| ![Fim de partida](img/desktop-toque-fim.png) | ![Ranking local](img/desktop-toque-ranking-local.png) |
| ![Teste de conexão sem servidor](img/desktop-servidor-teste-falha.png) | ![IP inválido](img/desktop-servidor-ip-invalido.png) |
| ![Troca de servidor encerra a sessão](img/desktop-servidor-troca-encerra-sessao.png) | ![Janela 4:3: botões sobre o painel](img/desktop-toque-4x3.png) |

Desktop sem o modo toque (800 x 600, como na Fase 5):

![Partida pelo teclado](img/desktop-teclado-partida.png)

### 6.8 Comparação por hash

`sha256sum` dos fontes do `dominio`, na Fase 5 e na Fase 6 (12 primeiros caracteres):

| Arquivo | Fase 5 | Fase 6 |
|---|---|---|
| Asteroide.java | d39510236a4e | d39510236a4e |
| Astronauta.java | a7ed2ee59a9d | a7ed2ee59a9d |
| Dificuldade.java | 908fb4c413de | 908fb4c413de |
| Direcao.java | 31002cdebbc6 | 31002cdebbc6 |
| Engenheiro.java | 1af8c668b562 | 1af8c668b562 |
| Evento.java | d9745b088f36 | d9745b088f36 |
| Inimigo.java | c177a11e317b | c177a11e317b |
| Mapa.java | c48777ecdedf | c48777ecdedf |
| Missao.java | 78752ad7f46b | 78752ad7f46b |
| Nave.java | db3f71093e82 | db3f71093e82 |
| ObjetoRenderizavel.java | 89c199fc4f23 | 89c199fc4f23 |
| Passageiro.java | f762fe855ea5 | f762fe855ea5 |
| PlataformaDePouso.java | 05b92910d3f4 | 05b92910d3f4 |
| Posicao.java | c993811285d7 | c993811285d7 |
| Professor.java | 5bc252f7c960 | 5bc252f7c960 |
| Ranking.java | 82c3c9f3aec6 | 82c3c9f3aec6 |
| RegistroRanking.java | 752704be521d | 752704be521d |
| StatusMissao.java | 31bd8e5c0732 | 31bd8e5c0732 |
| TipoEvento.java | 4426bfaff1a6 | 4426bfaff1a6 |

Os 19 arquivos são idênticos. O que mudou fora do `dominio`, e por quê:

| Arquivo | Novo ou alterado | Por quê |
|---|---|---|
| `aplicacao/Acao`, `aplicacao/ResultadoTurno`, `aplicacao/Partida` | Alterados | APIs ausentes no Android 8 (`List.of`, `List.copyOf`, `Duration.toSeconds`), seção 2.3. Mesmo comportamento |
| `infraestrutura/RepositorioRankingJson` | Alterado | `isBlank` → `trim().isEmpty()` (Android 8) |
| `aplicacao/servidor/ServidorDoJogo` | Alterado | Novo método `verificarSaude(alvo, retorno)` |
| `aplicacao/servidor/ConfiguracaoDoServidor`, `ConfiguracaoInvalidaException`, `EnderecoDoServidor`, `ArmazemDeTexto` | Novos | Configuração do servidor no jogo, sem libGDX (seções 2.9 e 3.1) |
| `gdx/Plataforma`, `gdx/CaixaDeTexto`, `gdx/PreferenciasComoArmazem`, `gdx/TeclaDoSistema` | Novos | O que muda entre plataformas, caixa nativa, adaptador das Preferences, tecla Voltar |
| `gdx/toque/*` (4 arquivos) | Novos | Layout e estado dos botões, sem libGDX |
| `gdx/FormularioDeServidor`, `gdx/TelaServidor` | Novos | Tela de configuração do servidor |
| `gdx/MissaoMarteJogo` | Alterado | Recebe `EnderecoDoServidor` e `Plataforma`; `ExtendViewport` no modo toque; `setCatchKey(BACK)`; troca de servidor encerra a sessão |
| `gdx/TelaBase` | Alterado | Toque (`unproject`, `AreaDeToque`), botões desenhados, caixa nativa, dicas por modo, Voltar → Esc |
| `gdx/TelaMenu`, `TelaConta`, `TelaNovaPartida`, `TelaPartida`, `TelaPausa`, `TelaRanking`, `TelaRankingGlobal`, `TelaHistorico` | Alterados | Áreas e botões de toque, dicas do modo toque; menu com a opção 6; conta com o botão **Servidor** (e `F3`); partida com os botões virtuais e a repetição por ponteiro |
| `gdx/Hud` | Alterado | Rodapé do modo toque e "Som: ligado" sem o "(M)" |
| `gdx/FormularioDeConta` | Alterado | `definirTexto` e `selecionar` |
| `gdx/TecladoParaAcao` | Alterado | Botões A e B do controle |
| `gdx/ImagemDoSimbolo`, `gdx/rede/JsonDoServidor`, `gdx/rede/ServidorHttp` | Alterados | APIs do Android 8; `lerSaude`; endereço consultado a cada requisição |
| `lwjgl3/Lwjgl3Launcher`, `lwjgl3/build.gradle` | Alterados | `-Dmissaomarte.toque`, janela 1200 x 540, `EnderecoDoServidor` |
| `settings.gradle`, `build.gradle`, `.gitignore` | Alterados | Módulo `android` condicional, repositório `google()`, versão 6.0, `android/libs` ignorado |
| `android/*`, `tools/GeradorDeIcone.java`, `tools/VerificadorDeApiAndroid.java` | Novos | Módulo Android, ícone e verificador de API |

---

## 7. O que não foi verificado

Com honestidade, e como verificar:

| Não verificado | Por quê | Como verificar |
|---|---|---|
| **Outros celulares, e o Android 8 num aparelho de verdade** | O celular de verdade foi um só (Galaxy A32, Android 13, passos 15 e 16 da seção 6.6). O Android 8.0 foi visto só no emulador, e o desempenho foi avaliado jogando, sem medir quadros por segundo | Repetir os passos 15 e 16 em outros aparelhos. O toque com dois dedos ao mesmo tempo (seta segurada e outro botão) também não foi testado de propósito |
| **Wi-Fi da universidade** | O teste pelo Wi-Fi (passo 16) foi feito numa rede de casa. Redes de universidade costumam isolar os aparelhos entre si | Repetir o passo 16 na rede da Unifor. Se não funcionar, usar o `adb reverse` (seção "A" do `DEPLOY.md`) |
| **`docker build` e `docker run`** | O Docker não está instalado na máquina de desenvolvimento | Seção "B. Contêiner na nuvem" do `DEPLOY.md`: `docker build -t missao-marte-servidor .` e `curl localhost:8080/api/saude` |
| **Publicação na nuvem** | Não exigida pelo enunciado | Caminho B do `DEPLOY.md` |
| **Controle Bluetooth** | Não temos um controle | Parear um controle, abrir uma partida e usar o direcional, A e B. O mapeamento está coberto por teste (`TecladoParaAcaoTest`) |
| **APK de release com uma chave nossa** | Fora do escopo | `keytool` para criar a chave e `signingConfigs` no `android/build.gradle` |
| **Som no Android** | Os emuladores rodaram sem saída de áudio (`-no-audio`); o áudio da Fase 4 já era validado só por carregamento | Jogar com som num celular |
| **Windows** | Esta fase foi feita no Linux | O revisor roda os comandos do README no PowerShell (o modo toque no desktop e os testes não precisam do SDK) |

---

## 8. Limitações e próximos passos

1. **Telas 4:3 (tablets).** Sem faixa extra, os botões ficam por cima da parte de baixo do painel lateral e cobrem as mensagens do turno (captura `desktop-toque-4x3`). Um **layout para tablets**, com o painel mais estreito ou os botões embaixo do mapa, seria uma boa evolução para a **Fase 7**.
2. **HTTPS de ponta a ponta.** O APK de release só aceita HTTPS, mas o servidor não tem certificado. Na Fase 7, publicar o servidor atrás do HTTPS de um provedor (caminho B do `DEPLOY.md`) ou com um certificado próprio (Let's Encrypt num proxy reverso) permitiria usar o release.
3. **Assinatura e publicação do aplicativo.** Criar uma chave de release, assinar e gerar um AAB para uma loja. Exige guardar a chave fora do repositório.
4. **Sem fila de reenvio.** No celular, a conexão cai com frequência. Se o envio falhar e o jogador desistir, o resultado se perde (herdado da Fase 5). Um arquivo de envios pendentes, reenviados na próxima conexão, resolveria.
5. **Ranking único para todas as dificuldades** (herdado da Fase 5). Um `?dificuldade=` no `GET /api/ranking` e abas na tela.
6. **Força bruta no login e pontuação vinda do cliente** (seção 3.2). A verificação por repetição (o servidor rejoga a partida com a semente e as ações) continua sendo a melhor candidata para a Fase 7.
7. **Swagger UI ligado por padrão.** Bom na rede local e na apresentação, mas num servidor publicado mostra todas as rotas a quem acessar. O `DEPLOY.md` manda desligá-lo na nuvem (`SPRINGDOC_SWAGGERUI_ENABLED=false` e `SPRINGDOC_APIDOCS_ENABLED=false`). Uma alternativa seria desligá-lo por padrão no `Dockerfile`.
8. **Tempo de espera fixo de 5 s.** Num servidor gratuito "dormindo" (partida a frio), o primeiro acesso passa do tempo e o jogo mostra "Não foi possível conectar". Tentar de novo resolve; um tempo maior só no Testar conexão seria uma melhoria simples.
