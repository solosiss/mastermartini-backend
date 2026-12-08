# Un solo Dockerfile para los cuatro servicios: docker compose pasa SERVICE=usuarios-service|catalogo-service|pedidos-service|videos-service
FROM eclipse-temurin:17-jdk-jammy AS build
ARG SERVICE
WORKDIR /app
COPY . .
RUN ./gradlew :${SERVICE}:bootJar --no-daemon -x test

FROM eclipse-temurin:17-jre-jammy
ARG SERVICE
RUN useradd --system --no-create-home app && mkdir -p /data/videos && chown app /data/videos
COPY --from=build /app/${SERVICE}/build/libs/*.jar /app/app.jar
USER app
ENTRYPOINT ["java", "-Xmx256m", "-jar", "/app/app.jar"]
