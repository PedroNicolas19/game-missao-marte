# Fase 5 — Tutorial do servidor de ranking

Esta fase cria um **servidor independente** (Spring Boot) com cadastro, login, histórico de partidas e ranking global. O **cliente libGDX** passa a usá-lo por uma API REST. O jogo continua jogável sem login (modo convidado), e as regras do jogo não mudaram.

Como rodar, controles e a descrição da API: [README da fase](../README.md).

Sumário:

1. [Estado de origem e destino](#1-estado-de-origem-e-destino)
2. [Conceitos aplicados](#2-conceitos-aplicados)
3. [Segurança: decisões e limitações](#3-segurança-decisões-e-limitações)
4. [Decisões de projeto](#4-decisões-de-projeto)
5. [Passo a passo](#5-passo-a-passo)
6. [Testes e evidências](#6-testes-e-evidências)
7. [Limitações e próximos passos](#7-limitações-e-próximos-passos)

---

## 1. Estado de origem e destino

### 1.1 Como era (Fase 4)

- O ranking era o arquivo `ranking.json`, na pasta em que o jogo rodava. Cada computador tinha o seu, e qualquer um podia abrir e editar o arquivo.
- Não havia usuário: o nome do piloto era digitado a cada partida, e dois jogadores podiam usar o mesmo nome.
- Só as vitórias eram guardadas, e só as 5 melhores. Derrotas não ficavam em lugar nenhum.
- A consulta era síncrona: `ServicoRanking.consultar()` lia o arquivo na hora, sem espera.

### 1.2 Como ficou (Fase 5)

- **Servidor** (`servidor/`):
  - Aplicativo Spring Boot com API REST e banco H2 em arquivo.
  - Cada jogador tem uma conta, com nome único e senha guardada como hash BCrypt.
  - O login devolve um token JWT, válido por 2 horas.
  - O servidor guarda todas as partidas (vitórias e derrotas) e monta o **Top 10 global**: a melhor vitória de cada jogador.
- **Cliente** (`cliente/`): o jogo tem **dois modos**.
  - **Convidado**: exatamente como na Fase 4.
  - **Logado**: o nome vem da conta, vitórias e derrotas vão para o servidor, e o menu oferece o ranking global e "Meu histórico".
  - Toda chamada à rede é assíncrona, e as telas mostram os estados de carregando, pronto e erro.

### 1.3 Equivalências

| Fase 4 | Fase 5 |
|---|---|
| `ranking.json` em cada computador | Banco H2 do servidor (`servidor/dados/`); o `ranking.json` continua no modo convidado |
| Nome digitado a cada partida | Nome da conta (cadastro com senha); no modo convidado, ainda digitado |
| Nenhuma identidade | Token JWT no cabeçalho `Authorization: Bearer ...` |
| Só vitórias, Top 5 local | Vitórias e derrotas no histórico; Top 10 global com uma linha por jogador |
| `ServicoRanking.consultar()` síncrono | `ServidorDoJogo.carregarRanking(sessao, retorno)` assíncrono, com callback |
| Erro de gravação mostrado como texto | Respostas `ProblemDetail` convertidas numa mensagem segura para o jogador |
| Menu: Jogar, Ranking, Limpar, Sair | Menu muda conforme o modo (ver o README) |
| Um build Gradle | Dois builds independentes: cliente (Gradle 8.7) e servidor (Gradle 9.8.2) |

### 1.4 Arquitetura antes e depois

**Antes (Fase 4):** um único aplicativo; o ranking é um arquivo local.

```mermaid
flowchart LR
    L[lwjgl3<br/>Lwjgl3Launcher] --> G
    subgraph core
      G[gdx<br/>Telas, Recursos, Hud...]
      A[aplicacao<br/>Partida, ServicoRanking<br/>RepositorioRanking porta]
      D[dominio]
      I[infraestrutura<br/>RepositorioRankingJson]
      G --> A --> D
      I --> A
    end
    I --> F[(ranking.json)]
    G -. libGDX .-> X[(com.badlogic)]
```

**Depois (Fase 5):** dois aplicativos que só se falam por HTTP + JSON.

```mermaid
flowchart LR
    subgraph cliente [cliente: libGDX]
      L[lwjgl3<br/>Lwjgl3Launcher<br/>monta ServidorHttp] --> G
      subgraph G [gdx]
        T[Telas<br/>Menu, Conta, Partida,<br/>RankingGlobal, Historico...]
        FC[sem libGDX:<br/>FormularioDeConta,<br/>FormatoDoServidor]
        R[rede<br/>ServidorHttp adaptador<br/>JsonDoServidor]
        T --> FC
      end
      subgraph A [aplicacao]
        AP[Partida, ServicoRanking]
        P[servidor<br/>ServidorDoJogo porta<br/>Resposta, Sessao, Carregamento...]
      end
      D[dominio<br/>idêntico à Fase 4]
      I[infraestrutura<br/>idêntica à Fase 4]
      T --> AP
      T --> P
      R -- implementa --> P
      AP --> D
      P --> D
      I --> AP
      I --> J[(ranking.json<br/>modo convidado)]
    end
    subgraph servidor [servidor: Spring Boot]
      C[Controllers<br/>DTOs record] --> S[Serviços]
      S --> RP[Repositórios<br/>Spring Data JPA]
      RP --> E[Entidades<br/>Usuario, Partida]
      SG[Segurança<br/>JWT, BCrypt] -. protege .-> C
      ER[TratadorDeErros<br/>ProblemDetail] -. responde .-> C
    end
    RP --> H[(H2 em arquivo)]
    R == HTTP + JSON ==> C
```

A **regra de dependência** continua a mesma no cliente: as setas apontam para dentro (`gdx` → `aplicacao` → `dominio`), e só `gdx` e `lwjgl3` importam `com.badlogic`. A porta `ServidorDoJogo` fica na aplicação e o adaptador `ServidorHttp` fica no `gdx`, que é quem conhece o libGDX: a aplicação não sabe que existe HTTP.

O servidor **não depende do cliente**: nenhum `import` do jogo e nenhuma dependência Gradle para ele. O que os dois compartilham é só o formato do JSON.

---

## 2. Conceitos aplicados

### 2.1 API REST e os códigos de status

Uma API REST expõe **recursos** (usuários, partidas, ranking) em URLs, e o **método HTTP** diz o que fazer com eles:

- `POST /api/partidas` cria uma partida;
- `GET /api/partidas/minhas` consulta as partidas do jogador.

Cada requisição é independente: tudo o que o servidor precisa saber vem nela (o corpo e o token). O resultado é dito pelo **código de status**:

| Código | Significado | Onde aparece |
|---|---|---|
| **200** OK | Deu certo e há uma resposta | Login, histórico, ranking |
| **201** Created | Deu certo e algo novo foi criado | Cadastro, registro de partida |
| **400** Bad Request | A requisição está errada: campo faltando, valor fora da faixa, JSON quebrado | Validação de todas as rotas |
| **401** Unauthorized | Não sei quem você é: sem token, token inválido ou vencido, ou login errado | Rotas protegidas e login |
| **409** Conflict | O pedido conflita com o estado atual | Cadastro com nome já usado |

No nosso código, o 201 vem de `@ResponseStatus(HttpStatus.CREATED)` em `UsuarioController.cadastrar`. O 409 vem da `NomeEmUsoException`, convertida pelo `TratadorDeErros`.

### 2.2 As camadas do servidor e o que é um DTO

| Camada | Classes (exemplos) | Responsabilidade |
|---|---|---|
| Controller | `UsuarioController`, `PartidaController` | Recebe HTTP: lê o corpo, valida (`@Valid`), pega o usuário do token e devolve o status certo. Nenhuma regra |
| Serviço | `ServicoUsuarios`, `ServicoAutenticacao`, `ServicoPartidas`, `ServicoRankingGlobal` | Casos de uso: cadastrar com hash, conferir a senha, registrar a partida, montar o ranking |
| Repositório | `RepositorioUsuarios`, `RepositorioPartidas` | Persistência por interface (Spring Data JPA) |
| Entidade | `Usuario`, `Partida` | Tabelas do banco |

Um **DTO** (Data Transfer Object) é o formato que **atravessa a fronteira** da API, separado da entidade. Aqui todos são `record`:

- Entrada: `CadastroRequisicao`, `LoginRequisicao`, `PartidaRequisicao`.
- Saída: `UsuarioResposta`, `TokenResposta`, `PartidaResposta`, `LinhaRankingGlobal`.

Motivos:

- A entidade `Usuario` tem o hash da senha, e devolver a entidade seria vazá-lo. O `UsuarioResposta(id, nome)` simplesmente não tem esse campo.
- A API fica estável mesmo se a tabela mudar.
- A validação (`@NotNull`, `@Pattern`, `@Min`...) fica no DTO de entrada.

### 2.3 JPA e a consulta do ranking

O **JPA** (implementado pelo Hibernate) faz o mapeamento entre classes e tabelas:

- `@Entity` e `@Column` dizem como cada campo vira coluna;
- com `ddl-auto=update`, o Hibernate cria as tabelas;
- o **Spring Data** gera a implementação dos repositórios a partir do nome do método. Por exemplo, `findByUsuarioIdOrderByDataHoraDescIdDesc` gera a consulta do histórico já ordenada.

O ranking precisa de **uma linha por jogador, com a melhor vitória dele**. A consulta (`RepositorioPartidas.melhoresVitoriasPorJogador`) usa uma subconsulta `not exists`:

```sql
select p from Partida p join fetch p.usuario
where p.resultado = VITORIA and p.pontuacao > 0
  and not exists (
      select q from Partida q
      where q.usuario = p.usuario and q.resultado = VITORIA and q.pontuacao > 0
        and (q é melhor que p))   -- mais pontos; ou mesmos pontos e menos tempo; ou ... mais antiga; ou menor id
order by p.pontuacao desc, p.duracaoSegundos asc, p.dataHora asc, p.id asc
```

Uma vitória entra **se nenhuma outra vitória do mesmo jogador for melhor que ela**. O "melhor" segue a mesma ordem do ranking:

1. mais pontos;
2. no empate, menos tempo;
3. depois, a partida mais antiga;
4. por fim, o menor id.

Essa ordem nunca empata, então sobra exatamente uma partida por jogador. O `Pageable` limita o resultado a 10 linhas. Por que não `group by usuario` com `max(pontuacao)`? Porque o `max` devolve só o número, e não a partida inteira (duração, data, dificuldade). Além disso, dois empates no máximo dariam duas linhas para o mesmo jogador.

### 2.4 Hash, sal e custo (e por que não criptografar)

- **Criptografar** é reversível: com a chave, a senha volta. Quem roubasse o banco e a chave teria todas as senhas.
- **Hash** é de mão única: o servidor guarda `BCrypt(senha)` e, no login, calcula de novo e compara (`PasswordEncoder.matches`). A senha nunca é guardada.
- **Sal**: o BCrypt sorteia um valor aleatório por senha e o guarda dentro do próprio hash (`$2a$12$<sal><hash>`). Duas contas com a mesma senha ficam com hashes diferentes (teste `mesmaSenhaGeraHashesDiferentesPorCausaDoSal`), e tabelas pré-calculadas (rainbow tables) não servem.
- **Custo**: o BCrypt é lento de propósito. Cada +1 no custo dobra o tempo. Usamos **12** no servidor e 10 nos testes, o mínimo que o enunciado aceita, para os testes rodarem rápido. O valor vem de `missaomarte.bcrypt-custo`, e `PropriedadesDeSeguranca` recusa menos de 10.
- **Limite de 72 bytes**: o BCrypt só lê os 72 primeiros bytes e ignora o resto **sem avisar**. Sem validação, as senhas "A...A1" e "A...A2" com 80 caracteres seriam a mesma. Criamos a anotação `@MaximoDeBytes(72)`, que conta **bytes UTF-8** e não caracteres: "é" ocupa 2 bytes (teste `limiteDaSenhaEContadoEmBytesENaoEmCaracteres`).
- **Argon2id**: para sistemas novos, a OWASP recomenda o Argon2id. Além de lento, ele usa bastante **memória**, o que encarece ataques com placas de vídeo e hardware dedicado, e não tem o limite de 72 bytes. Ficamos com o BCrypt porque ele já vem no Spring Security sem dependência extra (o Argon2 exige a biblioteca Bouncy Castle), é o que o enunciado pede e continua aceito pela OWASP com custo 10 ou mais.

### 2.5 JWT, "sem estado" e o que acontece se o token vazar

Um **JWT** é um texto em três partes separadas por ponto, `cabeçalho.dados.assinatura`, cada parte em Base64. No nosso:

- cabeçalho: `{"alg":"HS256"}`;
- dados: `iss` (emissor), `sub` (o **id do usuário**), `nome`, `iat` (emitido em) e `exp` (expira em, 2 horas depois);
- assinatura: um HMAC-SHA256 dos dados com o segredo do servidor.

Os dados **não são criptografados**, só codificados: qualquer um que tenha o token lê o conteúdo. Por isso a senha nunca entra nele (teste `tokenTemOIdDoUsuarioNoSubENaoTemASenha`). O que impede a falsificação é a **assinatura**: sem o segredo, não dá para mudar o `sub` e assinar de novo. O teste `tokenAssinadoComOutraChaveDevolve401` mostra isso.

**Sem estado** (stateless) quer dizer que o servidor não guarda sessões. A cada requisição, o filtro do Spring Security confere a assinatura, o emissor e o `exp` do token, e lê o `sub`. Não há tabela de sessões nem cookie. Por isso:

- o servidor pode reiniciar sem desconectar ninguém (se o segredo for o mesmo);
- o mesmo esquema funciona igual no desktop e no Android.

**Se o token vazar**, quem o tiver age como o jogador (registra partidas, lê o histórico) até ele expirar, em no máximo 2 horas. Como o servidor não guarda sessões, ele **não consegue cancelar** um token antes disso (ver a seção 7). Por isso:

- a validade é curta;
- o cliente guarda o token só na memória, e o `toString` da `Sessao` não o mostra;
- nada registra o token em log.

### 2.6 Por que o servidor valida de novo

O cliente valida o formulário (`FormularioDeConta`) para dar uma resposta imediata ao jogador. Mas **o cliente não é confiável**: qualquer um pode chamar a API com o curl, o PowerShell ou um cliente modificado, sem passar por essa validação. Os exemplos da seção 6.3 fazem exatamente isso. Por isso, toda regra existe no servidor, e a do cliente é só conforto.

### 2.7 Rede assíncrona no libGDX e o papel do `postRunnable`

O `Gdx.net.sendHttpRequest` **não bloqueia**: ele volta na hora, e a resposta chega depois, num `HttpResponseListener` chamado **em outra thread**.

- Se fosse bloqueante, o jogo congelaria enquanto espera o servidor, até 5 segundos com o servidor fora do ar, e nem o "Carregando..." seria desenhado.
- A consequência é que o código depois do `sendHttpRequest` roda **antes** da resposta. As telas não leem o resultado logo em seguida: elas mudam de estado quando o callback chega (`Carregamento`: CARREGANDO → PRONTO ou ERRO).

As telas, o `SpriteBatch` e o estado do jogo **só podem ser tocados na thread de desenho**. Por isso o `ServidorHttp` repassa **todo** resultado (sucesso, erro, falha de conexão, cancelamento) com:

```java
Gdx.app.postRunnable(() -> retorno.receber(resposta));
```

O `postRunnable` põe o código numa fila que o libGDX executa no começo do próximo quadro, na thread certa. Sem ele, a tela seria alterada no meio de um desenho, com erros intermitentes e difíceis de reproduzir.

### 2.8 Port and Adapter: a porta e o adaptador

- A **porta** é a interface `aplicacao.servidor.ServidorDoJogo`, com o que o jogo precisa do servidor: cadastrar, entrar, enviar partida, carregar ranking e carregar histórico. Ela fala a língua do jogo (`Sessao`, `PartidaConcluida`, `LinhaRankingGlobal`, `Resposta`), e não a do HTTP.
- O **adaptador** é `gdx.rede.ServidorHttp`. Ele implementa a porta com o `Gdx.net`: monta a URL, os cabeçalhos (`Content-Type`, `Authorization`), o JSON (pelo `JsonDoServidor`) e traduz o status HTTP em `Resposta`.
- Quem liga um ao outro é o `Lwjgl3Launcher` (injeção de dependência manual).

Na prática:

- A aplicação e as telas não importam nada de rede. Trocar HTTP por outra coisa, ou criar uma versão falsa para testes, não mexe nelas.
- A parte testável do adaptador foi separada: `JsonDoServidor` (conversão) e `ServidorHttp.converter` (status + corpo → `Resposta`) são testados sem rede. Só o envio pelo `Gdx.net` fica fora dos testes automatizados, e foi validado com o servidor real (seção 6.4).

### 2.9 OpenAPI e Swagger UI

- **OpenAPI** é um formato padrão (JSON ou YAML) que descreve uma API: rotas, parâmetros, corpos, respostas e como se autenticar. O nosso fica em `/v3/api-docs` e é **gerado a partir do código** pelo springdoc-openapi, que lê os controllers, os DTOs (`record`) e as anotações de validação (`@Size`, `@Min`...). Assim, a documentação não fica desatualizada quando o código muda.
- **Swagger UI** é a página que lê essa descrição e monta um formulário para cada rota, com o botão **Try it out**, que faz a chamada de verdade.
- O que nós escrevemos: `ConfiguracaoOpenApi` (título, descrição e o **esquema de segurança `bearer`**, que cria o botão **Authorize**), `@Tag` e `@Operation` nos controllers (nomes das seções e resumos em português) e `@SecurityRequirement(name = "bearer")` nos controllers protegidos (partidas e ranking). Por isso só essas rotas mostram o cadeado e enviam o cabeçalho `Authorization`.
- O parâmetro `@AuthenticationPrincipal Jwt token` **não** aparece como campo: o springdoc sabe que ele vem do token, e não do cliente (teste `oTokenDoLoginNaoApareceComoParametro`).

| Página inicial | Ranking pelo "Try it out", depois do Authorize |
|---|---|
| ![Swagger UI](img/swagger-ui.png) | ![Ranking autorizado](img/swagger-ranking-autorizado.png) |

O token da segunda captura foi coberto na imagem.

---

## 3. Segurança: decisões e limitações

### 3.1 Ameaças tratadas

| Ameaça | Como foi tratada | Onde |
|---|---|---|
| Banco vazado expõe senhas | Só o hash BCrypt (custo 12, com sal) é guardado. Nenhuma resposta, log ou `toString` mostra senha ou hash | `ServicoUsuarios`, `Usuario.toString`, DTOs sem o campo |
| Senha longa cortada em silêncio pelo BCrypt | Limite de 72 bytes validado no servidor (`@MaximoDeBytes`) e no formulário do cliente | `CadastroRequisicao`, `FormularioDeConta` |
| Descobrir quais nomes existem (enumeração) | O login responde igual (401, mesma mensagem) para usuário inexistente e senha errada. Para o tempo também não revelar, a senha é conferida contra um **hash falso** quando o nome não existe | `ServicoAutenticacao` |
| Token falsificado | Assinatura HMAC-SHA256 conferida em toda requisição, com o emissor também conferido | `ConfiguracaoSeguranca.decodificadorDeToken` |
| Token vencido | `exp` de 2 horas, conferido pelo `JwtDecoder`, que dá 401 | Teste `tokenExpiradoDevolve401` |
| Rota nova esquecida aberta | "Tudo protegido por padrão": `anyRequest().authenticated()`, liberando só cadastro, login, `/error` e a leitura da documentação | `ConfiguracaoSeguranca.regrasDeAcesso` |
| Gravar partida em nome de outro | O usuário vem do `sub` do token. Um campo `usuario` no corpo é ignorado | `PartidaController`, teste `usuarioDoCorpoEIgnorado` |
| JSON malicioso ou malformado | Corpo inválido dá 400 genérico, sem a mensagem do Jackson. Campos desconhecidos são ignorados. Valores com limites. No cliente, o JSON é montado pelo `JsonWriter` (uma senha `a"b\c","admin":true` não injeta campos) | `TratadorDeErros`, `JsonDoServidor` |
| Detalhes internos vazando em erro | Toda exceção vira `ProblemDetail` com texto fixo. Erro inesperado é registrado no log do servidor e responde "Ocorreu um erro no servidor". O cliente nunca mostra o corpo bruto | `TratadorDeErros.inesperado`, `JsonDoServidor.mensagemDeErro` |
| Acesso de outras máquinas da rede | O servidor escuta só em `127.0.0.1` por padrão | `server.address` |
| Senha ou token em log | `toString` dos DTOs e da `Sessao` sem eles. Os logs do cliente só mostram método, rota e status. Conferido por busca nos logs (seção 6.4) | |
| Documentação da API usada para mexer nos dados | O Swagger UI e a descrição OpenAPI são públicos **só para leitura** (`GET`); `POST`, `PUT` e `DELETE` nesses caminhos dão 401. O "Try it out" chama as rotas de verdade, que continuam exigindo token. Num servidor publicado, as páginas podem ser desligadas por variável de ambiente | `ConfiguracaoSeguranca`, `SwaggerApiTest`, `SwaggerDesligadoApiTest` |
| CSRF | Desligado, de propósito: o ataque depende de o navegador mandar sozinho uma credencial (cookie). Aqui não há cookie nem sessão, e o token vai num cabeçalho que nenhum site consegue fazer o navegador enviar sozinho | `ConfiguracaoSeguranca` |

### 3.2 O que não foi tratado

| Ponto | Por quê, e o que exigiria |
|---|---|
| **Pontuação falsificada** | O servidor **não executa o jogo**, só recebe o resultado. Qualquer um com uma conta pode chamar `POST /api/partidas` com `"pontuacao": 100000`, e os limites só barram valores absurdos. Uma defesa de verdade exigiria o servidor conferir a partida: receber a semente e a lista de ações e **rejogar a partida** com o mesmo `dominio` (que já é determinístico com semente fixa), ou rodar a partida inteira no servidor. Nos dois casos, o domínio seria compartilhado entre cliente e servidor |
| **HTTPS** | Tudo trafega em texto claro, inclusive a senha no login e o token. Aceitável só porque o servidor escuta em `127.0.0.1`. Fora da máquina local, seria preciso TLS (certificado no Spring Boot ou um proxy reverso) |
| **Força bruta no login** | Não há limite de tentativas. O custo do BCrypt atrasa, mas não impede. Exigiria um limite por IP e por conta (por exemplo, Bucket4j), com bloqueio temporário |
| **Renovação e revogação de token** | Depois de 2 horas o jogador entra de novo, e um token vazado não pode ser cancelado antes de expirar. Exigiria um token de renovação (refresh token) guardado no servidor e uma lista de tokens revogados |
| **Fila de reenvio** | Se o envio falhar e o jogador desistir, o resultado se perde. Exigiria guardar os envios pendentes num arquivo e reenviar quando o servidor voltar |

### 3.3 Por que o segredo do token vem de variável de ambiente

Quem tem o segredo **fabrica tokens válidos de qualquer usuário**. No código ou no `application.properties`, ele iria para o repositório público, e o histórico do git o guardaria para sempre, mesmo que fosse apagado depois. Por isso:

- O `application.properties` só tem `missaomarte.token-segredo=${MISSAOMARTE_TOKEN_SEGREDO:}`, que lê a variável de ambiente.
- Com menos de 32 bytes, o servidor **não sobe**. A mensagem diz o tamanho, nunca o valor (`ChaveDoToken`).
- Sem a variável, o servidor gera um segredo aleatório e avisa no log. Funciona, mas os tokens deixam de valer a cada reinício.
- O segredo dos testes (`src/test/resources/application.properties`) é um valor fixo, sem uso fora dos testes. Assim os testes não dependem da máquina nem de sorteio.

---

## 4. Decisões de projeto

### 4.1 Por que dois builds independentes, com wrappers diferentes

- O **Spring Boot 4.1 exige Gradle 8.14 ou 9.x**, e o cliente usa o 8.7 desde a Fase 2. Pôr os dois num build só obrigaria a migrar o cliente para o Gradle 9 (e conferir o libGDX nele) só por causa do servidor.
- São **aplicativos independentes**: são construídos, testados, executados e implantados separadamente. Em produção, o servidor rodaria numa máquina e o jogo em milhares de outras.
- Um build único facilitaria o servidor importar classes do cliente "só desta vez", e a independência deixaria de ser garantida pelo próprio build.

O custo: dois `gradlew`, dois downloads de Gradle e dois terminais para rodar tudo.

### 4.2 Por que o servidor tem a sua própria cópia da dificuldade

O `Dificuldade` do cliente tem regras do jogo (pontos iniciais, quantidade de passageiros, asteroides e inimigos). O servidor só precisa **guardar e devolver o nome**. Usar o enum do cliente criaria uma dependência do servidor para o código do jogo. Então o servidor tem um `enum Dificuldade { FACIL, MEDIO, DIFICIL }` só com os nomes. O que liga os dois é o texto no JSON, e o teste `enumInvalidoDevolve400ComOCampo` garante que um nome diferente é recusado.

### 4.3 O modo convidado, e o que ele custou

O modo convidado foi mantido para o jogo continuar jogável sem servidor e sem conta (numa aula sem rede, por exemplo). O custo na complexidade do cliente:

- O `MissaoMarteJogo` ganhou o estado do modo (a `Sessao`, ou `null`) e o aviso de sessão expirada.
- O menu tem dois conjuntos de opções. A `TelaNovaPartida` e a `TelaPartida` têm dois caminhos no fim da partida: grava no ranking local (convidado) ou envia ao servidor (logado).
- Existem **dois rankings** com regras diferentes: Top 5 local e Top 10 global. As telas também são duas (`TelaRanking` e `TelaRankingGlobal`).
- Toda tela logada precisa tratar o 401 (sessão expirada), que derruba o jogador de volta para o modo convidado no meio do uso.

### 4.4 Padrões usados, e onde

| Padrão | Onde | Segue de fato? |
|---|---|---|
| **Camadas** (controller, serviço, repositório) | Servidor | Sim: os controllers não têm regra, e os serviços não conhecem HTTP |
| **Repository** | `RepositorioUsuarios`, `RepositorioPartidas` (Spring Data) e `RepositorioRanking` (cliente) | Sim |
| **DTO** | `record`s de requisição e resposta no servidor | Sim. No cliente, `PartidaConcluida` e `LinhaRankingGlobal` têm o mesmo papel |
| **Port and Adapter** | `ServidorDoJogo` (porta) e `ServidorHttp` (adaptador) | Sim |
| **Callback** | `Retorno<T>`, chamado quando a resposta chega | Sim |
| **State** | Telas trocadas pelo `MissaoMarteJogo`; `Carregamento` (CARREGANDO, PRONTO, ERRO) | Parcial: o `Carregamento` é um enum de estados com `switch` nas telas, não uma classe por estado. Parece State, mas é mais simples |
| **Injeção de dependência** | Servidor: o Spring injeta pelo construtor. Cliente: o `Lwjgl3Launcher` monta e entrega (manual) | Sim |
| **Template Method** | `TelaBase` (da Fase 4), agora também com `isVisivel()` para respostas que chegam depois de a tela sair | Sim |
| **Chain of Responsibility** | A cadeia de filtros do Spring Security | É do framework. Nós só configuramos |

### 4.5 Adaptações ao enunciado (e por quê)

| Enunciado | Nosso projeto | Motivo |
|---|---|---|
| Camadas `domain`, `application`, `infrastructure` | `dominio`, `aplicacao`, `infraestrutura` | Nomes em português desde a Fase 1 |
| Ranking local (Fase 4 de referência: Top 10) | Ranking local continua **Top 5**; o global é Top 10 | O Top 5 é a nossa regra desde a Fase 3. O global segue o enunciado |
| Resposta do login: token, tipo e expiração | Também devolve o `nome` como foi cadastrado | O login aceita outra caixa ("levi"); o jogo mostra o nome certo ("Levi") e o compara com o ranking |
| Swagger UI (opcional) | Feito no fim da fase, com o springdoc-openapi 3.2.0 (seção 2.9) | Ficou para depois do obrigatório. Ajuda na apresentação e em quem for usar a API sem o jogo |
| Nome: letras, números, `_` e `-` | Letras **sem acento** | Evita "José" e "Jose" como nomes diferentes que parecem iguais no ranking, e o problema de normalizar acentos |

---

## 5. Passo a passo

Na ordem em que foi feito (01/12/2026):

1. **Leitura do enunciado** e decisão (com o grupo): ranking local Top 5 e global Top 10; o Swagger (opcional) só depois do obrigatório (passo 14).
2. **Estrutura**: `fases/fase-5-servidor-ranking/cliente` copiada da Fase 4 (só os arquivos versionados, sem `build`, `.gradle`, `ranking.json` e `docs`).
3. **Gradle 9.8.2**: o wrapper do servidor foi gerado com `gradle wrapper --gradle-version 9.8.2`, rodando um Gradle 9.8.2 baixado à parte.
4. **Servidor**: `build.gradle` com os starters do Boot 4 (`webmvc`, `validation`, `data-jpa`, `security`, `security-oauth2-resource-server`), `application.properties` com H2 em arquivo, entidades, repositórios, serviços, controllers, DTOs, segurança e o tratador de erros.
5. **Teste manual da API com curl**: cadastro, 409, 400, login, 401, partida, histórico e ranking.
6. **Testes do servidor** (MockMvc + H2 em memória + segredo fixo): 46 testes.
7. **Cliente, camada de aplicação**: a porta `ServidorDoJogo` e os tipos `Resposta`, `Retorno`, `Sessao`, `PartidaConcluida`, `PartidaRegistrada`, `LinhaRankingGlobal` e `Carregamento`, sem libGDX.
8. **Cliente, rede**: `JsonDoServidor` e `ServidorHttp`.
9. **Cliente, telas**: os modos no `MissaoMarteJogo`, o menu com dois conjuntos de opções, `TelaConta` com `FormularioDeConta`, `TelaRankingGlobal`, `TelaHistorico`, e o envio no fim da `TelaPartida`.
10. **Launcher**: lê `-Dmissaomarte.servidor` e monta o `ServidorHttp`.
11. **Validação com o servidor real** (seção 6.4), corrigindo o que apareceu.
12. **Testes do cliente**: 43 novos, 184 no total.
13. **Documentação e capturas.**
14. **Swagger UI** (05/12/2026): springdoc-openapi 3.2.0, esquema `bearer`, leitura liberada na segurança, anotações nos controllers e 8 testes (54 no servidor).

### Problemas reais encontrados

Dois pontos de atenção do enunciado foram evitados desde o início, e por isso não aparecem como problema: o Gradle 8.7 não roda o Spring Boot 4.1 (daí o build separado, seção 4.1), e o `@SpringBootTest` do Boot 4 não configura o `MockMvc` sozinho (daí o `@AutoConfigureMockMvc` na `ApiTestBase`). Os problemas abaixo apareceram de fato:

| Problema | Causa | Solução |
|---|---|---|
| Dificuldade inválida respondia no formato antigo do Spring (`timestamp`, `error`, `path`) em vez de `ProblemDetail` | No `TratadorDeErros`, a lista de erros recebida era `List.of(...)` (imutável), e o `sort` lançava `UnsupportedOperationException` dentro do próprio tratador | Copiar para uma `ArrayList` antes de ordenar. Achado no teste manual com curl, antes dos testes automatizados |
| A data da partida aparecia com 9 casas na resposta do POST e com 6 no histórico | O `Instant` do Java tem nanossegundos; o H2 guarda microssegundos | `truncatedTo(ChronoUnit.MILLIS)` ao registrar |
| Com o servidor desligado, o jogo mostrava "Resposta inesperada do servidor (código -1)" | O `Gdx.net` do desktop (libGDX 1.12.1) nem sempre chama `failed()`: às vezes entrega uma "resposta" com status **-1** | `ServidorHttp.converter` trata status abaixo de 100 como "Não foi possível conectar ao servidor." (teste `statusSemRespostaESemConexao`) |
| Ranking global mostrava "1□ lugar" | A fonte padrão do libGDX não tem o caractere "º" | Texto trocado para "na posição 1" |
| A dica da tela de nova partida (modo logado) passava da borda do painel | Texto longo demais para a fonte de 15 px | Texto mais curto |
| Qual versão do springdoc? A série 2.x não funciona no Boot 4 | A 2.x é para o Spring Boot 3. Na série 3.x, cada versão é compilada contra um Boot 4 diferente | O POM do springdoc 3.2.0 no Maven Central usa o Spring Boot **4.1.2**, o mesmo do projeto (o 3.2.1 já usa o 4.2.0) |
| Seções do Swagger UI duplicadas, sem descrição | Declarar a ordem das seções em `@OpenAPIDefinition(tags = ...)` criou tags iguais no nome, mas sem a descrição das do controller | Removido; as seções ficam em ordem alfabética (`springdoc.swagger-ui.tags-sorter=alpha`) |
| Teste do cliente não compilava ao reusar o `RepositorioRankingEmMemoria` | A classe de teste é de pacote (`aplicacao`), e o teste novo está em `aplicacao.servidor` | Um repositório em memória próprio dentro do teste, sem mexer no teste da Fase 4 |

---

## 6. Testes e evidências

### 6.1 O que cada teste cobre

**Servidor: 54 testes** (MockMvc, H2 em memória, cada teste desfeito ao final com `@Transactional`):

| Classe | Testes | O que verifica |
|---|---|---|
| `UsuarioApiTest` | 12 | 201 sem senha na resposta; hash BCrypt no banco, diferente da senha; sal (mesma senha, hashes diferentes); 409 com outra caixa; **índice único do banco** barrando o nome normalizado repetido; nomes inválidos (curto, espaço, longo, símbolo, acento) e válidos; senha curta; 72 bytes aceitos e 73 não; limite em bytes ("é" conta 2); campos ausentes; `toString` sem senha |
| `AutenticacaoApiTest` | 6 | Login com token, tipo `Bearer`, expiração e nome; **mesma resposta** para senha errada e usuário inexistente; 400 sem senha; `sub` = id e senha fora do token; validade de 2 h; `toString` sem segredos |
| `ProtecaoApiTest` | 6 | Sem token (401 em `ProblemDetail` com `WWW-Authenticate`); token malformado; **token expirado**; token assinado com outra chave; token válido (200); rota não listada também protegida |
| `PartidaApiTest` | 10 | Registro (201); derrota com pontos negativos; **usuário do corpo ignorado**; enum inválido (400 com o campo); valores fora da faixa; campo ausente não vira zero; JSON malformado sem detalhes internos; histórico **só do dono**, na ordem certa e **paginado**; tamanho acima de 50 |
| `RankingApiTest` | 9 | Vazio; uma linha por jogador com a melhor pontuação; derrotas e pontuação ≤ 0 fora; desempate por duração; depois por antiguidade; o mesmo desempate dentro do jogador; limite de 10; sem dados sensíveis; vitória enviada pela API aparece |
| `ChaveDoTokenTest` | 3 | Segredo curto impede a subida, sem mostrar o valor; sem segredo gera chaves aleatórias de 32 bytes; segredo vira chave HMAC |
| `SwaggerApiTest` | 6 | A descrição OpenAPI responde sem token e lista as 5 rotas; esquema `bearer` (JWT) declarado **só** nas rotas protegidas; o token não aparece como parâmetro; a página abre (`/swagger-ui.html` redireciona para `/swagger-ui/index.html`); `POST`, `PUT` e `DELETE` nesses caminhos dão 401; a API continua dando 401 sem token |
| `SwaggerDesligadoApiTest` | 2 | Com `springdoc.*.enabled=false` (como num servidor publicado), as páginas dão 404 e a API funciona igual |

**Cliente: 184 testes** (os 141 da Fase 4, sem alteração, e mais 43). Nenhum abre janela, usa OpenGL ou acessa a rede:

| Classe | Testes | O que verifica |
|---|---|---|
| `JsonDoServidorTest` | 14 | Credenciais e partida viram JSON válido; **aspas e barras na senha** não quebram a estrutura nem injetam campos; números sem aspas, inclusive negativos; leitura do token (e erro se faltar, se vier HTML ou vazio); ranking e histórico, inclusive listas vazias; mensagens de erro: erro de campo, `detail`, texto por código (401, 5xx, outros) e corpo HTML que **não vaza** |
| `ServidorHttpConversaoTest` | 6 | 2xx convertido; corpo inesperado vira erro; 401 em rota protegida = sessão expirada; 401 no login = credenciais; status -1 = sem conexão; endereço sem barra final |
| `FormularioDeContaTest` | 10 | Caracteres aceitos e rejeitados no nome; limite de 20; senha aceita símbolos e é **mascarada**; caracteres de controle; limite de 72 bytes; apagar no campo ativo; troca de campo e de modo; validação de entrar e de criar conta |
| `DadosDoServidorTest` | 10 | Partida concluída a partir da partida jogada (vitória e derrota) e erro se não terminou ou foi abortada; sessão sem token no `toString`; os três tipos de `Resposta`; estados do `Carregamento` |
| `FormatoDoServidorTest` | 3 | Data do histórico no fuso do jogador; data ausente; textos de resultado e tempo |

### 6.2 `gradlew --version`, `gradlew test` e `gradlew clean build`

Linux, JDK 17 (Temurin 17.0.21.1):

```text
servidor$ ./gradlew --version
Gradle 9.8.2
Launcher JVM:  17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)

servidor$ ./gradlew test
AutenticacaoApiTest > loginCorretoDevolveTokenBearerComExpiracaoENome() PASSED
...
UsuarioApiTest > mesmaSenhaGeraHashesDiferentesPorCausaDoSal() PASSED
BUILD SUCCESSFUL in 36s          (54 testes, 0 falhas)

cliente$ ./gradlew --version
Gradle 8.7
JVM:          17.0.21.1 (Eclipse Adoptium 17.0.21.1+2)

cliente$ ./gradlew clean build
BUILD SUCCESSFUL                 (184 testes, 0 falhas)
```

### 6.3 Chamadas diretas à API

Servidor recém-iniciado, banco vazio, chamadas com o curl. O token aparece abreviado.

```text
1. Cadastro                         201 {"id":1,"nome":"Piloto_1"}
2. Nome repetido com outra caixa    409 {"detail":"Esse nome já está em uso.","instance":"/api/usuarios","status":409,"title":"Nome em uso"}
3. Nome curto                       400 {"detail":"Um ou mais campos são inválidos.", ...,
                                        "erros":[{"campo":"nome","mensagem":"O nome deve ter de 3 a 20 caracteres: letras, números, _ ou -."}]}
4. Login com senha errada           401 {"detail":"Usuário ou senha inválidos.","instance":"/api/auth/login","status":401,"title":"Credenciais inválidas"}
5. Login de usuário inexistente     401 {"detail":"Usuário ou senha inválidos.","instance":"/api/auth/login","status":401,"title":"Credenciais inválidas"}
6. Login correto                    200 {"token":"eyJhbGciOiJIUzI1NiJ9...","tipo":"Bearer","expiraEm":"2026-12-02T02:10:05.574Z","nome":"Piloto_1"}
7. Ranking sem token                401 {"type":"about:blank","title":"Unauthorized","status":401,"detail":"Token ausente, inválido ou expirado. Entre novamente."}
8. Partida (com "usuario":"outro")  201 {"id":1,"dificuldade":"MEDIO","resultado":"VITORIA","pontuacao":58,"duracaoSegundos":40,"movimentos":37,"dataHora":"2026-12-02T00:10:05.771Z"}
9. Derrota                          201 {"id":2,"dificuldade":"DIFICIL","resultado":"DERROTA","pontuacao":-8,...}
10. Dificuldade "IMPOSSIVEL"        400 {..., "erros":[{"campo":"dificuldade","mensagem":"Valor não aceito para este campo."}]}
11. Pontuação 999999, sem duração   400 {..., "erros":[{"campo":"duracaoSegundos","mensagem":"A duração é obrigatória."},
                                                      {"campo":"pontuacao","mensagem":"A pontuação deve estar entre -100000 e 100000."}]}
12. Histórico                       200 [{"id":2,...,"resultado":"DERROTA",...},{"id":1,...,"resultado":"VITORIA",...}]
13. Ranking                         200 [{"posicao":1,"nome":"Piloto_1","pontuacao":58,"dificuldade":"MEDIO","duracaoSegundos":40,"movimentos":37,...}]
```

As respostas 4 e 5 são idênticas, e a 13 mostra a vitória mas não a derrota. A busca por `senha-forte` e por tokens (`eyJ...`) no log do servidor deu **0 ocorrências**.

### 6.4 Roteiro de validação

Executado no Linux com JDK 17. O cliente rodou num servidor X separado (Xephyr), com teclas enviadas por script, semente 4 e áudio com o driver nulo do OpenAL. O servidor rodou com `MISSAOMARTE_TOKEN_SEGREDO` definido.

| # | Passo | Resultado |
|---|---|---|
| 1 | `gradlew --version` nos dois | Servidor: Gradle 9.8.2, JVM 17. Cliente: Gradle 8.7, JVM 17 ✔ |
| 2 | `gradlew test` e `gradlew clean build` | 54 e 184 testes, `BUILD SUCCESSFUL` ✔ |
| 3 | Servidor na porta 8080 | `Tomcat started on port 8080`. Nenhuma senha ou token no log ✔ |
| 4 | Chamadas pela API | Seção 6.3 ✔ |
| 5 | Convidado: jogar uma partida | Vitória com 58 pontos gravada no `ranking.json` e mostrada no ranking local ✔ |
| 6 | Menu `4`, `F2`: criar conta | Senha em asteriscos (com aspas e barra na senha), cadastro 201 e login 200 automáticos, menu com "Piloto: Levi_7" ✔ |
| 7 | Partida logada | Nome da conta, sem digitar. Vitória: "Resultado enviado ao servidor." e ranking global com o jogador na posição 1 ✔ |
| 8 | Segundo jogador | Pedro_N com a mesma pontuação e o mesmo tempo: os dois aparecem **uma vez cada**, e Levi_7 fica na frente por ter vencido antes ✔ |
| 9 | Derrota logada | Enviada (201). O histórico mostra a vitória e a derrota, e o ranking não muda ✔ |
| 10 | Senha errada | "Usuário ou senha inválidos." ✔ |
| 11 | Servidor parado no fim de uma partida logada | "Falha no envio: Não foi possível conectar ao servidor." com `R`. Servidor religado, `R`: "Resultado enviado ao servidor." ✔ (antes da correção da seção 5, aparecia "código -1") |
| 12 | Servidor parado, tentar entrar | "Não foi possível conectar ao servidor.", sem exceção. O modo convidado continua jogável ✔ |
| 13 | Sair da conta | Menu volta ao modo convidado ("Você saiu da conta"), e o ranking local reaparece ✔ |
| 14 | Senha no banco | Consulta no arquivo H2 (abaixo) e teste `bancoGuardaHashBCryptDiferenteDaSenha` ✔ |
| 15 | `com.badlogic` fora de `gdx` e `lwjgl3` | Nenhum arquivo ✔ |
| 16 | `dominio` e fases anteriores | Hash idêntico (seção 6.6). `git status` sem mudanças fora da pasta da Fase 5 e do README da raiz ✔ |

Extra: **sessão expirada**. O servidor foi reiniciado com outro segredo enquanto o jogador estava logado. Ao abrir o ranking global: 401, "Sua sessão expirou. Entre novamente.", e o menu voltou ao modo convidado com o aviso.

Também executado no Windows 11 com JDK Temurin 17.0.21.1 pelo Levi: passos 5, 6 e 7 conforme esperado (vitória com 58 pontos no modo convidado e na partida logada com a mesma semente, menu mostrando "Piloto: ..." depois de criar a conta, "Resultado enviado ao servidor." exibido ao final e o jogador aparecendo no ranking global). Música e efeitos sonoros tocaram normalmente durante a sessão.

Consulta ao arquivo do banco (passo 14), feita com o `org.h2.tools.Shell`:

```text
ID | NOME    | NOME_NORMALIZADO | INICIO_HASH | TAM
1  | Levi_7  | levi_7           | $2a$12$     | 60
2  | Pedro_N | pedro_n          | $2a$12$     | 60
```

### 6.5 Capturas de tela

| Menu no modo convidado | Ranking local (convidado) |
|---|---|
| ![Menu convidado](img/menu-convidado.png) | ![Ranking local](img/ranking-local.png) |

| Criar conta (senha mascarada) | Menu logado |
|---|---|
| ![Criar conta](img/criar-conta.png) | ![Menu logado](img/menu-logado.png) |

| Senha errada | Nova missão logada (nome da conta) |
|---|---|
| ![Senha errada](img/senha-errada.png) | ![Nova partida logado](img/nova-partida-logado.png) |

| Fim de partida: vitória enviada | Ranking global depois da vitória |
|---|---|
| ![Vitória enviada](img/fim-vitoria-enviada.png) | ![Ranking global](img/ranking-global.png) |

| Dois jogadores empatados (desempate pela data) | Derrota enviada |
|---|---|
| ![Dois jogadores](img/ranking-dois-jogadores.png) | ![Derrota enviada](img/fim-derrota-enviada.png) |

| Meu histórico (vitória e derrota) | Sessão expirada |
|---|---|
| ![Histórico](img/historico.png) | ![Sessão expirada](img/sessao-expirada.png) |

| Servidor desligado no fim da partida | Reenvio com `R` depois de religar |
|---|---|
| ![Envio falhou](img/envio-falhou.png) | ![Reenvio](img/reenvio-ok.png) |

| Entrar com o servidor desligado | Convidado jogando sem servidor |
|---|---|
| ![Entrar sem servidor](img/entrar-servidor-desligado.png) | ![Convidado sem servidor](img/convidado-sem-servidor.png) |

### 6.6 Comparação por hash

`sha256sum` dos fontes do `dominio`, na Fase 4 e na Fase 5 (12 primeiros caracteres):

| Arquivo | Fase 4 | Fase 5 |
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

Também idênticos: `infraestrutura/RepositorioRankingJson.java` e todos os arquivos que já existiam em `aplicacao`. O que mudou no cliente, e por quê:

| Arquivo | Novo ou alterado | Por quê |
|---|---|---|
| `aplicacao/servidor/*` (9 arquivos) | Novos | Porta `ServidorDoJogo` e os tipos de apoio, sem libGDX |
| `gdx/rede/ServidorHttp`, `gdx/rede/JsonDoServidor` | Novos | Adaptador HTTP e conversão de JSON |
| `gdx/FormularioDeConta`, `gdx/FormatoDoServidor` | Novos | Lógica de formulário e de formatação, sem libGDX (testáveis) |
| `gdx/TelaConta`, `gdx/TelaRankingGlobal`, `gdx/TelaHistorico` | Novos | Telas novas |
| `gdx/MissaoMarteJogo` | Alterado | Recebe o `ServidorDoJogo` e guarda o modo (sessão) |
| `gdx/TelaBase` | Alterado | `isVisivel()`, para uma resposta atrasada não trocar de tela depois que o jogador saiu |
| `gdx/TelaMenu` | Alterado | Opções do convidado e do logado |
| `gdx/TelaNovaPartida` | Alterado | No modo logado, o nome vem da conta |
| `gdx/TelaPartida` | Alterado | Envio ao servidor no fim (modo logado), com `R` para reenviar |
| `gdx/TelaRanking` | Alterado | Só o título ("RANKING LOCAL") |
| `lwjgl3/Lwjgl3Launcher` | Alterado | `-Dmissaomarte.servidor` e montagem do `ServidorHttp` |
| `build.gradle`, `lwjgl3/build.gradle` | Alterados | Versão 5.0 e comentários |

---

## 7. Limitações e próximos passos

1. **Pontuação não verificável.** O servidor confia no cliente (seção 3.2). Na **Fase 7**, a evolução livre poderia ser a **verificação por repetição**: o cliente envia a semente e a lista de ações, e o servidor rejoga a partida com o mesmo `dominio` e calcula a pontuação ele mesmo.
2. **HTTP em texto claro.** No **Android (Fase 6)**, o sistema bloqueia HTTP sem criptografia por padrão: será preciso liberar o tráfego para o endereço do servidor (`network_security_config` ou `usesCleartextTraffic`) e declarar a permissão `INTERNET`. Além disso, o celular não alcança `127.0.0.1` do computador: o servidor precisará escutar na rede (`MISSAOMARTE_ENDERECO=0.0.0.0`) e o cliente usar o IP do computador (`-Dmissaomarte.servidor` vira uma configuração do app). O caminho certo, fora de um ambiente de aula, é HTTPS.
3. **Sem fila de reenvio.** Se o jogador desistir do envio, o resultado se perde. Na Fase 6 isso pesa mais, porque o celular perde a conexão com frequência. Um arquivo de envios pendentes, reenviados na próxima vez que o jogo conseguir falar com o servidor, resolveria.
4. **Ranking único para todas as dificuldades.** Uma vitória no Fácil compete com uma no Difícil. Um parâmetro `?dificuldade=` no `GET /api/ranking` e abas na tela seriam uma evolução simples para a Fase 7.
5. **Token sem renovação nem revogação, e login sem limite de tentativas** (seção 3.2).
6. **O tempo continua contando durante a pausa** (limitação herdada da Fase 4). Como agora o tempo vai para o ranking global e desempata partidas, ele pesa mais.
7. **Swagger UI ligado por padrão.** Ótimo em aula, mas num servidor publicado ele mostra todas as rotas a quem acessar. Ao publicar (Fase 6), desligar com `SPRINGDOC_SWAGGERUI_ENABLED=false` e `SPRINGDOC_APIDOCS_ENABLED=false`, ou proteger as páginas.
8. **Áudio só validado por carregamento** (herdado da Fase 4).
