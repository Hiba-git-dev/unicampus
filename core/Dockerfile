FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests && \
    cp /root/.m2/repository/org/postgresql/postgresql/*/postgresql-*.jar /tmp/postgresql.jar
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -N \
    org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy \
    -Dartifact=org.apache.kafka:kafka-clients:4.2.2 -DoutputDirectory=/tmp

FROM quay.io/wildfly/wildfly-ee-10:41.0.1.Final-1-jdk21
# Module optionnel livré par le serveur, distinct du WAR. Vérifier la version avant remplacement.
COPY --from=build --chown=jboss:root /tmp/kafka-clients-4.2.2.jar /opt/jboss/wildfly/modules/system/layers/base/org/apache/kafka/client/main/
RUN cd /opt/jboss/wildfly/modules/system/layers/base/org/apache/kafka/client/main && \
    test -f kafka-clients-4.2.1.jar && grep -Fq 'kafka-clients-4.2.1.jar' module.xml && \
    sed -i 's/4\.2\.1/4.2.2/g' module.xml && grep -Fq 'kafka-clients-4.2.2.jar' module.xml && \
    rm kafka-clients-4.2.1.jar
COPY --from=build --chown=jboss:root /tmp/postgresql.jar /tmp/postgresql.jar
COPY --chown=jboss:root configuration.cli /tmp/configuration.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/configuration.cli && \
    mkdir -p /opt/jboss/wildfly/standalone/data/uploads
COPY --from=build --chown=jboss:root /src/target/*.war /opt/jboss/wildfly/standalone/deployments/core.war
USER jboss
EXPOSE 8080
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-c", "standalone-full.xml", "-b", "0.0.0.0"]
