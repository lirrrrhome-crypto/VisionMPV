# Stage 1: Build standalone JVM worker uber-jar
FROM gradle:8.14-jdk17 AS jvm-builder
WORKDIR /build
COPY jvm-worker/ /build/
RUN gradle fatJar --no-daemon

# Stage 2: 3-in-1 runtime image (Node 22 + Temurin JRE 17 + Python 3)
FROM eclipse-temurin:17-jre-jammy AS runtime

RUN apt-get update && apt-get install -y --no-install-recommends \
      ca-certificates curl gnupg python3 python3-pip \
    && mkdir -p /etc/apt/keyrings \
    && curl -fsSL https://deb.nodesource.com/gpgkey/nodesource-repo.gpg.key \
       | gpg --dearmor -o /etc/apt/keyrings/nodesource.gpg \
    && echo "deb [signed-by=/etc/apt/keyrings/nodesource.gpg] https://deb.nodesource.com/node_22.x nodistro main" \
       > /etc/apt/sources.list.d/nodesource.list \
    && apt-get update && apt-get install -y --no-install-recommends nodejs \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY package.json ./
RUN npm install --omit=dev --no-audit --no-fund

COPY python-worker/requirements.txt ./python-worker/requirements.txt
RUN pip3 install --no-cache-dir -r ./python-worker/requirements.txt

COPY gateway/ ./gateway/
COPY python-worker/ ./python-worker/
COPY --from=jvm-builder /build/build/libs/vision-jvm-worker.jar ./jvm-worker/build/libs/vision-jvm-worker.jar

RUN useradd -m -u 10001 companion \
    && mkdir -p /app/data /app/cache \
    && chown -R companion:companion /app/data /app/cache

USER companion

ENV VISION_COMPANION_PORT=17900 \
    VISION_COMPANION_LAN_SHARE=1 \
    VISION_COMPANION_DATA_DIR=/app/data \
    VISION_COMPANION_CACHE_DIR=/app/cache

EXPOSE 17900
VOLUME ["/app/data", "/app/cache"]

CMD ["node", "./gateway/src/index.mjs"]
