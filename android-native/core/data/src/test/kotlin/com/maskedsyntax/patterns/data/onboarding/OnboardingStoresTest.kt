package com.maskedsyntax.patterns.data.onboarding

import com.maskedsyntax.patterns.data.onboarding.paywall.OnboardingPaywallContent
import com.maskedsyntax.patterns.data.onboarding.paywall.OnboardingPaywallVariant
import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.testing.InMemorySharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OnboardingStoresTest {
    private val raw = InMemorySharedPreferences()
    private val prefs = FlutterPreferences(raw)
    private val health = HealthProfileStore(prefs)
    private val interests = ProductInterestStore(prefs)
    private val progress = OnboardingProgress(prefs)

    @Test fun existingUsersAreMarkedCompleteOnce() {
        progress.applyLaunchMigration(hasStarted = true)
        assertTrue(progress.completed)
        // A later "Show welcome" restart isn't undone by the next launch.
        progress.restart()
        progress.applyLaunchMigration(hasStarted = true)
        assertFalse(progress.completed)
    }

    @Test fun newInstallsAreNotComplete() {
        progress.applyLaunchMigration(hasStarted = false)
        assertFalse(progress.completed)
        assertEquals(1L, raw.values["flutter.onb_version"])
    }

    @Test fun progressResumesAtTheSavedScreen() {
        progress.screen = OnboardingScreen.Response(QuestionId.Themes)
        assertEquals(OnboardingScreen.Response(QuestionId.Themes), OnboardingProgress(prefs).screen)
        progress.screen = null
        assertNull(progress.screen)
    }

    @Test fun healthAnswersAndInterestsAreStoredApart() {
        health.set(QuestionId.Themes, listOf("checking", "harm"))
        interests.interests = listOf(ProductInterest.UncertaintyExercises)
        assertEquals(listOf("checking", "harm"), health.answers()[QuestionId.Themes])
        assertEquals(listOf(ProductInterest.UncertaintyExercises), ProductInterestStore(prefs).interests)
        assertTrue(raw.values.keys.contains("flutter.onb_profile_themes"))
        assertTrue(raw.values.keys.contains("flutter.onb_interests"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun interestsCannotBeWrittenAsHealthAnswers() {
        health.set(QuestionId.Interests, listOf("journaling"))
    }

    @Test fun resetDeletesAllPersonalisation() {
        health.set(QuestionId.Diagnosis, listOf("suspect"))
        health.set(QuestionId.Values, listOf("people"))
        health.valuesRemindersEnabled = false
        interests.interests = listOf(ProductInterest.Programs)
        health.clear()
        interests.clear()
        assertTrue(raw.values.keys.none { it.startsWith("flutter.onb_profile_") || it == "flutter.onb_interests" })
        assertTrue(health.valuesRemindersEnabled)
    }

    @Test fun shownValuesLeaveOutOtherAndSkip() {
        health.set(QuestionId.Values, listOf("people", "other"))
        assertEquals(listOf("people"), health.shownValues())
    }

    @Test fun paywallVariantsComeOnlyFromInterests() {
        assertEquals(OnboardingPaywallVariant.Standard, OnboardingPaywallContent.from(emptySet()).variant)
        val exposure = OnboardingPaywallContent.from(setOf(ProductInterest.ExposurePractice))
        assertEquals(OnboardingPaywallVariant.Exposure, exposure.variant)
        assertEquals(
            listOf(PatternsTool.ExposureHierarchy, PatternsTool.ResponsePrevention, PatternsTool.PracticeActivity),
            exposure.highlighted,
        )
        val uncertainty = OnboardingPaywallContent.from(setOf(ProductInterest.UncertaintyExercises, ProductInterest.Programs))
        // One each: the earlier group wins a tie.
        assertEquals(OnboardingPaywallVariant.Uncertainty, uncertainty.variant)
        assertEquals(PatternsTool.StructuredPrograms, uncertainty.highlighted[2])
        val reflection = OnboardingPaywallContent.from(setOf(ProductInterest.JournalingReflection, ProductInterest.TrackingProgress))
        assertEquals(OnboardingPaywallVariant.Reflection, reflection.variant)
        // Every Pro tool is listed once, highlighted ones first.
        for (c in listOf(exposure, uncertainty, reflection)) {
            assertEquals(PatternsTool.proTools.toSet(), c.allTools.toSet())
            assertEquals(c.highlighted, c.allTools.take(3))
            assertTrue(c.highlighted.all { it.pro })
        }
    }

    @Test fun paywallPackageNeverReadsTheHealthProfile() {
        val dir = File("src/main/kotlin/com/maskedsyntax/patterns/data/onboarding/paywall")
        val sources = dir.listFiles().orEmpty().filter { it.extension == "kt" }
        assertTrue(sources.isNotEmpty())
        val forbidden = listOf("HealthProfileStore", "QuestionId", "OnboardingAnswers", "OnboardingRecommendations")
        for (file in sources) {
            val text = file.readText()
            for (name in forbidden) assertFalse("${file.name} mentions $name", text.contains(name))
        }
    }
}
