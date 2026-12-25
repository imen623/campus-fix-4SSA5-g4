FROM maven:3.9.14-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
ENV TZ=Africa/Tunis
COPY --from=build --chown=10001:10001 /workspace/target/greencampus.jar /app/greencampus.jar
USER 10001:10001
EXPOSE 8095
ENTRYPOINT ["java", "-jar", "/app/greencampus.jar"]
