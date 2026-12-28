# ==========================================
# Etape 1 : Build de l'application (Maven)
# ==========================================
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw

RUN ./mvnw dependency:go-offline -B || true

COPY src/ src/
RUN ./mvnw clean package -DskipTests -B

# ==========================================
# Etape 2 : Image d'execution legere (JRE)
# ==========================================
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN addgroup --system spring && adduser --system spring --ingroup spring
USER spring:spring

COPY --from=build /app/target/room-resource-*.jar app.jar

ENV SERVER_PORT=8086
ENV DB_HOST=host.docker.internal
ENV DB_PORT=3306
ENV DB_NAME=room_resource_db
ENV DB_USER=root
ENV DB_PASSWORD=""
ENV EUREKA_SERVER=http://host.docker.internal:8761/eureka
ENV KEYCLOAK_ISSUER_URI=http://localhost:8180/realms/campus-fix
ENV KEYCLOAK_AUDIENCE=campusfix-api
ENV SECURITY_ENABLED=true
ENV JAVA_OPTS="-Xms256m -Xmx512m"

EXPOSE 8086

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -fsS http://localhost:8086/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
