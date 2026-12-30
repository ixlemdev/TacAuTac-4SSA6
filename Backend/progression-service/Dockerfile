# ==============================================================================
# Dockerfile — progression-service (MS5)
# Base : Eclipse Temurin Java 17 JRE
# Base embarquée : H2 (mode fichier) dans /app/data (volume Docker)
# Port exposé : 8085
# ==============================================================================

# Étape 1 : Construction Maven
FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# Étape 2 : Image d'exécution légère
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN mkdir -p /app/data
COPY --from=builder /app/target/progression-service-*.jar app.jar

ENV H2_DATA_DIR=/app/data
VOLUME ["/app/data"]

EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
