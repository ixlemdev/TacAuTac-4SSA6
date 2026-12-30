# Etape 1 : compilation du jar avec Maven (pas besoin de Java sur la machine)
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Etape 2 : image d'execution (polices necessaires au PDF)
FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/* && useradd ms4
WORKDIR /app
COPY --from=build /app/target/examen-service-*.jar service.jar
USER ms4
EXPOSE 8084
ENTRYPOINT ["java","-jar","service.jar"]
