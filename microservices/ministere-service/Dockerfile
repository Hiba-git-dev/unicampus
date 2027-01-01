# Contexte de build : le dossier microservices/
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -pl ministere-service -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S unicampus && adduser -S unicampus -G unicampus
USER unicampus
WORKDIR /app
COPY --from=build /src/ministere-service/target/ministere-service.jar app.jar
EXPOSE 8090
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
