#!/bin/bash
# CI/CD Build Script for Looseleaf
# Usage: ./scripts/ci-build.sh
set -e

echo "=========================================="
echo "Looseleaf CI/CD Build"
echo "=========================================="

# Stop any running Gradle daemons
./gradlew --stop

# Clean and build
./gradlew clean assembleDebug

# Find APK
APK=$(find app/build/outputs/apk/debug -name "*.apk" | head -1)
if [ -f "$APK" ]; then
    SIZE=$(du -h "$APK" | cut -f1)
    echo ""
    echo "Build successful!"
    echo "APK: $APK ($SIZE)"
else
    echo "ERROR: APK not found!"
    exit 1
fi

# Version info
VERSION=$(grep 'versionName' app/build.gradle | sed 's/.*"\(.*\)".*/\1/')
VERSION_CODE=$(grep 'versionCode' app/build.gradle | sed 's/.*\([0-9]*\).*/\1/')
echo "Version: $VERSION (code: $VERSION_CODE)"

# Line count
KOTLIN_LINES=$(find app/src/main/java -name "*.kt" -exec wc -l {} + | tail -1 | awk '{print $1}')
XML_LINES=$(find app/src/main/res -name "*.xml" -exec wc -l {} + | tail -1 | awk '{print $1}')
TOTAL=$((KOTLIN_LINES + XML_LINES))
echo "Kotlin lines: $KOTLIN_LINES"
echo "XML lines: $XML_LINES"
echo "Total lines: $TOTAL"
echo "=========================================="
