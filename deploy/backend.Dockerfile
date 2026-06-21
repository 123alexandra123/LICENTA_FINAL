FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /build

COPY animal-platform-backend/pom.xml ./pom.xml
COPY animal-platform-backend/src ./src

RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /build/target/*.jar /app/app.jar

RUN mkdir -p /app/uploads
COPY animal-platform-backend/uploads /app/uploads

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
