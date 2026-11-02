# Build context: repository root.
# "core-image" is the image built from core/Dockerfile, provided by docker-compose.yml through additional_contexts.
FROM core-image AS build

COPY app/pom.xml app/pom.xml
COPY app/src app/src

RUN mvn -B -f app/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /workspace/app/target/ticket-api.jar ticket-api.jar

EXPOSE 8181

ENTRYPOINT ["java", "-jar", "ticket-api.jar"]
