# Etape 1 : fabriquer le jar dans un conteneur Maven (equivalent de "mvn clean install", sans Java sur la machine)
# $BUILDPLATFORM : le jar est fabrique sur la machine locale, meme pour une image destinee a un autre processeur
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Etape 2 : l'image finale, avec Java 17 et le jar seulement
FROM eclipse-temurin:17-jre
WORKDIR /app
EXPOSE 8083
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
