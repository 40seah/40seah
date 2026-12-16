FROM eclipse-temurin:21-jdk@sha256:a23dfdaf46f0fed2a5332565fe504fc02cfe0149ca68f6a58722ab96020cf68d
ENV ANDROID_HOME=/opt/android-sdk DEBIAN_FRONTEND=noninteractive \
    GRADLE_USER_HOME=/cache/gradle KONAN_DATA_DIR=/cache/konan ANDROID_AVD_HOME=/state/avd
ENV PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator
# The libraries after python3 are what the Android emulator needs to start.
RUN apt-get update && apt-get install -y --no-install-recommends unzip curl git python3 ffmpeg shellcheck \
    libpulse0 libgl1 libx11-6 libxcb1 libxdamage1 libnss3 libxcomposite1 libxcursor1 libxi6 libxext6 \
    libxfixes3 libxkbfile1 libxcb-cursor0 libxrender1 libxtst6 libdbus-1-3 libfontconfig1 libasound2t64 libdrm2 libgbm1 \
    && rm -rf /var/lib/apt/lists/*
RUN mkdir -p $ANDROID_HOME/cmdline-tools && cd /tmp \
    && curl -fsSL -o ct.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip \
    && unzip -q ct.zip && mv cmdline-tools $ANDROID_HOME/cmdline-tools/latest && rm ct.zip
# Platform 37.2 is compileSdk and build-tools 36.0.0 is what AGP picks, so the build downloads nothing.
RUN yes | sdkmanager --licenses >/dev/null \
    && sdkmanager "platform-tools" "emulator" "platforms;android-37.2" "build-tools;36.0.0"
ARG HOST_UID=1000
ARG HOST_GID=1000
# The base image's ubuntu user takes the host's IDs, so files written into the repo belong to the host user.
RUN if [ "$HOST_GID" != "$(id -g ubuntu)" ]; then groupmod -g "$HOST_GID" ubuntu; fi \
    && if [ "$HOST_UID" != "$(id -u ubuntu)" ]; then usermod -u "$HOST_UID" -g "$HOST_GID" ubuntu; fi \
    && usermod -d /state/home ubuntu \
    && mkdir -p /cache /state/home /state/avd $ANDROID_HOME/system-images \
    && chown -R ubuntu:ubuntu /cache /state $ANDROID_HOME
ARG IMAGE_STAMP
LABEL fortyseah.image-key=$IMAGE_STAMP
USER ubuntu
