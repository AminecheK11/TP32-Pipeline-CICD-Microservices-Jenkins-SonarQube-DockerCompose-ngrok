FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/*.jar app.jar
USER 10001
ENTRYPOINT ["java","-Xmx256m","-XX:ActiveProcessorCount=2","-jar","app.jar"]
