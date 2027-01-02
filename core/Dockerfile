FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests && \
    cp /root/.m2/repository/org/postgresql/postgresql/*/postgresql-*.jar /tmp/postgresql.jar

FROM quay.io/wildfly/wildfly-ee-10:41.0.1.Final-1-jdk21
COPY --from=build --chown=jboss:root /tmp/postgresql.jar /tmp/postgresql.jar
COPY --chown=jboss:root configuration.cli /tmp/configuration.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/configuration.cli && \
    mkdir -p /opt/jboss/wildfly/standalone/data/uploads
COPY --from=build --chown=jboss:root /src/target/*.war /opt/jboss/wildfly/standalone/deployments/core.war
USER jboss
EXPOSE 8080
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-c", "standalone-full.xml", "-b", "0.0.0.0"]
