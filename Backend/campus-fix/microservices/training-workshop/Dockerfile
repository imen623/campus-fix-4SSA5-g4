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

COPY --from=build /app/target/training-workshop-*.jar app.jar

ENV SERVER_PORT=8083 \
    JAVA_OPTS="-Xms256m -Xmx512m"

EXPOSE 8083

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
