
# Stage 1: Build the Java application
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B clean package

# Stage 2: Run the application on Tomcat
FROM tomcat:10.1-jdk17-temurin

RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=build \
    /app/target/StudentRegistrationSystem.war \
    /usr/local/tomcat/webapps/StudentRegistrationSystem.war

EXPOSE 8080

# Use the port assigned by Render
CMD ["sh", "-c", "sed -i 's/port=\"8080\"/port=\"'${PORT:-8080}'\"/' /usr/local/tomcat/conf/server.xml && catalina.sh run"]
