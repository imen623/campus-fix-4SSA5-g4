FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

ENV TZ=Africa/Tunis

ARG JAR_FILE=target/Gateway-0.0.1-SNAPSHOT.jar
COPY --chown=10001:10001 ${JAR_FILE} /app/app.jar

USER 10001:10001

EXPOSE 8089

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
