# syntax=docker/dockerfile:1

ARG NODE_VERSION=26-trixie-slim
ARG JAVA_VERSION=25

# ---- client build ----
FROM node:${NODE_VERSION} AS client-build
ARG APP_ENV=prod
ENV APP_ENV=${APP_ENV}
WORKDIR /app/client
COPY client/package.json client/package-lock.json ./
RUN npm ci
COPY version.json /app/version.json
COPY client/ ./
RUN if [ "$APP_ENV" = "stage" ]; then npm run build:stage; else npm run build; fi

# ---- server build ----
FROM eclipse-temurin:${JAVA_VERSION}-jdk AS server-build
WORKDIR /app/server
COPY version.json /app/version.json
COPY server/gradlew server/build.gradle server/settings.gradle server/gradle.properties ./
COPY server/gradle ./gradle
COPY server/src/main ./src/main
RUN --mount=type=cache,target=/root/.gradle sh ./gradlew bootJar --no-daemon --console=plain

# ---- runtime ----
FROM eclipse-temurin:${JAVA_VERSION}-jre AS runtime
ENV SPRING_PROFILES_ACTIVE=prod
WORKDIR /app/server

COPY --from=server-build /app/server/build/libs/app.jar ./app.jar
COPY --from=client-build /app/client/dist ../client/dist

RUN groupadd --system app && useradd --system --gid app --home /app app \
  && chown -R app:app /app

# Env vars required at runtime (see .env.example / docker-compose.yml):
#   DATABASE_URL, JWT_SECRET, REFRESH_SECRET
# Optional: PORT (default 5000), LOG_LEVEL (default info)
# APP_ENV (stage|prod) is a build-time arg baked into the client bundle — pass
# --build-arg APP_ENV=stage (or set it in the shell before `docker compose build`) to
# label a stage deployment; it has no effect at container runtime.
ENV PORT=5000

USER app
EXPOSE 5000

CMD ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
