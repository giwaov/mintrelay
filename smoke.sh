set -euo pipefail
mkdir -p evidence
source android-env.sh
curl -fsSL --retry 3 https://github.com/solana-mobile/mobile-wallet-adapter/releases/download/v2.2.1/fakewallet-v1-debug.apk -o wallet.apk
echo 'd9f8a93536cf5828374807a87aedb4d70b982d6cf1083f1acba889c9bda00bf8  wallet.apk' | sha256sum -c -
if ! command -v setfacl >/dev/null; then sudo apt-get update -qq && sudo apt-get install -y -qq acl; fi
sudo setfacl -m u:"$USER":rw /dev/kvm
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
img="system-images;android-35;default;x86_64"
sdkmanager "platform-tools" "emulator" "$img" >/dev/null
avdmanager create avd -f -n test -p "$ANDROID_AVD_HOME/test.avd" -k "$img" -d pixel_6 <<< no
test -f "$ANDROID_AVD_HOME/test.avd/config.ini"
printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-35\n' "$ANDROID_AVD_HOME/test.avd" > "$ANDROID_AVD_HOME/test.ini"
emulator -list-avds
adb start-server
emulator -avd test -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader -cores 2 > /tmp/avd.log 2>&1 &
pid=$!
trap 'tail -20 /tmp/avd.log; timeout 5 adb logcat -b crash -d | tail -60 || true; timeout 5 adb emu kill || true' EXIT
sleep 4
kill -0 "$pid"
timeout 100 adb wait-for-device
for i in {1..120}; do if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then break; fi; sleep 2; done
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5
# Let the fresh AOSP image settle before recording.
sleep 8
adb shell settings put global heads_up_notifications_enabled 0
curl -fsS --max-time 50 https://mintrelay-giwaov.onrender.com/health >/dev/null &
adb shell settings put system show_touches 1
adb install wallet.apk
adb install MintRelay.apk
adb shell am start -W -n "com.giwaov.mintrelay/.MainActivity"
python3 -u smoke.py
node protect.mjs
