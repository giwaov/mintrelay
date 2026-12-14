set -euo pipefail
node --test proxy.test.mjs
# Exercise the exact published binary until app module inputs change.
git fetch --no-tags --depth=1 https://github.com/giwaov/mintrelay.git refs/tags/v1.0.0-preview.1
if git diff --quiet FETCH_HEAD HEAD -- app gradle gradlew gradle.properties build.gradle.kts settings.gradle.kts; then
    curl -fsSL --retry 3 https://github.com/giwaov/mintrelay/releases/download/v1.0.0-preview.1/MintRelay.apk -o MintRelay.apk
    echo 'be80cabab47f65b6b275591e5d0be3cc8cdda9919977399f9fa05ec308ca6728  MintRelay.apk' | sha256sum -c -
    touch .testing-preview
    exit 0
fi
source android-env.sh
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" >/dev/null
bash gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest --console plain
cp app/build/outputs/apk/debug/app-debug.apk MintRelay.apk
sha256sum MintRelay.apk > MintRelay.sha256
