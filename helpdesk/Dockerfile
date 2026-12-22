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

# Practice start: record the loaded classes so that real starts can reuse them (class data sharing).
# It needs no database, and the values below are placeholders used only during the build.
# If it fails, the build continues and the app simply starts without the shared archive.
RUN java -XX:ArchiveClassesAtExit=app.jsa -XX:TieredStopAtLevel=1 -XX:+UseSerialGC \
      -Dspring.context.exit=onRefresh \
      -Dspring.flyway.enabled=false \
      -Dspring.jpa.hibernate.ddl-auto=none \
      -Dspring.jpa.database-platform=org.hibernate.dialect.MySQLDialect \
      -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
      -DDB_URL=jdbc:mysql://localhost/unused -DDB_USERNAME=unused -DDB_PASSWORD=unused \
      -DJWT_SECRET=placeholder-used-only-while-building \
      -jar app.jar \
    || echo "Shared class archive was not created"

EXPOSE 80
# These flags favour a quick start, because idle instances are shut down.
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
