# ---------- build stage ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---------- run stage ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN mkdir -p /app/dumps /app/logs
COPY --from=build /workspace/target/heap-leak-lab-*.jar app.jar

# Small heap + automatic heap dump on OutOfMemoryError.
# ExitOnOutOfMemoryError makes the JVM stop after the dump, like you want in production
# (a half-broken JVM is worse than a restart). Override JAVA_OPTS with -e to experiment.
ENV JAVA_OPTS="-Xms128m -Xmx256m \
 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/app/dumps/ \
 -XX:+ExitOnOutOfMemoryError \
 -Xlog:gc:file=/app/logs/gc.log:time,uptime,level,tags"
ENV SPRING_PROFILES_ACTIVE=""

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
