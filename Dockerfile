# ===== Estágio 1: BUILD (tem JDK, compila e gera o .jar) =====
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# 1) Primeiro só o que o Maven precisa pra baixar as dependências
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# 2) Depois o código-fonte, e gera o jar
COPY src src
RUN ./mvnw package -DskipTests -B

# ===== Estágio 2: RUNTIME (só o necessário pra RODAR) =====
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/ingressos-api-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]