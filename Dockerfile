
# Build stage
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

# Runtime stage
FROM tomcat:10.1-jdk17-temurin

# Disable Tomcat shutdown listener
RUN sed -i 's/port="8005"/port="-1"/' \
    /usr/local/tomcat/conf/server.xml

# Remove default applications
RUN rm -rf /usr/local/tomcat/webapps/*

# Deploy student application
COPY --from=build \
    /app/target/StudentRegistrationSystem.war \
    /usr/local/tomcat/webapps/StudentRegistrationSystem.war

EXPOSE 10000

# Configure Tomcat to listen on Render's port
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-10000}\\\"/\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
