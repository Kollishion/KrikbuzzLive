FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common/pom.xml common/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY match-service/pom.xml match-service/pom.xml
COPY realtime-service/pom.xml realtime-service/pom.xml
COPY gateway/pom.xml gateway/pom.xml
RUN mvn -q -pl realtime-service -am dependency:go-offline
COPY common/src common/src
COPY realtime-service/src realtime-service/src
RUN mvn -q -pl realtime-service -am package -DskipTests
RUN mvn -q -pl realtime-service -am install -DskipTests
RUN mvn -q -f realtime-service/pom.xml package -DskipTests org.springframework.boot:spring-boot-maven-plugin:3.5.16:repackage
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/realtime-service/target/realtime-service-*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
