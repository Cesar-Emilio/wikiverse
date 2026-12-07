# Etapa 1: compila el jar con Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Primero solo el pom para que las dependencias queden en caché entre construcciones
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# Etapa 2: solo el JRE y el jar
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Sin privilegios de root dentro del contenedor
RUN useradd --system --uid 1001 wikiverse
USER wikiverse

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
