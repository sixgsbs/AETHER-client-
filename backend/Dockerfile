FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/install/aether-social-server/ ./
ENV AETHER_HOST=0.0.0.0
ENV AETHER_PORT=8765
ENV AETHER_DATA_DIR=/data
VOLUME ["/data"]
EXPOSE 8765
CMD ["bin/aether-social-server"]
