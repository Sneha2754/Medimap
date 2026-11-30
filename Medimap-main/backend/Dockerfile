# ---- MediMap API (Spring Boot) ----
# Stage 1: build the jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# Stage 2: slim runtime
FROM eclipse-temurin:21-jre-alpine
ENV MEDIMAP_ENV=production \
    PORT=4000 \
    DATA_DIR=/data \
    TZ=Asia/Kolkata \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
RUN apk add --no-cache tzdata \
 && addgroup -S app && adduser -S app -G app \
 && mkdir -p /data && chown app:app /data
WORKDIR /app
COPY --from=build --chown=app:app /build/target/medimap-api.jar app.jar
USER app
EXPOSE 4000
VOLUME ["/data"]
HEALTHCHECK --interval=15s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://127.0.0.1:${PORT:-4000}/api/health >/dev/null || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
