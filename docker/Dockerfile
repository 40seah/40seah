FROM eclipse-temurin:21-jdk@sha256:a23dfdaf46f0fed2a5332565fe504fc02cfe0149ca68f6a58722ab96020cf68d
ENV ANDROID_HOME=/opt/android-sdk DEBIAN_FRONTEND=noninteractive \
    GRADLE_USER_HOME=/cache/gradle KONAN_DATA_DIR=/cache/konan ANDROID_AVD_HOME=/state/avd
ENV PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator
# Pinned SDK zips and their SHA-256 (Google's repository2-3.xml lists SHA-1). API 37 crash-loops under
# swiftshader, so the phone stays on 35; inside.sh installs its image into the shared volume on first use.
ENV CMDLINE_TOOLS_ZIP=commandlinetools-linux-11076708_latest.zip \
    CMDLINE_TOOLS_SHA256=2d2d50857e4eb553af5a6dc3ad507a17adf43d115264b1afc116f95c92e5e258 \
    EMULATOR_ZIP=emulator-linux_x64-16970787.zip \
    EMULATOR_SHA256=a4405349d8a9c52136ab7861e5331dc40e85574bd91cb8889a298a2ff4c52e26 \
    PLATFORM_TOOLS_ZIP=platform-tools_r37.0.3-linux.zip \
    PLATFORM_TOOLS_SHA256=214548146cadb2ca3508143d8a1d4be4c59de5bb837253e3ede89ed74cf450d1 \
    SYSTEM_IMAGE="system-images;android-35;google_apis;x86_64" \
    SYSTEM_IMAGE_ZIP=sys-img/google_apis/x86_64-35_r09.zip \
    SYSTEM_IMAGE_SHA256=c67b9ba0ff5bc0eb6d046871bfa228af14d4d47b02f0cdae94f048e511b7566e
# scrcpy, Xvfb, x11vnc, noVNC and websockify serve `view`; the libraries after them are what the emulator needs.
RUN apt-get update && apt-get install -y --no-install-recommends unzip curl git python3 ffmpeg shellcheck \
    scrcpy xvfb x11vnc novnc websockify \
    libpulse0 libgl1 libx11-6 libxcb1 libxdamage1 libnss3 libxcomposite1 libxcursor1 libxi6 libxext6 \
    libxfixes3 libxkbfile1 libxcb-cursor0 libxrender1 libxtst6 libdbus-1-3 libfontconfig1 libasound2t64 libdrm2 libgbm1 \
    && rm -rf /var/lib/apt/lists/*
COPY tools/fetch.sh /usr/local/bin/
RUN fetch.sh "$CMDLINE_TOOLS_ZIP" "$CMDLINE_TOOLS_SHA256" "$ANDROID_HOME/cmdline-tools" \
    && mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
# Platform 37.2 is compileSdk and build-tools 36.0.0 is what AGP picks, so the build downloads nothing.
RUN yes | sdkmanager --licenses >/dev/null \
    && sdkmanager "platforms;android-37.2" "build-tools;36.0.0" \
    && fetch.sh "$EMULATOR_ZIP" "$EMULATOR_SHA256" "$ANDROID_HOME" \
    && fetch.sh "$PLATFORM_TOOLS_ZIP" "$PLATFORM_TOOLS_SHA256" "$ANDROID_HOME"
# avdmanager refuses to create a phone until the emulator is a registered package, and its zip has no package.xml.
RUN set -- $(sed -n 's/^Pkg.Revision=//p' "$ANDROID_HOME/emulator/source.properties" | tr . ' ') \
    && echo '<?xml version="1.0"?><ns2:repository xmlns:ns2="http://schemas.android.com/repository/android/common/02"' \
      'xmlns:ns5="http://schemas.android.com/repository/android/generic/02" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">' \
      '<localPackage path="emulator"><type-details xsi:type="ns5:genericDetailsType"/>' \
      "<revision><major>$1</major><minor>$2</minor><micro>$3</micro></revision>" \
      '<display-name>Android Emulator</display-name></localPackage></ns2:repository>' >"$ANDROID_HOME/emulator/package.xml"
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
