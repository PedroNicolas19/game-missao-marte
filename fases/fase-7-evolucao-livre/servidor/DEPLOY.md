# Publicação do servidor de ranking (Fase 6)

Roteiro para o celular (ou outro computador) alcançar o servidor. São **dois caminhos**:

- **A. Wi-Fi local**: o servidor roda no seu computador e o celular acessa pela rede da casa ou do laboratório. É o caminho mais simples para testar e para a apresentação.
- **B. Contêiner na nuvem**: a imagem do `Dockerfile` roda num provedor que executa contêineres, com HTTPS do próprio provedor.

> **Exemplo acadêmico.** Não há alta disponibilidade, backup, limite de tentativas de login nem proteção contra abuso. Leia os [avisos](#avisos-obrigatórios) antes de publicar.

Este arquivo não traz nenhuma credencial real. Onde aparece `<...>`, troque pelo seu valor.

## Variáveis de ambiente

| Variável | Padrão | Para quê |
|---|---|---|
| `MISSAOMARTE_ENDERECO` | `127.0.0.1` | Endereço de escuta. `127.0.0.1` aceita só a própria máquina; `0.0.0.0` aceita qualquer interface (rede local, contêiner) |
| `MISSAOMARTE_PORTA` | `PORT`, senão `8080` | Porta. Muitos provedores de nuvem informam a porta na variável `PORT`, que é usada se `MISSAOMARTE_PORTA` não existir |
| `MISSAOMARTE_TOKEN_SEGREDO` | aleatório a cada execução | Segredo que assina os tokens (pelo menos 32 bytes). **Obrigatório na prática** fora da sua máquina |
| `MISSAOMARTE_DADOS` | `./dados` (no contêiner, `/dados`) | Pasta do banco H2 em arquivo |
| `SPRINGDOC_SWAGGERUI_ENABLED`, `SPRINGDOC_APIDOCS_ENABLED` | `true` | `false` desliga a documentação interativa (`/swagger-ui.html` e `/v3/api-docs`). **Desligue na nuvem** |

O Spring lê variáveis de ambiente removendo pontos e hífens do nome da propriedade e passando para maiúsculas. Por exemplo, `server.port` pode vir de `SERVER_PORT`, e `springdoc.swagger-ui.enabled` vem de `SPRINGDOC_SWAGGERUI_ENABLED`.

## Verificação de saúde

`GET /api/saude` é público e responde `200` com `{"status":"ok"}` enquanto o servidor está no ar. O botão **Testar conexão** do jogo e a verificação de saúde do provedor usam essa rota. O restante da API continua exigindo token (`GET /api/ranking` sem token responde `401`).

```bash
curl http://localhost:8080/api/saude          # {"status":"ok"}
curl -i http://localhost:8080/api/ranking     # 401
```

## Construir o JAR

```bash
cd fases/fase-6-android/servidor
./gradlew test bootJar                        # Windows: .\gradlew.bat test bootJar
java -jar build/libs/missao-marte-servidor.jar
```

O nome do JAR é fixo (`missao-marte-servidor.jar`, sem a versão), para o `Dockerfile` e os comandos não mudarem a cada versão. Ao receber o sinal de parada (`Ctrl+C`, `docker stop`, novo deploy), o servidor faz **encerramento gracioso**: para de aceitar conexões e espera as requisições em andamento terminarem, por até 20 segundos.

---

## A. Wi-Fi local

O computador e o celular precisam estar na **mesma rede**.

### 1. Escutar em todas as interfaces

Por padrão o servidor escuta só em `127.0.0.1`. Nesse caso **nenhum outro aparelho o alcança**, nem com o firewall liberado. Para aceitar a rede local, use `0.0.0.0`:

Windows (PowerShell):

```powershell
cd fases\fase-6-android\servidor
$env:MISSAOMARTE_ENDERECO = "0.0.0.0"
$env:MISSAOMARTE_TOKEN_SEGREDO = "<texto aleatório com 32 ou mais caracteres>"
.\gradlew.bat bootRun --console=plain
```

Linux/macOS:

```bash
cd fases/fase-6-android/servidor
MISSAOMARTE_ENDERECO=0.0.0.0 MISSAOMARTE_TOKEN_SEGREDO='<texto aleatório com 32 ou mais caracteres>' ./gradlew bootRun --console=plain
```

### 2. Liberar a porta no firewall, só para a rede privada

Windows (PowerShell **como administrador**). A regra vale só para redes do perfil "Privado". Confira se a sua Wi-Fi está como Privada em *Configurações > Rede e Internet*:

```powershell
New-NetFirewallRule -DisplayName "Missao Marte 8080" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Private
# Para remover depois:
Remove-NetFirewallRule -DisplayName "Missao Marte 8080"
```

Linux com `ufw`, aceitando só a sub-rede local (troque pela sua):

```bash
sudo ufw allow from 192.168.0.0/24 to any port 8080 proto tcp
```

### 3. Descobrir o IP do computador

- Windows: `ipconfig` (linha "Endereço IPv4" do adaptador Wi-Fi).
- Linux: `hostname -I` ou `ip -4 addr`.
- macOS: `ipconfig getifaddr en0`.

É um endereço de rede privada, como `192.168.0.10` ou `10.0.0.5`.

### 4. Configurar o jogo

No celular, abra **Configurar servidor** (menu, opção 6), digite o IP, a porta `8080` e HTTPS **Não**. Toque em **Testar conexão**: deve aparecer "Conexão OK". Depois toque em **Salvar**.

O APK de **debug** aceita HTTP. O de **release** só aceita HTTPS, então use o caminho B para ele.

### Alternativa: `adb reverse` (celular no cabo USB)

Sem rede Wi-Fi, ou se o firewall atrapalhar, o `adb` encaminha uma porta do celular para o computador pelo cabo:

```bash
adb reverse tcp:8080 tcp:8080
```

Assim, `http://localhost:8080` **no celular** chega ao servidor do computador, e o servidor pode continuar em `127.0.0.1`. Esse já é o endereço padrão do APK gerado sem `-PservidorPadrao`. No **emulador**, o computador é `10.0.2.2` (`-PservidorPadrao=http://10.0.2.2:8080`).

---

## B. Contêiner na nuvem

### 1. Construir e testar a imagem

```bash
cd fases/fase-6-android/servidor
docker build -t missao-marte-servidor .
docker run --rm -p 8080:8080 \
  -e MISSAOMARTE_TOKEN_SEGREDO='<texto aleatório com 32 ou mais caracteres>' \
  -v missao-dados:/dados \
  missao-marte-servidor
curl http://localhost:8080/api/saude
```

O que o `Dockerfile` faz:

| Etapa | O quê |
|---|---|
| `build` (`eclipse-temurin:17-jdk`) | Copia o wrapper e compila com `./gradlew bootJar`. O wrapper fica numa camada própria, em cache |
| execução (`eclipse-temurin:17-jre`) | Só o JRE e o JAR: imagem menor, sem compilador nem código-fonte |
| `useradd ... missao` + `USER missao` | O processo **não roda como root** |
| `ENV MISSAOMARTE_ENDERECO=0.0.0.0` | Dentro do contêiner o isolamento é do Docker; a porta só fica exposta se for publicada (`-p`) |
| `VOLUME /dados` | O banco H2 fica fora da imagem. Sem volume, é apagado junto com o contêiner |
| `-XX:MaxRAMPercentage=75` | A JVM respeita o limite de memória do contêiner |

O segredo do token **não** está na imagem: ele chega por `-e` (ou pelo painel do provedor).

### 2. Publicar num provedor

Os passos mudam de um provedor para outro, mas a ideia é a mesma:

1. Envie o repositório (ou a imagem) para um serviço que roda contêineres a partir de um `Dockerfile`.
2. Diretório do `Dockerfile`: `fases/fase-6-android/servidor`.
3. Variáveis: `MISSAOMARTE_TOKEN_SEGREDO` (gerada pelo painel, nunca no repositório), `SPRINGDOC_SWAGGERUI_ENABLED=false` e `SPRINGDOC_APIDOCS_ENABLED=false`. A porta costuma vir em `PORT`, e o servidor já a usa.
4. Verificação de saúde (*health check*): caminho `/api/saude`.
5. Disco persistente, se o plano oferecer: monte em `/dados`.
6. O provedor entrega um endereço `https://<nome>.<provedor>`. O HTTPS é dele (o certificado termina no proxy do provedor, que repassa ao contêiner).
7. No jogo: endereço `<nome>.<provedor>`, porta `443`, HTTPS **Sim**, **Testar conexão**, **Salvar**.

Não foi feita publicação real nesta fase (veja "O que não foi verificado" no tutorial).

---

## Avisos obrigatórios

- **HTTP só em rede de confiança.** Com HTTP, a senha (no login) e o token (em toda requisição) viajam sem criptografia: qualquer um na mesma rede pode lê-los. O jogo mostra um aviso quando o endereço usa HTTP fora da máquina e das redes privadas. O APK de release só aceita HTTPS.
- **Dados podem ser perdidos em planos gratuitos.** Muitos planos gratuitos têm sistema de arquivos **efêmero**: o banco H2 em `/dados` some a cada novo deploy ou reinício, se não houver disco persistente. Ranking e contas voltam a zero.
- **Partida a frio.** Planos gratuitos desligam o serviço depois de um tempo sem acesso. O primeiro acesso pode levar dezenas de segundos e passar do tempo limite do jogo (5 s): o jogo mostra "Não foi possível conectar ao servidor". Espere alguns segundos e tente de novo (o **Testar conexão** serve para "acordar" o servidor).
- **Segredo do token.** Defina `MISSAOMARTE_TOKEN_SEGREDO` com pelo menos 32 caracteres aleatórios, pelo painel do provedor ou por variável de ambiente. Sem ela, cada reinício gera outro segredo e todos os jogadores precisam entrar de novo. Nunca coloque o segredo no repositório, no `Dockerfile` ou em log. Quem tem o segredo consegue criar tokens em nome de qualquer jogador.
- **Swagger.** O servidor tem Swagger UI (`/swagger-ui.html`) e a descrição OpenAPI (`/v3/api-docs`), **ligados por padrão** e públicos para leitura. Eles mostram todas as rotas a quem acessar, e o "Try it out" faz chamadas de verdade. Na nuvem, desligue os dois (`SPRINGDOC_SWAGGERUI_ENABLED=false` e `SPRINGDOC_APIDOCS_ENABLED=false`; as páginas passam a dar 404) ou proteja-os. No caminho A (Wi-Fi local), ficam visíveis para quem estiver na mesma rede.
- **Sem limite de tentativas de login.** Nada impede alguém de testar muitas senhas em sequência (força bruta). As senhas ficam em BCrypt, o que torna cada tentativa mais lenta, mas não há bloqueio por tentativas. Use senhas longas e não reaproveite senhas de outros serviços.
- **Pontuação vem do cliente.** O servidor confere os limites dos valores, mas não tem como provar que a partida aconteceu. Um cliente modificado pode enviar pontuações falsas.
