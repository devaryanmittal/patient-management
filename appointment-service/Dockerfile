# =========================
# Stage 1: Build application
# =========================
FROM maven:3.9.14-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .

RUN mvn dependency:go-offline -B

COPY src ./src

RUN mvn clean package -DskipTests -B

# =========================
# Stage 2: Run application
# =========================
FROM eclipse-temurin:17-jre-noble

WORKDIR /app

RUN groupadd --system appgroup && \
    useradd --system --gid appgroup appuser

COPY --from=build --chown=appuser:appgroup \
    /app/target/appointment-service-0.0.1-SNAPSHOT.jar app.jar

USER appuser

EXPOSE 4006

ENTRYPOINT ["java", "-jar", "app.jar"]
