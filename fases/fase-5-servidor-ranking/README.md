# Fase 5 — Servidor de ranking

Até a Fase 4, o ranking era um arquivo `ranking.json` no computador de cada jogador. Qualquer um podia editá-lo, e não existia o conceito de usuário. Nesta fase:

- **servidor** (Spring Boot): cadastro, login com token JWT, histórico de partidas e **ranking global**;
- **cliente** (o jogo da Fase 4 evoluído): conversa com esse servidor por uma API REST.

Sem login, o jogo continua igual à Fase 4 (**modo convidado**, ranking local). Quem entra na conta passa a usar o ranking global, e as vitórias e derrotas vão para o servidor.

As **regras do jogo não mudaram**: o `dominio` do cliente é idêntico ao da Fase 4 (conferido por hash).

Conceitos, decisões, segurança, passo a passo e evidências: [docs/tutorial.md](docs/tutorial.md).

![Ranking global depois de uma vitória](docs/img/ranking-global.png)

## Estrutura

```text
fase-5-servidor-ranking/
  cliente/     o jogo (Fase 4 evoluída): core, lwjgl3, wrapper Gradle 8.7
  servidor/    API Spring Boot 4.1.2: wrapper Gradle 9.8.2, banco H2 em arquivo
  docs/        tutorial.md e capturas de tela
  README.md
```

São **dois builds Gradle independentes**, cada um com o seu wrapper. O servidor não usa nenhuma classe do cliente.

## Requisitos

- **JDK 17** no `PATH` e em `JAVA_HOME`. Confira com `java -version`: o primeiro `java` do `PATH` precisa ser o 17.
- Acesso ao Maven Central e ao `services.gradle.org` na primeira execução. Cada wrapper baixa a sua versão do Gradle.
- Para o cliente: os mesmos requisitos da Fase 4 (OpenGL 2.0 e dispositivo de som, ou a opção `semaudio`).
- O banco é o **H2 em arquivo**: não precisa instalar nada.

## Comandos

Use **dois terminais**, um para o servidor e outro para o cliente.

Windows (PowerShell):

```powershell
# terminal 1: servidor
cd fases\fase-5-servidor-ranking\servidor
.\gradlew.bat --version                     # Gradle 9.8.2 e JVM 17
.\gradlew.bat test                          # 54 testes da API
$env:MISSAOMARTE_TOKEN_SEGREDO = "troque-por-um-texto-aleatorio-de-32-ou-mais-caracteres"
.\gradlew.bat bootRun --console=plain       # http://localhost:8080

# terminal 2: cliente
cd fases\fase-5-servidor-ranking\cliente
.\gradlew.bat --version                     # Gradle 8.7 e JVM 17
.\gradlew.bat clean build                   # 184 testes (141 da Fase 4 + 43 novos)
.\gradlew.bat :lwjgl3:run --console=plain
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.servidor=http://localhost:8080" --console=plain
```

Linux/macOS: troque `.\gradlew.bat` por `./gradlew`, use `/` nos caminhos e defina a variável com `export MISSAOMARTE_TOKEN_SEGREDO=...`.

O segredo do token é opcional. Sem a variável, o servidor sobe com um segredo aleatório e avisa no log, mas os jogadores precisam entrar de novo sempre que o servidor reinicia. **Nunca** coloque o segredo num arquivo do repositório.

### Configuração do servidor (variáveis de ambiente)

| Variável | Padrão | Para quê |
|---|---|---|
| `MISSAOMARTE_TOKEN_SEGREDO` | (aleatório a cada execução) | Segredo que assina os tokens. Pelo menos 32 bytes |
| `MISSAOMARTE_DADOS` | `./dados` | Pasta do arquivo do banco H2 (fica fora do git) |
| `MISSAOMARTE_ENDERECO` | `127.0.0.1` | Endereço em que o servidor escuta. Só a própria máquina, por padrão |
| `MISSAOMARTE_PORTA` | `8080` | Porta |
| `SPRINGDOC_SWAGGERUI_ENABLED`, `SPRINGDOC_APIDOCS_ENABLED` | `true` | `false` desliga a documentação interativa (`/swagger-ui.html` e `/v3/api-docs`) |

Pare o servidor (`Ctrl+C`) antes de subir outro: duas instâncias no mesmo arquivo de banco travam uma à outra.

### Opções do cliente

| Opção | Efeito |
|---|---|
| `-Dmissaomarte.servidor=URL` | Endereço do servidor. Padrão: `http://localhost:8080` |
| `-Dmissaomarte.semente=N` | Fixa o sorteio do mapa. Só a **primeira** partida depois de abrir o jogo se repete |
| `-Dmissaomarte.semaudio=true` | Não abre o dispositivo de som |

## Controles

