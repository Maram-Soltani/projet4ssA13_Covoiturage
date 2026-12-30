
# Build stage
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /src

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S app && \
    adduser -S app -G app && \
    mkdir logs && \
    chown app:app logs

COPY --from=build /src/target/*.jar app.jar

USER app

EXPOSE 8087

ENTRYPOINT ["java", "-jar", "app.jar"]
