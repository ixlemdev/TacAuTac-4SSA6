# Étape 1 : compilation du jar avec Maven (pas besoin de Java sur la machine)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Étape 2 : image d'exécution légère (imposée par le dossier : eclipse-temurin:17-jre)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/profil-service-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
