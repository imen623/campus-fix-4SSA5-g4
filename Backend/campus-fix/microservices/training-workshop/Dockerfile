FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

ENV TZ=Africa/Tunis

ARG JAR_FILE=target/training-workshop-0.0.1-SNAPSHOT.jar
COPY --chown=10001:10001 ${JAR_FILE} /app/app.jar

USER 10001:10001

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
