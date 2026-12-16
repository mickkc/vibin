# Stage 1: Cache Gradle dependencies
FROM gradle:jdk-21-and-24-corretto AS cache
RUN mkdir -p /home/gradle/cache_home
ENV GRADLE_USER_HOME /home/gradle/cache_home
COPY backend/build.gradle.* backend/gradle.properties /home/gradle/app/
COPY backend/gradle/ /home/gradle/app/gradle/
WORKDIR /home/gradle/app
RUN gradle clean build -i --stacktrace

# Stage 2: Build Application
FROM gradle:jdk-21-and-24-corretto AS build
COPY --from=cache /home/gradle/cache_home /home/gradle/.gradle
COPY backend/ /usr/src/app/
WORKDIR /usr/src/app
COPY --chown=gradle:gradle backend/ /home/gradle/src
WORKDIR /home/gradle/src
# Build the fat JAR, Gradle also supports shadow
# and boot JAR by default.
RUN gradle buildFatJar --no-daemon

# Stage 3: Build Frontend
FROM kwop/flutter:3.47.9 AS frontend

ARG VIBIN_TAG=0.1.0

# Install git
RUN apt-get update && apt-get install -y --no-install-recommends git && rm -rf /var/lib/apt/lists/*

# Clone the vibin-app repository
WORKDIR /tmp/app/
RUN git clone --depth 1 --branch ${VIBIN_TAG} https://codeberg.org/mickkc/vibin-app.git .

# Set up Flutter environment
RUN flutter config --no-analytics --enable-web
RUN flutter pub get

# Build the web application
RUN dart run build_runner build --delete-conflicting-outputs
RUN flutter build web --release --no-web-resources-cdn --dart-define=VIBIN_EMBEDDED_MODE=true --base-href "/web/"

# Stage 4: Create the Runtime Image
FROM alpine:latest AS runtime

ARG INSTALL_CHROMIUM=true

# Set environment variables for Selenium
ENV CHROME_BINARY_PATH=/usr/bin/chromium
ENV CHROMEDRIVER=/usr/bin/chromedriver

ENV LANG=C.UTF-8
ENV LC_ALL=C.UTF-8

RUN apk add --no-cache \
    openjdk21-jre \
    ffmpeg

RUN if [ "$INSTALL_CHROMIUM" = "true" ]; then apk add --no-cache chromium chromium-chromedriver; fi

RUN mkdir /app

# Copy the backend jar and static frontend files
COPY --from=build /home/gradle/src/build/libs/vibin-all.jar /app/backend.jar
COPY --from=frontend /tmp/app/build/web/ /app/frontend/

ENV FRONTEND_DIR="/app/frontend"

EXPOSE 8080

ENTRYPOINT ["java","-jar","/app/backend.jar"]
