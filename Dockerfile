# syntax=docker/dockerfile:1
# Builds the war with JDK 17 (same as CI) and deploys it as the root application of Tomcat 10.1.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn --batch-mode -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn --batch-mode -q -DskipTests package

FROM tomcat:10.1-jdk17-temurin
# Remove the sample applications shipped with the image.
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/target/logsentinel.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
