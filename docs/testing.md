# Reproduce the screen checks

The screenshots in the README come from the app's Compose UI running in Robolectric 4.18.1 with native graphics, API 35 and a 412 × 892 dp viewport. The market screen can show a saved quote while the service wakes up. An updated quote will change the numbers. The one-letter substitution is a deliberate local test.

The screenshots do not demonstrate an external wallet approval. Use the separate emulator workflow or an isolated Android test device for that step.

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
