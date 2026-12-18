#!/bin/sh
# Загрузчик Gradle для PyMaster. Версия и адрес берутся из gradle/wrapper/gradle-wrapper.properties.
# Дистрибутив скачивается один раз в ~/.gradle/wrapper/dists и потом переиспользуется.
set -eu
APP_HOME=$(cd "$(dirname "$0")" && pwd -P)
URL=$(sed -n 's/^distributionUrl=//p' "$APP_HOME/gradle/wrapper/gradle-wrapper.properties" | sed 's/\\:/:/g')
ZIP_NAME=$(basename "$URL")
DIST_NAME=$(basename "$ZIP_NAME" -bin.zip)
DIST_ROOT="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/$DIST_NAME"
GRADLE_BIN="$DIST_ROOT/$DIST_NAME/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
    mkdir -p "$DIST_ROOT"
    echo "Скачиваю $DIST_NAME (один раз)..." >&2
    curl -fL --retry 3 -o "$DIST_ROOT/$ZIP_NAME" "$URL"
    unzip -q -o "$DIST_ROOT/$ZIP_NAME" -d "$DIST_ROOT"
    chmod +x "$GRADLE_BIN"
fi
exec "$GRADLE_BIN" "$@"
