package com.maskedsyntax.patterns.data.onboarding

import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Paywall
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Privacy
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Question
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Response
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Toolkit
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Welcome
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen.Why
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingModelTest {
    private fun path(answers: OnboardingAnswers = emptyMap(), skipped: Boolean = false, paywall: Boolean = true) =
        OnboardingPath(answers, skipped, paywall)

    @Test fun everyOptionOfEveryQuestionHasAResponse() {
        for (q in OnboardingQuestions.all) for (option in q.options) {
            val response = OnboardingQuestions.responseFor(q.id, listOf(option))
            assertNotNull("${q.id} / $option", response)
        }
    }

    @Test fun unansweredQuestionsHaveNoResponse() {
        for (q in OnboardingQuestions.all) {
            assertNull(OnboardingQuestions.responseFor(q.id, null))
            assertNull(OnboardingQuestions.responseFor(q.id, emptyList()))
            assertNull(OnboardingQuestions.responseFor(q.id, listOf("not-an-option")))
        }
    }

    @Test fun responsesDependOnTheAnswer() {
        fun key(id: QuestionId, vararg a: String) = OnboardingQuestions.responseFor(id, a.toList())!!.key
        assertEquals("brings_compulsions", key(QuestionId.BringsYou, "compulsions"))
        assertEquals("brings_exploring", key(QuestionId.BringsYou, "exploring"))
        assertEquals("erp_practise", key(QuestionId.ErpFamiliarity, "practise"))
        assertEquals("diagnosis_suspect", key(QuestionId.Diagnosis, "suspect"))
        assertEquals("themes_some", key(QuestionId.Themes, "checking", "harm"))
        assertEquals("themes_unsure", key(QuestionId.Themes, "unsure"))
        assertEquals("themes_private", key(QuestionId.Themes, "private"))
        assertEquals("values_chosen", key(QuestionId.Values, "people"))
        assertEquals("values_skipped", key(QuestionId.Values, "skip"))
        assertEquals("interests_one", key(QuestionId.Interests, "journaling"))
        assertEquals("interests_many", key(QuestionId.Interests, "journaling", "uncertainty"))
    }

    @Test fun proToolsAreLabelledInPreviews() {
        val erp = OnboardingQuestions.responseFor(QuestionId.ErpFamiliarity, listOf("practise"))!!
        assertTrue(erp.previews.all { it.tool.pro })
        val compulsions = OnboardingQuestions.responseFor(QuestionId.BringsYou, listOf("compulsions"))!!
        assertFalse(compulsions.previews.single().tool.pro)
    }

    @Test fun interestsResponseEchoesUpToThreeToolsAndPreviewsTheFirstProOne() {
        val r = OnboardingQuestions.responseFor(QuestionId.Interests, listOf("journaling", "tracking", "programs"))!!
        assertEquals(listOf(PatternsTool.Journal, PatternsTool.ReflectionJournal, PatternsTool.OcdTracker), r.tools)
        assertEquals(listOf(ToolPreview.ReflectionJournal), r.previews)
        assertEquals(OnboardingPose.Journal, r.pose)
    }

    @Test fun exclusiveOptionsReplaceAndAreReplaced() {
        val themes = OnboardingQuestions.themes
        var s = themes.toggle(emptyList(), "checking")
        s = themes.toggle(s, "harm")
        assertEquals(listOf("checking", "harm"), s)
        s = themes.toggle(s, "unsure")
        assertEquals(listOf("unsure"), s)
        s = themes.toggle(s, "private")
        assertEquals(listOf("private"), s)
        s = themes.toggle(s, "checking")
        assertEquals(listOf("checking"), s)
        s = themes.toggle(s, "checking")
        assertEquals(emptyList<String>(), s)
    }

    @Test fun singleChoiceReplaces() {
        val q = OnboardingQuestions.bringsYou
        assertEquals(listOf("erp"), q.toggle(listOf("compulsions"), "erp"))
    }

    @Test fun fullPathHasResponsesOnlyForAnsweredQuestions() {
        val p = path(mapOf(QuestionId.BringsYou to listOf("erp"), QuestionId.Values to listOf("skip")))
        assertEquals(
            listOf(
                Welcome,
                Question(QuestionId.BringsYou), Response(QuestionId.BringsYou),
                Question(QuestionId.ErpFamiliarity),
                Question(QuestionId.Diagnosis),
                Question(QuestionId.Themes),
                Question(QuestionId.Values), Response(QuestionId.Values),
                Question(QuestionId.Interests),
                Why, Privacy, Paywall, Toolkit,
            ),
            p.screens,
        )
    }

    @Test fun stepsCountLogicalStepsNotScreens() {
        val p = path(mapOf(QuestionId.BringsYou to listOf("erp")))
        assertEquals(1, p.stepOf(Welcome))
        assertEquals(2, p.stepOf(Question(QuestionId.BringsYou)))
        assertEquals(2, p.stepOf(Response(QuestionId.BringsYou)))
        assertEquals(7, p.stepOf(Question(QuestionId.Interests)))
        assertEquals(8, p.stepOf(Why))
        assertEquals(9, p.stepOf(Privacy))
        assertEquals(10, p.stepOf(Paywall))
        assertEquals(11, p.stepOf(Toolkit))
        assertEquals(11, p.totalSteps)
    }

    @Test fun withoutPurchasesThePaywallIsSkippedAndStepsAdjust() {
        val p = path(paywall = false)
        assertFalse(Paywall in p.screens)
        assertEquals(10, p.totalSteps)
        assertEquals(10, p.stepOf(Toolkit))
        assertEquals(Toolkit, p.next(Privacy))
    }

    @Test fun skippingPersonalisationGoesStraightToWhy() {
        val p = path(skipped = true)
        assertEquals(listOf(Welcome, Why, Privacy, Paywall, Toolkit), p.screens)
        assertEquals(Why, p.resume(Question(QuestionId.Themes)))
    }

    @Test fun changingAnAnswerRecalculatesItsResponse() {
        val before = OnboardingQuestions.responseFor(QuestionId.BringsYou, listOf("erp"))!!
        val after = OnboardingQuestions.responseFor(QuestionId.BringsYou, listOf("track"))!!
        assertTrue(before.key != after.key)
    }

    @Test fun resumeFallsBackSensibly() {
        val p = path(mapOf(QuestionId.BringsYou to listOf("erp")))
        assertEquals(Welcome, p.resume(null))
        assertEquals(Response(QuestionId.BringsYou), p.resume(Response(QuestionId.BringsYou)))
        // The answer is gone: back to its question.
        assertEquals(Question(QuestionId.Diagnosis), p.resume(Response(QuestionId.Diagnosis)))
        assertEquals(Toolkit, path(paywall = false).resume(Paywall))
    }

    @Test fun screensRoundTripThroughStorage() {
        val all = path(OnboardingQuestions.all.associate { it.id to listOf(it.options.first()) }).screens
        for (s in all) assertEquals(s, OnboardingScreen.fromStored(s.stored))
        assertNull(OnboardingScreen.fromStored("q:nope"))
    }

    @Test fun toolkitStartsWithAFreeToolAndCapsPro() {
        val answers = mapOf(
            QuestionId.Interests to listOf("exposure", "uncertainty", "experiments"),
            QuestionId.ErpFamiliarity to listOf("practise"),
        )
        val free = OnboardingRecommendations.toolkit(answers, pro = false)
        assertFalse(free.first().pro)
        assertTrue(free.count { it.pro } <= 2)
        assertEquals(4, free.size)
        val pro = OnboardingRecommendations.toolkit(answers, pro = true)
        assertEquals(PatternsTool.ExposureHierarchy, pro.first())
    }

    @Test fun recommendationsFollowAnswersAndIgnoreThemesAndValues() {
        val suspect = mapOf(QuestionId.Diagnosis to listOf("suspect"))
        assertTrue(PatternsTool.YbocsSelfCheck in OnboardingRecommendations.toolkit(suspect, pro = false))
        val newToErp = mapOf(QuestionId.ErpFamiliarity to listOf("new"))
        assertEquals(PatternsTool.GuidedErp, OnboardingRecommendations.hero(newToErp))
        val onlyThemes = mapOf(QuestionId.Themes to listOf("contamination"), QuestionId.Values to listOf("people"))
        assertEquals(OnboardingRecommendations.toolkit(emptyMap(), false), OnboardingRecommendations.toolkit(onlyThemes, false))
    }

    @Test fun noAnswersMeansNoTodaySuggestions() {
        assertTrue(OnboardingRecommendations.suggestions(emptyMap(), pro = false).isEmpty())
    }
}
