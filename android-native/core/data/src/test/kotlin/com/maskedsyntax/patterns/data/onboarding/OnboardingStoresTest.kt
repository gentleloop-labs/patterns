package com.maskedsyntax.patterns.data.onboarding

import com.maskedsyntax.patterns.data.onboarding.paywall.OnboardingPaywallContent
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

    @Test fun answersAreStoredUnderProfileKeys() {
        health.set(QuestionId.Themes, listOf("checking", "harm"))
        assertEquals(listOf("checking", "harm"), HealthProfileStore(prefs).answers()[QuestionId.Themes])
        assertTrue(raw.values.keys.contains("flutter.onb_profile_themes"))
    }

    @Test fun resetDeletesAllPersonalisation() {
        health.set(QuestionId.Diagnosis, listOf("suspect"))
        health.set(QuestionId.Values, listOf("people"))
        health.valuesRemindersEnabled = false
        health.clear()
        assertTrue(raw.values.keys.none { it.startsWith("flutter.onb_profile_") })
        assertTrue(health.valuesRemindersEnabled)
    }

    @Test fun shownValuesLeaveOutOtherAndSkip() {
        health.set(QuestionId.Values, listOf("people", "other"))
        assertEquals(listOf("people"), health.shownValues())
    }

    @Test fun paywallIsTheSameForEveryone() {
        // Every Pro tool is listed once, the highlighted ones first.
        assertEquals(PatternsTool.proTools.toSet(), OnboardingPaywallContent.allTools.toSet())
        assertEquals(PatternsTool.proTools.size, OnboardingPaywallContent.allTools.size)
        assertEquals(OnboardingPaywallContent.highlighted, OnboardingPaywallContent.allTools.take(3))
        assertTrue(OnboardingPaywallContent.highlighted.all { it.pro })
    }

    @Test fun paywallPackageNeverReadsTheHealthProfile() {
        val dir = File("src/main/kotlin/com/maskedsyntax/patterns/data/onboarding/paywall")
        val sources = dir.listFiles().orEmpty().filter { it.extension == "kt" }
        assertTrue(sources.isNotEmpty())
        val forbidden = listOf("HealthProfileStore", "QuestionId", "OnboardingAnswers", "OnboardingRecommendations", "OnboardingQuestions")
        for (file in sources) {
            val text = file.readText()
            for (name in forbidden) assertFalse("${file.name} mentions $name", text.contains(name))
        }
    }
}
