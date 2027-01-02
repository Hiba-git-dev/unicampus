#!/bin/sh
set -eu
umask 077
if [ ! -s /tmp/gateway.p12 ]; then
    keytool -genkeypair -storetype PKCS12 -keystore /tmp/gateway.p12 -storepass:env TLS_PASSWORD \
        -keyalg RSA -keysize 3072 -alias localhost -validity 90 -dname CN=localhost \
        -ext SAN=dns:localhost,ip:127.0.0.1,dns:gateway
fi
exec java -XX:MaxRAMPercentage=70 -jar app.jar
