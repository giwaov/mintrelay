set -euo pipefail
mkdir -p evidence
source android-env.sh
curl -fsSL --retry 3 https://github.com/solana-mobile/mobile-wallet-adapter/releases/download/v2.2.1/fakewallet-v1-debug.apk -o wallet.apk
echo 'd9f8a93536cf5828374807a87aedb4d70b982d6cf1083f1acba889c9bda00bf8  wallet.apk' | sha256sum -c -
sudo apt-get update -qq && sudo apt-get install -y -qq acl
sudo setfacl -m u:"$USER":rw /dev/kvm
img="system-images;android-35;google_apis;x86_64"
sdkmanager "platform-tools" "emulator" "$img" >/dev/null
echo no | avdmanager create avd -n test -k "$img" -d pixel_6
emulator -avd test -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader -cores 2 > /tmp/avd.log 2>&1 &
trap 'tail -20 /tmp/avd.log; adb logcat -b crash -d | tail -60; adb emu kill || true' EXIT
timeout 180 adb wait-for-device
for i in {1..120}; do if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then break; fi; sleep 2; done
adb shell input keyevent 82
adb shell settings put global heads_up_notifications_enabled 0
curl -fsS --max-time 50 https://mintrelay-giwaov.onrender.com/health >/dev/null &
adb shell settings put system show_touches 1
adb install wallet.apk
adb install MintRelay.apk
adb shell am start -W -n "com.giwaov.mintrelay/.MainActivity"
python3 -u smoke.py
node protect.mjs
