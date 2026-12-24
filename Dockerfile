# Runtime image only: the jar is built first by cicd/scripts/artifact-build.sh (./gradlew assemble).
FROM eclipse-temurin:21-jre

# Links the image to this repo on GitHub, so CI's GITHUB_TOKEN may push it to ghcr.io
LABEL org.opencontainers.image.source="https://github.com/jmodadug/svc-account-service"

WORKDIR /app
RUN useradd --system --uid 10001 app
COPY account-service/build/libs/app.jar app.jar
USER app

EXPOSE 8081
# Use up to 75% of the container's memory for the heap
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
