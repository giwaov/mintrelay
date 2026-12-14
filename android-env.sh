export ANDROID_HOME="${ANDROID_HOME:-$RUNNER_TEMP/android}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
if ! command -v sdkmanager >/dev/null; then
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  curl -fsSL --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip -o tools.zip
  echo '004febf4fc1c08a429c3a8bb9811ce5b48c69652  tools.zip' | sha1sum -c -
  unzip -q tools.zip -d "$RUNNER_TEMP/cli"
  mv "$RUNNER_TEMP/cli/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
fi
