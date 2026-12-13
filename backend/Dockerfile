# ---------- Etape 1 : compilation ----------
FROM maven:3.9-eclipse-temurin-21 AS construction
WORKDIR /app
COPY pom.xml ./
COPY .mvn .mvn
COPY mvnw ./
RUN mvn -q -B dependency:go-offline || true
COPY src src
RUN mvn -q -B package -DskipTests && mv target/scolaria-backend-*.jar /app/api.jar

# ---------- Etape 2 : execution durcie ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Utilisateur applicatif non root
RUN addgroup -S scolaria && adduser -S scolaria -G scolaria \
    && apk add --no-cache curl

COPY --from=construction --chown=scolaria:scolaria /app/api.jar /app/api.jar

USER scolaria
EXPOSE 8080

# Arret gracieux
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s \
  CMD curl -sf -o /dev/null http://127.0.0.1:8080/api/auth/connexion -X POST || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/api.jar"]
