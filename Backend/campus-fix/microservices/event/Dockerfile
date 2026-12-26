# ==========================================
# Étape 1 : Build de l'application (Maven)
# ==========================================
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /app

# Copie du wrapper Maven et du fichier POM
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw

# Téléchargement des dépendances hors-ligne pour mise en cache Docker
RUN ./mvnw dependency:go-offline -B || true

# Copie des sources et compilation du package JAR
COPY src/ src/
RUN ./mvnw clean package -DskipTests -B

# ==========================================
# Étape 2 : Image d'exécution légère (JRE)
# ==========================================
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Création d'un utilisateur système non-root pour la sécurité
RUN addgroup --system spring && adduser --system spring --ingroup spring
USER spring:spring

# Copie du JAR produit par l'étape de build
COPY --from=build /app/target/event-*.jar app.jar

# Variables d'environnement par défaut
ENV SERVER_PORT=8085 \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-Xms256m -Xmx512m"

EXPOSE 8085

# Point d'entrée de l'application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
