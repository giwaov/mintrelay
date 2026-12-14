# Reproduce the screen checks

The README shows the Android 15 emulator run linked below. The separate, local screen tests use the app's Compose UI running in Robolectric 4.18.1 with native graphics, API 35 and a 412 × 892 dp viewport. The market screen can show a saved quote while the service wakes up. An updated quote will change the numbers. The one-letter substitution is a deliberate local test.

## Wallet check on Android 15

[Run 49290745082](https://github.com/giwaov/mintrelay/actions/runs/49290745082) checked the public APK checksum and installed Preview 2 plus Solana Mobile’s Fake Wallet v2.2.1 on an empty AOSP emulator. Fake Wallet verified the app identity, authorized the Devnet session and approved a message. MintRelay displayed the verified card. The comparison highlighted a deliberate change from uppercase T to lowercase a at position 16.

To repeat the flow, use the Android workflow in this repo or follow the one-character test in the README on an isolated test device. No transfer or hardware attestation is involved. The QR was also decoded from the test screenshot and its Ed25519 signature checked independently. A one-character edit invalidated it. Camera focus and physical Seeker hardware are outside this check.

## Optional local setup

In a disposable clone, copy [ScreenTest.kt](ScreenTest.kt) into `app/src/test/java/com/giwaov/mintrelay/`. In `app/build.gradle.kts`, add the following inside the existing `android` block.

```kotlin
testOptions {
    unitTests.isIncludeAndroidResources = true
    unitTests.all {
        it.maxHeapSize = "1600m"
        it.systemProperty("shots", rootProject.file("shots").absolutePath)
        it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    }
}
```

Add these lines to the existing dependencies block.

```kotlin
testImplementation("org.robolectric:robolectric:4.18.1")
testImplementation("androidx.test:core:1.7.0")
testImplementation(platform(libs.androidx.compose.bom))
testImplementation(libs.androidx.compose.ui.test.junit4)
```

Run `./gradlew :app:testDebugUnitTest --tests "*ScreenTest*"` from the project root. The first run downloads Android framework files. See the generated PNG files under `shots/`. The test uses the public fixture in `docs/example.txt` and never needs signing credentials.
