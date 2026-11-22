# Imagen del frontend de Gamer Events.
# Etapa 1: compila con el Maven Wrapper (sin pruebas, se ejecutan antes en el equipo de desarrollo).
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B clean package -DskipTests

# Etapa 2: imagen liviana solo con el JRE, ejecutada con un usuario sin privilegios.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home appuser
COPY --from=build /app/target/frontend-0.0.1-SNAPSHOT.jar /app/app.jar
USER appuser
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app/app.jar"]
