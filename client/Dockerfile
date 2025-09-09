FROM maven:3.8.6-openjdk-21

WORKDIR /app
COPY pom.xml .
COPY src/ ./src/

RUN mvn clean package

ENV DISPLAY=$DISPLAY
VOLUME /tmp/.X11-unix:/tmp/.X11-unix

ENTRYPOINT ["java", "-jar", "target/client-1.0-SNAPSHOT.jar"]
