# Stage 1: Build Spring Boot JAR with Java 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY Panda_Shirt/pom.xml ./pom.xml
RUN mvn -B -q dependency:go-offline

COPY Panda_Shirt/src ./src
RUN mvn -B package -DskipTests

# Stage 2: Lightweight JRE runtime
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/target/*.jar /app/app.jar
RUN chown app:app /app/app.jar

USER app
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
