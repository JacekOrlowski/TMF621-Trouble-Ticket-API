FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
WORKDIR /app/microservices/auth-server
COPY microservices/auth-server/pom.xml .
COPY microservices/auth-server/src src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/microservices/auth-server/target/auth-server-*.jar app.jar
USER 10001
EXPOSE 9000
ENTRYPOINT ["java","-jar","app.jar"]
