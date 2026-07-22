# syntax=docker/dockerfile:1

# ---- Build stage: compile + test + package the WAR on JDK 11 ----
FROM maven:3.9-amazoncorretto-11 AS build
WORKDIR /build

# Warm the dependency cache on its own layer so source-only changes don't refetch.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B clean package
# Produces target/sigma-event-router.war (finalName in pom.xml).

# ---- Runtime stage: external Tomcat 9 (Servlet 4.0 / javax) on JDK 11 ----
FROM tomcat:9.0.86-jdk11-corretto-al2

# Deploy as ROOT so the app serves at "/" (endpoints are absolute, e.g. /api/v1/events).
RUN rm -rf "$CATALINA_HOME/webapps/ROOT"
COPY --from=build /build/target/sigma-event-router.war "$CATALINA_HOME/webapps/ROOT.war"

# HUD SDK Java agent. Copied straight from the build context (not the Maven build) since it is a
# prebuilt jar, and attached to the Tomcat JVM via CATALINA_OPTS — catalina.sh applies CATALINA_OPTS
# to the server JVM only (not to shutdown/other tooling), which is the right scope for an agent.
# Any HUD_* configuration is supplied at runtime via env vars.
COPY hud-sdk.jar /opt/hud/hud-sdk.jar
ENV CATALINA_OPTS="-javaagent:/opt/hud/hud-sdk.jar"

# Backing services are supplied at runtime via env (see README): KAFKA_BOOTSTRAP_SERVERS,
# REDIS_HOST/REDIS_PORT, MYSQL_URL/MYSQL_USER/MYSQL_PASSWORD, ROUTE_ORDERS_URL, ROUTE_USERS_URL.
EXPOSE 8080
CMD ["catalina.sh", "run"]
