
# Stage 1: Build WAR
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests clean package

# Stage 2: Tomcat
FROM tomcat:10.1-jdk21-temurin

# Disable Tomcat shutdown port 8005
RUN sed -i 's/port="8005"/port="-1"/' \
    /usr/local/tomcat/conf/server.xml

# Remove default applications
RUN rm -rf /usr/local/tomcat/webapps/*

# Deploy Ducky Court
COPY --from=build /app/target/badminton-booking.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
