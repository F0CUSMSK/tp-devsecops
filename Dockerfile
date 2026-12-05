# Stage 1: Build with Maven and JDK 17
FROM maven:3.10.0-eclipse-temurin-27 AS build

WORKDIR /workspace

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Hardened JRE 17 runtime
FROM eclipse-temurin:17.0.21.1_2-jre-noble

WORKDIR /app

RUN groupadd --gid 1001 appgroup \
    && useradd --uid 1001 --gid 1001 --shell /usr/sbin/nologin --create-home appuser \
    && chown -R 1001:1001 /app

COPY --from=build --chown=1001:1001 /workspace/target/democyber-0.0.1-SNAPSHOT.jar app.jar

USER 1001

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD ["curl", "-fsS", "http://localhost:8080/actuator/health"]

ENTRYPOINT ["java", "-jar", "app.jar"]
