FROM openjdk:21-slim
WORKDIR /app
COPY target/bfhl-solution.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
