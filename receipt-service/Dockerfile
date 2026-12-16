FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY aruba-parent/pom.xml aruba-parent/pom.xml
COPY receipt-service/pom.xml receipt-service/pom.xml
COPY receipt-service/src receipt-service/src

RUN mvn -f aruba-parent/pom.xml install -N
RUN mvn -f receipt-service/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/receipt-service/target/receipt-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
