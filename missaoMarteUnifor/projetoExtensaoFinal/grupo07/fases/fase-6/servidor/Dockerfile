# Etapa 1: compilar o jar com o Gradle do projeto (JDK 17). Sem testes: rodam antes, no CI ou na máquina.
FROM eclipse-temurin:17-jdk AS compilar
WORKDIR /app
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

# Etapa 2: imagem final só com o JRE e o jar; roda sem privilégios de administrador.
FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 --no-create-home app \
    && mkdir /dados && chown app /dados
WORKDIR /app
COPY --from=compilar /app/build/libs/missaomarte-servidor.jar app.jar
USER app

# O servidor escuta em todas as interfaces DENTRO do contêiner (quem expõe é o docker/hospedagem).
# O segredo do token NÃO fica na imagem: passe MISSAOMARTE_JWT_SEGREDO ao executar (veja DEPLOY.md).
ENV SERVIDOR_ENDERECO=0.0.0.0 \
    MISSAOMARTE_DADOS=/dados
# H2 em arquivo: monte um volume em /dados para o banco sobreviver a reinícios.
VOLUME /dados
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
