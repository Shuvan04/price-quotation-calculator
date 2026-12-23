FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY db db
COPY src src
RUN mvn -B -ntp package

FROM tomcat:10.1-jre21-temurin
# The host chooses the port through PORT. The shutdown port is not needed in a container.
RUN sed -i -e 's/port="8080"/port="${port.http}"/' -e 's/port="8005"/port="-1"/' conf/server.xml \
    && useradd --system app && chown -R app conf logs temp webapps work
COPY --from=build --chown=app /app/target/quote.war webapps/ROOT.war
USER app
ENV LOGIN_REQUIRED=true DB_WAIT_SECONDS=30
CMD ["sh", "-c", "CATALINA_OPTS=\"-Dport.http=${PORT:-8080} -XX:MaxRAMPercentage=60\" exec catalina.sh run"]
