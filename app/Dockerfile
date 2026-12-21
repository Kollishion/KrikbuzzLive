FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common/pom.xml common/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY match-service/pom.xml match-service/pom.xml
COPY realtime-service/pom.xml realtime-service/pom.xml
COPY app/pom.xml app/pom.xml
RUN mvn -q -pl app -am dependency:go-offline
COPY common/src common/src
COPY auth-service/src auth-service/src
COPY match-service/src match-service/src
COPY realtime-service/src realtime-service/src
COPY app/src app/src
RUN mvn -q -pl app -am package -DskipTests
RUN mvn -q -f app/pom.xml package -DskipTests org.springframework.boot:spring-boot-maven-plugin:3.5.16:repackage

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=45 -XX:InitialRAMPercentage=15 -XX:MaxMetaspaceSize=112m -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError"
COPY --from=build /workspace/app/target/app-*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
