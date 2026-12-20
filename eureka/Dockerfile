ARG MODULE=eureka

FROM maven:3.9-eclipse-temurin-17 AS build
ARG MODULE
WORKDIR /app

COPY pom.xml .
COPY ${MODULE}/pom.xml ${MODULE}/pom.xml
COPY ${MODULE}/src ${MODULE}/src

RUN cd ${MODULE} && mvn -q package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends curl wget \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/${MODULE}/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
