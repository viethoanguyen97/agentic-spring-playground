# One Dockerfile for every application module. It packs the jar that Maven built; it does not compile.
#
#   mvn clean package -DskipTests
#   docker build --build-arg MODULE=spring-graphql -t spring-graphql .
#
# The base is pinned by digest, so the same commit always gives the same JRE. Dependabot raises the digest.
FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89 AS base

FROM base AS layers
ARG MODULE
WORKDIR /build
COPY ${MODULE}/target/${MODULE}-*-exec.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination layers

FROM base
# Numeric, so that a platform can check "not root" without reading /etc/passwd
RUN addgroup -S -g 10001 app && adduser -S -D -H -u 10001 -G app app
WORKDIR /app
# What changes least comes first: a code change only replaces the last layer
COPY --from=layers /build/layers/dependencies/ ./
COPY --from=layers /build/layers/spring-boot-loader/ ./
COPY --from=layers /build/layers/snapshot-dependencies/ ./
COPY --from=layers /build/layers/application/ ./
USER 10001:10001
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
