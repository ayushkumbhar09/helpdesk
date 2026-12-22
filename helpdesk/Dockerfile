# Build the jar, then unpack it: an unpacked app starts faster than a single jar.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn --batch-mode dependency:go-offline
COPY src ./src
RUN mvn --batch-mode package -DskipTests \
    && cp target/helpdesk-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --destination extracted

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/extracted/lib ./lib
COPY --from=build /build/extracted/app.jar ./
ENV SPRING_PROFILES_ACTIVE=prod PORT=80
EXPOSE 80
# These flags favour a quick start, because idle instances are shut down.
ENTRYPOINT ["java", "-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
