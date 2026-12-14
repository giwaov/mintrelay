set -euo pipefail
if [ -f proxy.test.mjs ]; then node --test proxy.test.mjs; fi
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" >/dev/null
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest --console plain
cp app/build/outputs/apk/debug/app-debug.apk MintRelay.apk
sha256sum MintRelay.apk > MintRelay.sha256
