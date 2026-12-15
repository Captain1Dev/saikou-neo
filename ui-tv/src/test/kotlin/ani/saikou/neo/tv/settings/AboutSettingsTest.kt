package ani.saikou.neo.tv.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import ani.saikou.neo.shared.legal.LegalDocument
import ani.saikou.neo.shared.settings.Settings
import ani.saikou.neo.tv.theme.NeoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w960dp-h540dp-land-television-xhdpi")
class AboutSettingsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val asked = mutableListOf<LegalDocument>()

    private fun show(read: (LegalDocument) -> String? = { "# Its title\n\nThe first paragraph,\nwrapped by hand." }) =
        compose.setContent {
            NeoTheme {
                SettingsScreen(
                    Settings(),
                    onChoose = { _, _ -> },
                    start = SettingsCategory.ABOUT,
                    about =
                        About("0.9.1 Beta") {
                            asked += it
                            read(it)
                        },
                )
            }
        }

    // The reader reads its document off the main thread, so its text shows a little after it opens.
    private fun waitForText(text: String) =
        compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun press(vararg keys: Key) {
        keys.forEach { key ->
            compose.onRoot().performKeyInput { pressKey(key) }
            compose.waitForIdle()
        }
    }

    @Test
    fun showsTheVersionAndEachDocument() {
        show()
        compose.onNodeWithText("0.9.1 Beta").assertExists()
        LegalDocument.entries.forEach { compose.onNodeWithTag(aboutDocumentTag(it)).assertExists() }
    }

    @Test
    fun rightGoesToTheVersion() {
        show()
        compose.waitForIdle()
        press(Key.DirectionRight)
        compose.onNodeWithTag(ABOUT_VERSION_TAG).assertIsFocused()
    }

    @Test
    fun aDocumentOpensWithItsOwnTitleShownOnce() {
        show()
        compose.waitForIdle()
        // Version, Source code, then Privacy policy.
        press(Key.DirectionRight, Key.DirectionDown, Key.DirectionDown)
        compose.onNodeWithTag(aboutDocumentTag(LegalDocument.PRIVACY)).assertIsFocused()
        press(Key.DirectionCenter)

        compose.onNodeWithTag(ABOUT_READER_TAG).assertIsFocused()
        assertEquals(listOf(LegalDocument.PRIVACY), asked)
        waitForText("The first paragraph, wrapped by hand.")
        compose.onNodeWithText("Privacy policy").assertExists()
        compose.onNodeWithText("Its title").assertDoesNotExist()
    }

    @Test
    fun backGoesBackToTheDocumentsRow() {
        show()
        compose.waitForIdle()
        press(Key.DirectionRight, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        press(Key.DirectionCenter)
        compose.onNodeWithTag(ABOUT_READER_TAG).assertIsFocused()

        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()

        compose.onNodeWithTag(ABOUT_READER_TAG).assertDoesNotExist()
        compose.onNodeWithTag(aboutDocumentTag(LegalDocument.DISCLAIMER)).assertIsFocused()
    }

    @Test
    fun aDocumentThatCantBeReadSaysSo() {
        show { null }
        compose.waitForIdle()
        press(Key.DirectionRight, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        press(Key.DirectionCenter)

        assertEquals(listOf(LegalDocument.NOTICES), asked)
        waitForText("This document couldn’t be opened. It’s also in the app’s GitHub repository.")
    }
}
