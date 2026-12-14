package com.giwaov.mintrelay
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w412dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    fun shoot(name:String) {
        ui.waitForIdle()
        val b=ui.onRoot().captureToImage().asAndroidBitmap()
        File(System.getProperty("shots"),name+".png").apply {
            parentFile?.mkdirs()
            outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    @Test fun receive() {
        val sample=File(System.getProperty("shots"),"../docs/example.txt").readText()
        val input=ui.onNode(hasSetTextAction())
        input.performTextReplacement(sample.replace("494859","494858"))
        ui.onNodeWithText("Check address").performScrollTo().performClick()
        ui.onNodeWithText("Card rejected.",substring=true).assertExists()
        input.performTextReplacement(sample)
        ui.onNodeWithText("Check address").performScrollTo().performClick()
        ui.onNodeWithText("Signed mint").assertExists()
        ui.onNodeWithText("Share signed card").assertExists()
        ui.onNodeWithText("SIGNATURE VERIFIED",substring=true).assertExists()
        shoot("verified")
    }
    @Test fun comparison() {
        ui.onNodeWithText("Scan a QR code").assertIsDisplayed()
        shoot("home")
        ui.onNodeWithText("Seeker",substring=true).performClick()
        ui.waitUntil(15000) { ui.onAllNodesWithText("SKR").fetchSemanticsNodes().isNotEmpty() }
        shoot("market")
        ui.onNodeWithText("Compare addresses").performScrollTo().performClick()
        ui.onNodeWithText("Try a one-letter change").performScrollTo().performClick()
        ui.onNodeWithText("Different mint").assertIsDisplayed()
        shoot("mismatch")
    }
}