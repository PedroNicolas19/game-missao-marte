# Imagem do servidor de ranking (Fase 6). Duas etapas: a primeira compila com o
# JDK e o wrapper do projeto; a segunda leva só o JRE e o JAR, menor e sem as
# ferramentas de compilação.
#
#   docker build -t missao-marte-servidor .
#   docker run -p 8080:8080 -e MISSAOMARTE_TOKEN_SEGREDO=... -v missao-dados:/dados missao-marte-servidor
#
# Veja DEPLOY.md. Nenhum segredo fica na imagem: o do token chega por variável de ambiente.

# ---------------------------------------------------------------- etapa 1: build
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

# Primeiro só o wrapper e os scripts do Gradle: esta camada fica em cache e o
# Gradle não é baixado de novo quando só o código muda.
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
# Se o repositório foi clonado no Windows com CRLF, o gradlew não roda no Linux.
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew --no-daemon --version

COPY src src
# Os testes rodam no CI e na máquina de quem desenvolve (gradlew test), não na imagem.
RUN ./gradlew --no-daemon bootJar -x test

# ---------------------------------------------------------------- etapa 2: execução
FROM eclipse-temurin:17-jre

# Usuário sem privilégios: o processo não roda como root dentro do contêiner.
RUN groupadd --system missao \
    && useradd --system --gid missao --home-dir /app --shell /usr/sbin/nologin missao \
    && mkdir -p /dados \
    && chown missao:missao /dados

WORKDIR /app
COPY --from=build /app/build/libs/missao-marte-servidor.jar app.jar

# No contêiner o servidor escuta em todas as interfaces (o isolamento é do próprio
# contêiner) e grava o banco H2 em /dados, que deve ser um volume.
ENV MISSAOMARTE_ENDERECO=0.0.0.0 \
    MISSAOMARTE_DADOS=/dados
VOLUME /dados
EXPOSE 8080

USER missao
# Respeita o limite de memória do contêiner. A porta vem de MISSAOMARTE_PORTA ou PORT (padrão 8080).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
