FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
EXPOSE 8080
COPY target/pizzadronz.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
