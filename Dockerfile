FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app


COPY pom.xml .

COPY user-service/pom.xml user-service/pom.xml
COPY src user-service/src


RUN mvn -q install -N -DskipTests && cd user-service && mvn -q package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl wget \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/user-service/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
