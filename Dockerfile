# ---- Stage 1: Build ----
FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /app

# Copiar Maven Wrapper y pom.xml primero para aprovechar la caché de capas
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Asegurar permisos y saltos de línea Unix en mvnw (útil en entornos Windows)
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

# Descargar dependencias
RUN ./mvnw dependency:go-offline -B

# Copiar el código fuente y empaquetar el JAR
COPY src/ src/
RUN ./mvnw package -DskipTests -B

# ---- Stage 2: Runtime ----
FROM eclipse-temurin:25-jre-alpine AS runtime

WORKDIR /app

# Crear usuario no-root para ejecutar la aplicación
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
