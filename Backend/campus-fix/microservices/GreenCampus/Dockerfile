FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

ENV TZ=Africa/Tunis

ARG JAR_FILE=target/greencampus.jar
COPY --chown=10001:10001 ${JAR_FILE} /app/app.jar

USER 10001:10001

EXPOSE 8099

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
