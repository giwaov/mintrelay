set -euo pipefail
node --test proxy.test.mjs
# Exercise the exact published binary until app module inputs change.
git fetch --no-tags --depth=1 https://github.com/giwaov/mintrelay.git refs/tags/v1.0.0-preview.2
if git diff --quiet FETCH_HEAD HEAD -- app gradle gradlew gradle.properties build.gradle.kts settings.gradle.kts; then
    curl -fsSL --retry 3 https://github.com/giwaov/mintrelay/releases/download/v1.0.0-preview.2/MintRelay.apk -o MintRelay.apk
    echo '178a80f7b866127cc9d2c5e5adaa96a37b2a1c96d2da2939eeecf467ce61e827  MintRelay.apk' | sha256sum -c -
    touch .testing-preview
    exit 0
fi
source android-env.sh
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" >/dev/null
bash gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest --console plain
cp app/build/outputs/apk/debug/app-debug.apk MintRelay.apk
sha256sum MintRelay.apk > MintRelay.sha256
