# syntax=docker/dockerfile:1

# ---- Etapa 1: compilar ----
# Imagen con Java 21 completo (JDK). Usa el wrapper mvnw: no hace falta Maven instalado
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# --mount=type=cache: guarda las dependencias descargadas entre builds y entre servicios
# -DskipTests: los tests se corren aparte (en CI); aquí solo se empaqueta
RUN --mount=type=cache,target=/root/.m2 \
    chmod +x mvnw && ./mvnw -q package -DskipTests && cp target/*.jar app.jar

# ---- Etapa 2: ejecutar ----
# Solo el JRE y el .jar: imagen más liviana y sin código fuente ni Maven
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system app          # usuario sin privilegios (seguridad: no correr como root)
COPY --from=build /app/app.jar app.jar
USER app
ENTRYPOINT ["java", "-jar", "app.jar"]