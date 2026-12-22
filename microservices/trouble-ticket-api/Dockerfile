FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
WORKDIR /app/microservices/trouble-ticket-api
COPY microservices/trouble-ticket-api/pom.xml .
COPY microservices/trouble-ticket-api/src src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/microservices/trouble-ticket-api/target/trouble-ticket-api-*.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
