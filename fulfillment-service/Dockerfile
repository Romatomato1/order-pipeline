FROM gradle:9.6.1-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle :fulfillment-service:bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/fulfillment-service/build/libs/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