| Tela | Teclas |
|---|---|
| Menu (convidado) | `1` jogar · `2` ranking local · `3` limpar ranking local · `4` entrar ou criar conta · `5`/`Esc` sair |
| Menu (logado) | `1` jogar · `2` ranking global · `3` meu histórico · `4` sair da conta · `5`/`Esc` sair |
| Entrar ou criar conta | digitar · `Tab`/`↑`/`↓` troca de campo · `F2` alterna entrar/criar · `Backspace` apaga · `Enter` confirma · `Esc` volta (o `M` é letra aqui) |
| Nova missão | convidado: digita o nome · logado: o nome é o da conta · `←`/`→` dificuldade · `Enter` decola · `Esc` volta |
| Partida | igual à Fase 4: `WASD`/setas · `E` embarcar · `P` pausa · `M` som · `Q`/`Esc` sair |
| Fim de partida (logado) | `Enter` é ignorado enquanto envia · `R` tenta de novo se o envio falhar · `Enter` continua |
| Ranking global / histórico | `R` recarrega depois de um erro · `Enter`/`Esc` volta ao menu |

## API

Tudo exige `Authorization: Bearer <token>`, **menos** o cadastro e o login. Os erros saem no formato `ProblemDetail` (RFC 9457). Os de validação trazem a lista `erros` com o campo e a mensagem de cada problema.

| Método e rota | Token | Corpo | Resposta |
|---|---|---|---|
| `POST /api/usuarios` | não | `{"nome", "senha"}` | 201 `{"id", "nome"}` · 409 nome em uso · 400 inválido |
| `POST /api/auth/login` | não | `{"nome", "senha"}` | 200 `{"token", "tipo": "Bearer", "expiraEm", "nome"}` · 401 |
| `POST /api/partidas` | sim | `{"dificuldade", "resultado", "pontuacao", "duracaoSegundos", "movimentos"}` | 201 com a partida registrada · 400 |
| `GET /api/partidas/minhas?pagina=0&tamanho=10` | sim | | 200, lista da mais recente para a mais antiga (`tamanho` de 1 a 50) |
| `GET /api/ranking` | sim | | 200, Top 10: a melhor vitória de cada jogador |

Valores aceitos: `dificuldade` = `FACIL`, `MEDIO` ou `DIFICIL`; `resultado` = `VITORIA` ou `DERROTA`. Limites:

| Campo | Regra |
|---|---|
| Nome | 3 a 20 caracteres: letras sem acento, números, `_` e `-` |
| Senha | Pelo menos 8 caracteres, no máximo 72 bytes |
| Pontuação | -100000 a 100000 |
| Duração | 0 a 86400 segundos |
| Movimentos | 0 a 100000 |

Exemplos prontos para o IntelliJ ou o VS Code: [servidor/requests.http](servidor/requests.http).

### Documentação interativa (Swagger UI)

Com o servidor no ar, abra **http://localhost:8080/swagger-ui.html** no navegador. A descrição em JSON (OpenAPI 3.1) fica em `http://localhost:8080/v3/api-docs`.

1. Em **Usuários**, `POST /api/usuarios` → **Try it out**: cadastre uma conta.
2. Em **Autenticação**, `POST /api/auth/login`: copie o valor de `"token"` da resposta.
3. Botão **Authorize** (no alto, à direita): cole **só o token**, sem "Bearer", e confirme. Os cadeados das rotas protegidas se fecham.
4. Agora `GET /api/ranking`, `POST /api/partidas` e `GET /api/partidas/minhas` funcionam pelo **Try it out**.

As páginas da documentação são públicas e **só de leitura** (só `GET`); as rotas da API continuam exigindo o token. Para desligá-las (por exemplo, num servidor publicado), defina `SPRINGDOC_SWAGGERUI_ENABLED=false` e `SPRINGDOC_APIDOCS_ENABLED=false`.

Pelo PowerShell:

```powershell
$base = "http://localhost:8080"
$corpo = '{"nome":"Piloto_1","senha":"senha-forte-1"}'
Invoke-RestMethod -Method Post "$base/api/usuarios" -ContentType "application/json" -Body $corpo
$login = Invoke-RestMethod -Method Post "$base/api/auth/login" -ContentType "application/json" -Body $corpo
$auth = @{ Authorization = "Bearer $($login.token)" }
$partida = '{"dificuldade":"MEDIO","resultado":"VITORIA","pontuacao":58,"duracaoSegundos":40,"movimentos":37}'
Invoke-RestMethod -Method Post "$base/api/partidas" -ContentType "application/json" -Headers $auth -Body $partida
Invoke-RestMethod "$base/api/ranking" -Headers $auth
Invoke-RestMethod "$base/api/partidas/minhas" -Headers $auth
```

Pelo curl (Linux/macOS):

```bash
curl -s -H 'Content-Type: application/json' -d '{"nome":"Piloto_1","senha":"senha-forte-1"}' localhost:8080/api/usuarios
TOKEN=$(curl -s -H 'Content-Type: application/json' -d '{"nome":"Piloto_1","senha":"senha-forte-1"}' \
  localhost:8080/api/auth/login | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -s -H "Authorization: Bearer $TOKEN" localhost:8080/api/ranking
```

## Limitações principais

- **O servidor não executa o jogo.** Ele confia na pontuação que o cliente envia e só barra valores absurdos. Quem chamar a API direto consegue gravar uma pontuação inventada.
- HTTP sem criptografia (sem HTTPS), sem limite de tentativas de login e sem renovação ou revogação de token.
- Se o envio falhar e o jogador desistir (`Enter`), o resultado se perde: não há fila de reenvio.

A lista completa, com o que cada ponto exigiria e a relação com as Fases 6 e 7, está na seção 7 do [tutorial](docs/tutorial.md).
