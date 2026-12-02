FROM eclipse-temurin:25.0.5.1_2-jre-alpine-3.24

RUN addgroup -S -g 10001 smartdesk \
    && adduser -S -u 10001 -G smartdesk -H smartdesk

WORKDIR /app
COPY --chown=10001:10001 target/smartdesk-0.0.1-SNAPSHOT.jar /app/app.jar

USER 10001:10001
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]

