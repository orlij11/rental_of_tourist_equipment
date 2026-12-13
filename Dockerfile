FROM gradle:8.10-jdk21-jammy AS sources

USER gradle
RUN mkdir -p /home/gradle/project
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle build.gradle settings.gradle ./
COPY --chown=gradle:gradle src/ src/

FROM sources AS console-build
RUN gradle --no-daemon installDist

FROM eclipse-temurin:21-jre-jammy AS console

WORKDIR /app
COPY --from=console-build /home/gradle/project/build/install/tourist-equipment/ ./
ENTRYPOINT ["/app/bin/tourist-equipment"]

FROM sources AS web-build
RUN gradle --no-daemon war

FROM tomcat:10.1-jdk21-temurin AS web
RUN sed -i 's/%r/%m %U %H/g' /usr/local/tomcat/conf/server.xml
COPY --from=web-build /home/gradle/project/build/libs/tourist-equipment.war /usr/local/tomcat/webapps/ROOT.war
