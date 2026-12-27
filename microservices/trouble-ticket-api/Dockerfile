FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
WORKDIR /app/microservices/trouble-ticket-api
COPY microservices/trouble-ticket-api/ ./
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/microservices/trouble-ticket-api/trouble-ticket-boot/target/trouble-ticket-boot-*.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
