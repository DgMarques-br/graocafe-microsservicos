# Contexto de build = raiz do monorepo (ver docker-compose.yml): docker build -f servico-b/Dockerfile .
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY servico-b/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY servico-b/src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build --chown=app:app /build/target/*.jar app.jar
USER app
ENV JAVA_TOOL_OPTIONS="-Xmx256m"
# A porta vem da variável PORT (Spring: server.port=${PORT:default}); o Render a injeta.
ENTRYPOINT ["java", "-jar", "app.jar"]
