package com.maskedsyntax.patterns.data.onboarding

/**
 * The conversational onboarding, as data: questions, answers, the response each answer gets,
 * and the order of screens. Nothing here draws UI or touches storage, so iOS can mirror it
 * one to one. All copy is referenced by ARB select keys (`onboardingQuestionText`,
 * `onboardingOptionText`, `onboardingResponseText`); the UI resolves them.
 */

/** Every tool onboarding can name. [id] is the `recoveryToolTitle` select key where one exists. */
enum class PatternsTool(val id: String, val pro: Boolean) {
    Journal("journal", false),
    OcdTracker("ocdTracker", false),
    CompulsionDelay("compulsionDelay", false),
    GuidedErp("guidedErp", false),
    YbocsSelfCheck("ybocsSelfCheck", false),
    CopingLibrary("copingLibrary", false),
    EmergencyToolkit("emergencyToolkit", false),
    PracticeActivity("recoveryMetrics", true),
    ExposureHierarchy("exposureHierarchy", true),
    ExposureMaterials("exposureMaterials", true),
    StructuredPrograms("structuredPrograms", true),
    ActionPlanner("actionPlanner", true),
    ImplementationIntentions("implementationIntentions", true),
    UrgeSurfing("urgeSurfing", true),
    ResponsePrevention("responsePrevention", true),
    UncertaintyTraining("uncertaintyTraining", true),
    BehavioralExperiments("behavioralExperiments", true),
    ReflectionJournal("reflectionJournal", true),
    ;

    companion object {
        /** Everything Pro unlocks, in the order the paywall lists it. */
        val proTools: List<PatternsTool> = entries.filter { it.pro }
    }
}

/**
 * Explicit product interests from "Which tools are you most interested in exploring?". The only
 * answers the onboarding paywall may read. Stored in `onb_interests`, apart from the health
 * profile.
 */
enum class ProductInterest(val stored: String, val tools: List<PatternsTool>) {
    GuidedExercises("guided", listOf(PatternsTool.GuidedErp)),
    ExposurePractice("exposure", listOf(PatternsTool.ExposureHierarchy)),
    CompulsionManagement("compulsions", listOf(PatternsTool.CompulsionDelay, PatternsTool.ResponsePrevention)),
    UncertaintyExercises("uncertainty", listOf(PatternsTool.UncertaintyTraining)),
    JournalingReflection("journaling", listOf(PatternsTool.Journal, PatternsTool.ReflectionJournal)),
    TrackingProgress("tracking", listOf(PatternsTool.OcdTracker, PatternsTool.PracticeActivity)),
    BeliefExperiments("experiments", listOf(PatternsTool.BehavioralExperiments)),
    Programs("programs", listOf(PatternsTool.StructuredPrograms)),
    ;

    val hasPro: Boolean get() = tools.any { it.pro }

    companion object {
        fun fromStored(value: String): ProductInterest? = entries.firstOrNull { it.stored == value }
    }
}

/** Doodle poses onboarding uses; the UI maps them to `DoodlePose`. */
enum class OnboardingPose { Wave, Neutral, Think, Rest, Heart, Journal, Walk }

/** Small static examples of real tools shown on some response screens. */
enum class ToolPreview(val tool: PatternsTool) {
    CompulsionDelay(PatternsTool.CompulsionDelay),
    GuidedErp(PatternsTool.GuidedErp),
    ExposureHierarchy(PatternsTool.ExposureHierarchy),
    ResponsePrevention(PatternsTool.ResponsePrevention),
    UncertaintyTraining(PatternsTool.UncertaintyTraining),
    ReflectionJournal(PatternsTool.ReflectionJournal),
    StructuredPrograms(PatternsTool.StructuredPrograms),
    PracticeActivity(PatternsTool.PracticeActivity),
    ;

    companion object {
        fun of(tool: PatternsTool): ToolPreview? = entries.firstOrNull { it.tool == tool }
    }
}

enum class QuestionId(val stored: String, val health: Boolean) {
    BringsYou("bringsYou", true),
    ErpFamiliarity("erpFamiliarity", true),
    Diagnosis("diagnosis", true),
    Themes("themes", true),
    Values("values", true),
    Interests("interests", false),
}

/**
 * One question. [options] are stored ids; [exclusive] options clear every other selection
 * (and are cleared by them). [optional] questions show Skip.
 */
data class OnboardingQuestion(
    val id: QuestionId,
    val multi: Boolean,
    val optional: Boolean,
    val options: List<String>,
    val exclusive: Set<String> = emptySet(),
) {
    /** ARB keys: `onboardingQuestionText` title and hint, `onboardingOptionText` per option. */
    val titleKey get() = "${id.stored}Title"
    val hintKey get() = "${id.stored}Hint"
    fun optionKey(option: String) = "${id.stored}_$option"

    /** The selection after tapping [option], applying single choice and exclusive options. */
    fun toggle(current: List<String>, option: String): List<String> = when {
        !multi -> listOf(option)
        option in current -> current - option
        option in exclusive -> listOf(option)
        else -> current.filter { it !in exclusive } + option
    }
}

