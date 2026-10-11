# Runtime image only: the jar is built on the development machine (./mvnw package) and copied in by deploy-minipc.sh,
# so minipc never compiles. Java 25 matches the project's release level.
FROM eclipse-temurin:25-jre

WORKDIR /app
COPY dziennik.jar /app/dziennik.jar

EXPOSE 8080
# A small heap is plenty for the data set; minipc has little to spare
ENTRYPOINT ["java", "-Xmx384m", "-XX:+UseSerialGC", "-jar", "/app/dziennik.jar"]
