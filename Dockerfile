# Made by [MR Ferry™] on Desember 2026

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY target/chitchat-*.jar app.jar
EXPOSE 8280
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