/** A response screen: localized title and body keys, Doodle's pose and optional previews. */
data class OnboardingResponse(
    val key: String,
    val pose: OnboardingPose,
    val previews: List<ToolPreview> = emptyList(),
    /** Tools named on the screen as small cards (step 7 echoes the chosen ones). */
    val tools: List<PatternsTool> = emptyList(),
) {
    val titleKey get() = "${key}Title"
    val bodyKey get() = "${key}Body"
}

/** Answers by question; an absent or empty list means unanswered or skipped. */
typealias OnboardingAnswers = Map<QuestionId, List<String>>

object OnboardingQuestions {
    val bringsYou = OnboardingQuestion(
        QuestionId.BringsYou, multi = false, optional = false,
        options = listOf("compulsions", "understand", "erp", "uncertainty", "track", "exploring"),
    )
    val erpFamiliarity = OnboardingQuestion(
        QuestionId.ErpFamiliarity, multi = false, optional = false,
        options = listOf("practise", "heard", "new", "unsure"),
    )
    val diagnosis = OnboardingQuestion(
        QuestionId.Diagnosis, multi = false, optional = true,
        options = listOf("diagnosed", "suspect", "unsure", "private"),
    )
    val themes = OnboardingQuestion(
        QuestionId.Themes, multi = true, optional = true,
        options = listOf(
            "contamination", "checking", "intrusive", "rumination", "relationship",
            "harm", "symmetry", "moral", "other", "unsure", "private",
        ),
        exclusive = setOf("unsure", "private"),
    )
    // Optional through its own "I'd rather skip this" answer, so it shows no Skip button.
    val values = OnboardingQuestion(
        QuestionId.Values, multi = true, optional = false,
        options = listOf("people", "hobbies", "present", "newExperiences", "work", "littleThings", "other", "skip"),
        exclusive = setOf("skip"),
    )
    val interests = OnboardingQuestion(
        QuestionId.Interests, multi = true, optional = true,
        options = ProductInterest.entries.map { it.stored },
    )

    /** In the order they are asked. */
    val all = listOf(bringsYou, erpFamiliarity, diagnosis, themes, values, interests)

    fun of(id: QuestionId) = all.first { it.id == id }

    /** The response to [answers] for question [id], or null when it was skipped. */
    fun responseFor(id: QuestionId, answers: List<String>?): OnboardingResponse? {
        val picked = answers.orEmpty().filter { it in of(id).options }
        if (picked.isEmpty()) return null
        return when (id) {
            QuestionId.BringsYou -> when (val a = picked.first()) {
                "compulsions" -> OnboardingResponse("brings_compulsions", OnboardingPose.Think, listOf(ToolPreview.CompulsionDelay))
                "erp" -> OnboardingResponse("brings_erp", OnboardingPose.Think, listOf(ToolPreview.GuidedErp))
                "uncertainty" -> OnboardingResponse("brings_uncertainty", OnboardingPose.Think, listOf(ToolPreview.UncertaintyTraining))
                "exploring" -> OnboardingResponse("brings_exploring", OnboardingPose.Wave)
                else -> OnboardingResponse("brings_$a", OnboardingPose.Think)
            }
            QuestionId.ErpFamiliarity -> when (val a = picked.first()) {
                "practise" -> OnboardingResponse(
                    "erp_practise", OnboardingPose.Neutral,
                    listOf(ToolPreview.ExposureHierarchy, ToolPreview.ResponsePrevention),
                )
                "heard" -> OnboardingResponse("erp_heard", OnboardingPose.Neutral, listOf(ToolPreview.GuidedErp))
                "new" -> OnboardingResponse("erp_new", OnboardingPose.Neutral, listOf(ToolPreview.GuidedErp))
                else -> OnboardingResponse("erp_$a", OnboardingPose.Neutral)
            }
            QuestionId.Diagnosis -> OnboardingResponse("diagnosis_${picked.first()}", OnboardingPose.Rest)
            QuestionId.Themes -> when {
                "unsure" in picked -> OnboardingResponse("themes_unsure", OnboardingPose.Neutral)
                "private" in picked -> OnboardingResponse("themes_private", OnboardingPose.Neutral)
                else -> OnboardingResponse("themes_some", OnboardingPose.Neutral)
            }
            QuestionId.Values -> when {
                "skip" in picked -> OnboardingResponse("values_skipped", OnboardingPose.Walk)
                else -> OnboardingResponse("values_chosen", OnboardingPose.Heart)
            }
            QuestionId.Interests -> {
                val chosen = picked.mapNotNull(ProductInterest::fromStored)
                val tools = chosen.flatMap { it.tools }.distinct()
                val preview = tools.firstOrNull { it.pro }?.let(ToolPreview::of)
                val journaling = ProductInterest.JournalingReflection in chosen
                OnboardingResponse(
                    key = if (chosen.size == 1) "interests_one" else "interests_many",
                    pose = if (journaling) OnboardingPose.Journal else OnboardingPose.Think,
                    previews = listOfNotNull(preview),
                    tools = tools.take(3),
                )
            }
        }
    }
}

