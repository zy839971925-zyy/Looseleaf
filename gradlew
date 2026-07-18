#!/bin/sh

# Gradle wrapper script - uses embedded gradle-wrapper.jar

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
JAVACMD="java"

# Find Java
if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
elif [ -x "/c/Program Files/Amazon Corretto/jdk21.0.11_10/bin/java" ]; then
    JAVACMD="/c/Program Files/Amazon Corretto/jdk21.0.11_10/bin/java"
fi

GRADLE_WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$GRADLE_WRAPPER_JAR" ]; then
    echo "ERROR: gradle-wrapper.jar not found at $GRADLE_WRAPPER_JAR"
    echo "Please download it from:"
    echo "https://github.com/gradle/gradle/raw/v8.9.0/gradle/wrapper/gradle-wrapper.jar"
    exit 1
fi

exec "$JAVACMD" -Xmx64m -Xms64m \
    -Dorg.gradle.appname=gradlew \
    -classpath "$GRADLE_WRAPPER_JAR" \
    org.gradle.wrapper.GradleWrapperMain "$@"
