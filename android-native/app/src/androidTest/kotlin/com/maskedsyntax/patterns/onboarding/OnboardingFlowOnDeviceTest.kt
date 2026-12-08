package com.maskedsyntax.patterns.onboarding

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maskedsyntax.patterns.PatternsApplication
import com.maskedsyntax.patterns.data.onboarding.OnboardingKeys
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen
import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import com.maskedsyntax.patterns.data.onboarding.QuestionId
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.onboarding.conversation.ConversationOnboarding
import com.maskedsyntax.patterns.ui.onboarding.conversation.OnboardingExit
import com.maskedsyntax.patterns.ui.theme.PatternsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The conversational onboarding on a device, in English, as a person taps through it. It
 * writes the app's own onboarding settings (cleared before each test), so on a personal
 * device back up the app's data first.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingFlowOnDeviceTest {
    @get:Rule val rule = createComposeRule()

    private val container = ApplicationProvider.getApplicationContext<PatternsApplication>().container
    private val strings = container.strings("en")
    private val exits = mutableListOf<OnboardingExit>()
    /** Bumped to throw the screen away and build it again, as after the app was closed. */
    private var generation by mutableIntStateOf(0)

    private fun ot(key: String) = strings.string("onboardingText", "key" to key)
    private fun option(key: String) = strings.string("onboardingOptionText", "key" to key)
    private fun question(key: String) = strings.string("onboardingQuestionText", "key" to key)
    private fun response(key: String) = strings.string("onboardingResponseText", "key" to key)

    @Before fun freshOnboarding() {
        container.flutterPreferences.edit {
            for (id in QuestionId.entries) remove(OnboardingKeys.profile(id))
            remove(OnboardingKeys.SCREEN)
            remove(OnboardingKeys.SKIPPED_PERSONALISATION)
            putBoolean(OnboardingKeys.COMPLETED, false)
        }
        rule.setContent {
            PatternsTheme {
                CompositionLocalProvider(LocalStrings provides strings) {
                    key(generation) { ConversationOnboarding(container) { exits += it } }
                }
            }
        }
    }

    /** Taps [text], scrolling to it first unless it sits in the pinned actions below the page. */
    private fun tap(text: String) {
        val node = rule.onNodeWithText(text)
        runCatching { node.performScrollTo() }
        node.performClick()
    }
    private fun continueOn() = tap(ot("continue"))
    private fun shows(text: String) = rule.onNodeWithText(text).assertExists()

    /** The Pro step appears only where Google Play is installed and Pro isn't owned. */
    private fun passThePaywall() {
        if (container.purchases.isAvailable && !container.proUnlocked) {
            tap(strings.string("onboardingPaywallText", "key" to "notNow"))
        }
    }

    @Test fun everyQuestionGetsItsResponseAndTheToolkitOpensATool() {
        tap(strings.string("getStartedAction"))
        shows(question("bringsYouTitle"))
        // Continue waits for an answer.
        rule.onNodeWithText(ot("continue")).assertIsNotEnabled()
        tap(option("bringsYou_erp")); continueOn()
        shows(response("brings_erpTitle")); continueOn()
        tap(option("erpFamiliarity_new")); continueOn()
        shows(response("erp_newTitle")); continueOn()
        tap(option("diagnosis_suspect")); continueOn()
        shows(response("diagnosis_suspectTitle")); continueOn()
        tap(option("themes_checking")); continueOn()
        shows(response("themes_someTitle")); continueOn()
        tap(option("values_people")); continueOn()
        shows(response("values_chosenTitle")); continueOn()
        shows(ot("whyHeadline")); continueOn()
        shows(ot("privacyHeadline")); continueOn()
        passThePaywall()
        shows(ot("toolkitHeadline"))

        assertEquals(listOf("erp"), container.healthProfile.answers()[QuestionId.BringsYou])
        assertEquals(listOf("people"), container.healthProfile.shownValues())

        tap(strings.string("recoveryToolTitle", "tool" to PatternsTool.GuidedErp.id))
        assertEquals(listOf<OnboardingExit>(OnboardingExit.Tool(PatternsTool.GuidedErp)), exits)
        assertTrue(container.onboarding.completed)
        assertNull(container.onboarding.screen)
    }

    @Test fun skippingTheQuestionsGoesToWhyAndTheStandardToolkit() {
        tap(strings.string("getStartedAction"))
        tap(ot("skipQuestions"))
        shows(ot("whyHeadline"))
        assertTrue(container.onboarding.skippedPersonalisation)
        continueOn(); continueOn()
        passThePaywall()
        shows(ot("toolkitStandardBody"))
        tap(ot("goToSpace"))
        assertEquals(listOf<OnboardingExit>(OnboardingExit.Home), exits)
        assertTrue(container.healthProfile.isEmpty)
    }

    @Test fun backKeepsTheAnswerAndAChangedAnswerChangesTheResponse() {
        tap(strings.string("getStartedAction"))
        tap(option("bringsYou_erp")); continueOn()
        shows(response("brings_erpTitle"))
        rule.onNodeWithContentDescription(strings.string("backAction")).performClick()
        shows(question("bringsYouTitle"))
        tap(option("bringsYou_exploring")); continueOn()
        shows(response("brings_exploringTitle"))
        rule.onNodeWithText(response("brings_erpTitle")).assertDoesNotExist()
    }

    @Test fun closingTheAppResumesAtTheSameScreenWithAnswersKept() {
        tap(strings.string("getStartedAction"))
        tap(option("bringsYou_track")); continueOn()
        continueOn()
        shows(question("erpFamiliarityTitle"))
        assertEquals(OnboardingScreen.Question(QuestionId.ErpFamiliarity), container.onboarding.screen)

        generation++
        rule.waitForIdle()
        shows(question("erpFamiliarityTitle"))
        rule.onNodeWithContentDescription(strings.string("backAction")).performClick()
        shows(response("brings_trackTitle"))
    }

    @Test fun immediateAccessLeavesTheConversation() {
        tap(ot("immediateAccess"))
        assertEquals(listOf<OnboardingExit>(OnboardingExit.ImmediateAccess), exits)
        // Not complete until something is chosen on the immediate-access screen.
        assertTrue(!container.onboarding.completed)
    }
}
