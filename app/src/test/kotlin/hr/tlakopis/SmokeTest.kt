package hr.tlakopis

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Osnovni tok: prazan početni ekran → unos mjerenja → mjerenje je na popisu → mjesečni pregled i postavke se otvaraju. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun field(label: String) = rule.onNode(hasSetTextAction() and hasText(label))

    @Test fun addReadingAndBrowse() {
        rule.onNodeWithText("Još nema mjerenja", substring = true).assertIsDisplayed()

        rule.onNodeWithText("+  Novo mjerenje").performClick()
        field("Sistolički").performTextInput("128")
        field("Dijastolički").performTextInput("84")
        field("Puls (nije obavezno)").performTextInput("66")
        rule.onNodeWithText("Spremi").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("128/84").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Normalan")[0].assertExists()

        rule.onNodeWithText("Mjesec").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Prosjek mjeseca").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Natrag").performClick()

        rule.onNodeWithText("Postavke").performClick()
        rule.onNodeWithText("Američke (AHA)").performClick()
        rule.onNodeWithText("Natrag").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Visoki tlak (1. st.)").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun invalidReadingShowsError() {
        rule.onNodeWithText("+  Novo mjerenje").performClick()
        field("Sistolički").performTextInput("1")
        field("Dijastolički").performTextInput("1")
        rule.onNodeWithText("Spremi").performScrollTo().performClick()
        rule.onNodeWithText("Sistolički mora biti", substring = true).assertExists()
    }
}
