# Builds the core library and installs it into the image's local Maven repository.
# app/Dockerfile starts from this image. The core has no server, so its container only exits.
# Build context: repository root.
FROM maven:3.9.12-eclipse-temurin-25

WORKDIR /workspace

COPY pom.xml pom.xml
COPY core/pom.xml core/pom.xml
COPY core/src core/src

# app is not part of this image, so the parent is installed on its own
RUN mvn -B -N install
RUN mvn -B -f core/pom.xml install

CMD ["sh", "-c", "echo 'ticket-core is a library and has no server to run'"]
