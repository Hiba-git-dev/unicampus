FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -pl gateway package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S unicampus && adduser -S unicampus -G unicampus
USER unicampus
WORKDIR /app
COPY --from=build /src/gateway/target/gateway.jar app.jar
COPY gateway/start.sh /app/start.sh
EXPOSE 8443
ENTRYPOINT ["sh", "/app/start.sh"]
