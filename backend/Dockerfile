FROM gradle:8.14.3-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle clean installDist --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/build/install/aether-social-server/ ./
ENV AETHER_HOST=0.0.0.0
ENV AETHER_PORT=8765
ENV AETHER_DATA_DIR=/data
VOLUME ["/data"]
EXPOSE 8765
CMD ["bin/aether-social-server"]
