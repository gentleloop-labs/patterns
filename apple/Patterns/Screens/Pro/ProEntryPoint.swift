/// `ProEntryPoint` from `lib/services/pro_entry_point.dart`: where the
/// paywall was opened from, which picks its headline. Wire
/// names match the Flutter analytics events.
enum ProEntryPoint: String, Identifiable {
    case settings
    case todayNextStep = "today_next_step"
    case recoveryMetrics = "recovery_metrics"
    case exposureHierarchy = "exposure_hierarchy"
    case exposureMaterials = "exposure_materials"
    case structuredPrograms = "structured_programs"
    case actionPlanner = "action_planner"
    case implementationIntentions = "implementation_intentions"
    case urgeSurfing = "urge_surfing"
    case responsePrevention = "response_prevention"
    case uncertaintyTraining = "uncertainty_training"
    case behavioralExperiments = "behavioral_experiments"
    case reflectionJournal = "reflection_journal"
    /// The Pro step of the conversational onboarding.
    case onboarding

    var wireName: String { rawValue }
    var id: String { rawValue }

    /// The line under the paywall title naming what the user tapped;
    /// none from Settings, which is not about one tool.
    func headline(_ strings: Strings) -> String? {
        switch self {
        case .todayNextStep: strings.proHeadlineTodayNextStep
        case .recoveryMetrics: strings.proHeadlineRecoveryMetrics
        case .exposureHierarchy: strings.proHeadlineExposureHierarchy
        case .exposureMaterials: strings.proHeadlineExposureMaterials
        case .structuredPrograms: strings.proHeadlineStructuredPrograms
        case .actionPlanner: strings.proHeadlineActionPlanner
        case .implementationIntentions: strings.proHeadlineImplementationIntentions
        case .urgeSurfing: strings.proHeadlineUrgeSurfing
        case .responsePrevention: strings.proHeadlineResponsePrevention
        case .uncertaintyTraining: strings.proHeadlineUncertaintyTraining
        case .behavioralExperiments: strings.proHeadlineBehavioralExperiments
        case .reflectionJournal: strings.proHeadlineReflectionJournal
        case .settings, .onboarding: nil
        }
    }
}
