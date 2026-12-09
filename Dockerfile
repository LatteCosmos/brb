# ---- build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

# ---- run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/brb-0.1.0.jar app.jar
EXPOSE 8080
# Free hosting plans have ~512 MB of memory: keep the JVM comfortably inside it.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
# Configuration (OWNER_TOKEN, VIEWER_KEY, DB_URL, BREVO_API_KEY, ...) comes from environment variables.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
