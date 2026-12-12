FROM gradle:8.10-jdk21-jammy AS build

USER gradle
RUN mkdir -p /home/gradle/project
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle build.gradle settings.gradle ./
COPY --chown=gradle:gradle src/ src/
RUN gradle --no-daemon installDist

FROM eclipse-temurin:21-jre-jammy

WORKDIR /app
COPY --from=build /home/gradle/project/build/install/tourist-equipment/ ./
ENTRYPOINT ["/app/bin/tourist-equipment"]
