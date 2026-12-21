FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common/pom.xml common/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY match-service/pom.xml match-service/pom.xml
COPY realtime-service/pom.xml realtime-service/pom.xml
COPY gateway/pom.xml gateway/pom.xml
COPY common/src common/src
COPY gateway/src gateway/src
RUN mvn -B -pl gateway -am package -DskipTests
RUN mvn -B -pl gateway -am install -DskipTests
RUN mvn -B -f gateway/pom.xml package -DskipTests org.springframework.boot:spring-boot-maven-plugin:3.5.16:repackage
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/gateway/target/gateway-0.1.0-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