/** One screen of the flow. [step] is the logical step (a question and its response share one). */
sealed interface OnboardingScreen {
    val stored: String
    val step: Int

    data object Welcome : OnboardingScreen { override val stored = "welcome"; override val step = 1 }
    data class Question(val id: QuestionId) : OnboardingScreen {
        override val stored get() = "q:${id.stored}"
        override val step get() = 2 + OnboardingQuestions.all.indexOfFirst { it.id == id }
    }
    data class Response(val id: QuestionId) : OnboardingScreen {
        override val stored get() = "r:${id.stored}"
        override val step get() = 2 + OnboardingQuestions.all.indexOfFirst { it.id == id }
    }
    data object Why : OnboardingScreen { override val stored = "why"; override val step = 8 }
    data object Privacy : OnboardingScreen { override val stored = "privacy"; override val step = 9 }
    data object Paywall : OnboardingScreen { override val stored = "paywall"; override val step = 10 }
    data object Toolkit : OnboardingScreen { override val stored = "toolkit"; override val step = 11 }

    companion object {
        fun fromStored(value: String?): OnboardingScreen? = when {
            value == null -> null
            value == Welcome.stored -> Welcome
            value == Why.stored -> Why
            value == Privacy.stored -> Privacy
            value == Paywall.stored -> Paywall
            value == Toolkit.stored -> Toolkit
            value.startsWith("q:") -> QuestionId.entries.firstOrNull { it.stored == value.drop(2) }?.let(::Question)
            value.startsWith("r:") -> QuestionId.entries.firstOrNull { it.stored == value.drop(2) }?.let(::Response)
            else -> null
        }
    }
}

/**
 * The order of screens. Pure: the same inputs always give the same path, so Back, resuming
 * after the app was closed and changed answers all agree.
 *
 * - A response appears only after an answered question.
 * - [skippedPersonalisation] jumps from any question to Why.
 * - The paywall appears only when [paywallAvailable] (purchases work and Pro isn't owned).
 */
data class OnboardingPath(
    val answers: OnboardingAnswers,
    val skippedPersonalisation: Boolean,
    val paywallAvailable: Boolean,
) {
    val screens: List<OnboardingScreen> = buildList {
        add(OnboardingScreen.Welcome)
        if (!skippedPersonalisation) {
            for (q in OnboardingQuestions.all) {
                add(OnboardingScreen.Question(q.id))
                if (OnboardingQuestions.responseFor(q.id, answers[q.id]) != null) add(OnboardingScreen.Response(q.id))
            }
        }
        add(OnboardingScreen.Why)
        add(OnboardingScreen.Privacy)
        if (paywallAvailable) add(OnboardingScreen.Paywall)
        add(OnboardingScreen.Toolkit)
    }

    /** Logical steps in this path: 11, or 10 without the paywall. */
    val totalSteps: Int get() = if (paywallAvailable) 11 else 10

    /** The step shown for [screen]; the toolkit is the last step either way. */
    fun stepOf(screen: OnboardingScreen): Int = if (screen == OnboardingScreen.Toolkit) totalSteps else screen.step

    fun next(screen: OnboardingScreen): OnboardingScreen? = screens.getOrNull(screens.indexOf(screen) + 1)
    fun previous(screen: OnboardingScreen): OnboardingScreen? = screens.getOrNull(screens.indexOf(screen) - 1)

    /**
     * Where a saved [screen] resumes: itself when still on the path, else its question (a
     * response whose answer is gone), else Why (questions skipped), else the welcome.
     */
    fun resume(screen: OnboardingScreen?): OnboardingScreen = when {
        screen == null -> OnboardingScreen.Welcome
        screen in screens -> screen
        screen is OnboardingScreen.Response && OnboardingScreen.Question(screen.id) in screens -> OnboardingScreen.Question(screen.id)
        screen == OnboardingScreen.Paywall -> OnboardingScreen.Toolkit
        skippedPersonalisation -> OnboardingScreen.Why
        else -> OnboardingScreen.Welcome
    }
}
