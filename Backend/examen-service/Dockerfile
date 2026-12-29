FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache fontconfig font-dejavu && adduser -D ms4
WORKDIR /app
COPY target/examen-service-*.jar service.jar
USER ms4
EXPOSE 8084
ENTRYPOINT ["java","-XX:MaxRAMPercentage=65","-jar","service.jar"]
