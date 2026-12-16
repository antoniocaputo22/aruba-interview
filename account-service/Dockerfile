FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY aruba-parent/pom.xml aruba-parent/pom.xml
COPY account-service/pom.xml account-service/pom.xml
COPY account-service/src account-service/src

RUN mvn -f aruba-parent/pom.xml install -N
RUN mvn -f account-service/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/account-service/target/account-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
