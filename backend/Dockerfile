# Build stage
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S nexacraft && adduser -S nexacraft -G nexacraft
RUN mkdir -p /app/storage/uploads /app/storage/documents && chown -R nexacraft:nexacraft /app/storage
COPY --from=build /app/target/*.jar app.jar
RUN chown nexacraft:nexacraft app.jar

USER nexacraft
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD sh -c 'wget -qO- "http://localhost:${PORT:-8080}/actuator/health" || exit 1'

ENTRYPOINT ["java", "-jar", "app.jar"]
