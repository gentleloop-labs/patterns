import 'package:animations/animations.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:line_icons/line_icons.dart';
import 'package:local_auth/local_auth.dart'
    show LocalAuthException, LocalAuthExceptionCode;

import '../l10n/l10n.dart';
import '../models/models.dart';
import '../navigation/neutral_home_navigation.dart';
import '../providers/providers.dart';
import '../services/analytics_service.dart';
import '../services/app_events.dart';
import '../services/demo_seed_service.dart';
import '../services/notification_service.dart';
import '../services/pro_entry_point.dart';
import '../services/telemetry.dart';
import '../services/usage_analytics.dart';
import '../theme/app_theme.dart';
import '../theme/app_colors.dart';
import '../widgets/animations.dart';
import '../widgets/app_snack_bar.dart';
import '../widgets/liquid_glass.dart';
import 'biometric_auth.dart';
import 'first_run.dart';
import 'preferences.dart';
import 'screens/analytics_screen.dart';
import 'screens/compulsion_delay_screen.dart';
import 'screens/erp_exercises_screen.dart';
import 'screens/exposure_hierarchy_screen.dart';
import 'screens/first_run_result_screen.dart';
import 'screens/exposure_reflection_screen.dart';
import 'screens/journal_screen.dart';
import 'screens/ocd_tracker_screen.dart';
import 'screens/onboarding_screen.dart';
import 'screens/recovery_hub_screen.dart';
import 'screens/settings_screen.dart';
import 'screens/ybocs_screen.dart';
import 'widgets/pro_gate.dart';
import 'widgets/section_intro.dart';
import 'widgets/spotlight_tour.dart';

/// MaterialApp.navigatorKey for the mobile build, so Welcome→Settings can
/// push from a post-frame callback.
final GlobalKey<NavigatorState> mobileRootNavigatorKey =
    GlobalKey<NavigatorState>();

/// Bumped to request a replay of the spotlight tab tour (e.g. from Settings).
/// The mobile home listens and re-runs the tour when this changes.
class TourRequestNotifier extends Notifier<int> {
  @override
  int build() => 0;

  void request() => state++;
}

final tourRequestProvider = NotifierProvider<TourRequestNotifier, int>(
  TourRequestNotifier.new,
);

/// Wraps mobile content with a centered max-width frame so it looks reasonable
/// on tablets and landscape phones. Used as MaterialApp.builder on mobile.
class MobileAppFrame extends StatelessWidget {
  final Widget? child;

  const MobileAppFrame({super.key, required this.child});

  @override
  Widget build(BuildContext context) {
    return _PrivacyScreen(child: _MobileAppFrame(child: child));
  }
}

/// Entry widget for the mobile build. Routes between the welcome screen
/// (first launch) and the home shell.
class MobileShell extends ConsumerStatefulWidget {
  const MobileShell({super.key});

  @override
  ConsumerState<MobileShell> createState() => _MobileShellState();
}

class _MobileShellState extends ConsumerState<MobileShell> {
  late bool _hasStarted = mobilePreferences?.getBool('hasStarted') ?? false;
  late bool _hasSeenCurrentRelease =
      !_hasStarted ||
      mobilePreferences?.getString(lastSeenReleaseKey) == currentReleaseId;

  // The path the user picked on the first-run "What would help right now?"
  // screen. Consumed once by [MobileHome] to route straight into that activity.
  FirstRunPath? _pendingFirstRun;

  void _onChoosePath(FirstRunPath path) {
    mobilePreferences?.setBool('hasStarted', true);
    mobilePreferences?.setString(firstRunPathKey, path.name);
    mobilePreferences?.setString(lastSeenReleaseKey, currentReleaseId);
    Telemetry.log('onboarding.path_chosen', {'path': path.name});
    // Choosing a path is the last step of onboarding — there is no further
    // screen to dismiss, so this is the completion point.
    AppEvents.logOnboardingCompleted(path: path.name);
    setState(() {
      _hasStarted = true;
      _hasSeenCurrentRelease = true;
      _pendingFirstRun = path;
    });
  }

  Future<void> _markReleaseSeen({bool showHome = false}) async {
    await mobilePreferences?.setString(lastSeenReleaseKey, currentReleaseId);
    if (showHome) {
      await mobilePreferences?.setString(mobileSelectedTabKey, _Tab.home.name);
    }
    await NotificationService.cancelUpdateAnnouncement();
    if (!mounted) return;
    setState(() => _hasSeenCurrentRelease = true);
  }

  @override
  Widget build(BuildContext context) {
    if (_hasStarted && !_hasSeenCurrentRelease) {
      return WhatsNewScreen(
        onShowHome: () => _markReleaseSeen(showHome: true),
        onContinue: _markReleaseSeen,
      );
    }
    if (_hasStarted) return MobileHome(firstRunPath: _pendingFirstRun);
    return WelcomeScreen(
      onChoosePath: _onChoosePath,
      onImport: () {
        // Returning users who bring a backup skip the activity prompt and land
        // on a normal (explore) home, then jump to import.
        mobilePreferences?.setBool('hasStarted', true);
        mobilePreferences?.setString(
          firstRunPathKey,
          FirstRunPath.explore.name,
        );
        mobilePreferences?.setString(lastSeenReleaseKey, currentReleaseId);
        setState(() {
          _hasStarted = true;
          _hasSeenCurrentRelease = true;
          _pendingFirstRun = FirstRunPath.explore;
        });
        WidgetsBinding.instance.addPostFrameCallback((_) {
          mobileRootNavigatorKey.currentState?.push(
            MaterialPageRoute<void>(builder: (_) => const SettingsScreen()),
          );
        });
      },
    );
  }
}

class WhatsNewScreen extends StatelessWidget {
  final Future<void> Function() onShowHome;
  final Future<void> Function() onContinue;

  const WhatsNewScreen({
    super.key,
    required this.onShowHome,
    required this.onContinue,
  });

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: DecoratedBox(
        decoration: BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [context.appColors.surface, context.appColors.surface],
          ),
        ),
        child: SafeArea(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(22, 28, 22, 28),
            children: [
              FadeSlideIn(
                child: Container(
                  padding: const EdgeInsets.all(22),
                  decoration: BoxDecoration(
                    color: context.appColors.card,
                    borderRadius: BorderRadius.circular(30),
                    border: Border.all(color: context.appColors.border),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: 0.35),
                        blurRadius: 30,
                        offset: const Offset(0, 16),
                      ),
                    ],
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Container(
                        width: 54,
                        height: 54,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: context.appColors.accent.withValues(
                            alpha: 0.16,
                          ),
                        ),
                        child: Icon(
                          Icons.auto_awesome_rounded,
                          color: context.appColors.accent,
                        ),
                      ),
                      const SizedBox(height: 24),
                      Text(
                        context.l10n.whatsNewTitle,
                        style: TextStyle(
                          color: context.appColors.textPrimary,
                          fontFamily: AppTheme.displayFamily,
                          fontSize: 35,
                          fontWeight: FontWeight.w700,
                          letterSpacing: -0.8,
                          height: 1.05,
                        ),
                      ),
                      const SizedBox(height: 12),
                      Text(
                        context.l10n.whatsNewBody,
                        style: TextStyle(
                          color: context.appColors.textSecondary,
                          fontSize: 15,
                          height: 1.45,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 18),
              FadeSlideIn(
                delay: const Duration(milliseconds: 80),
                child: const _WhatsNewFeatureList(),
              ),
              const SizedBox(height: 22),
              FadeSlideIn(
                delay: const Duration(milliseconds: 140),
                child: FilledButton(
                  onPressed: () {
                    onShowHome();
                  },
                  child: Text(context.l10n.whatsNewExploreAction),
                ),
              ),
              const SizedBox(height: 10),
              FadeSlideIn(
                delay: const Duration(milliseconds: 180),
                child: TextButton(
                  onPressed: () {
                    onContinue();
                  },
                  child: Text(context.l10n.continueToPatternsAction),
                ),
              ),
              const SizedBox(height: 18),
              Text(
                context.l10n.whatsNewNotificationNote,
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: context.appColors.textSecondary,
                  fontSize: 12,
                  height: 1.35,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _WhatsNewFeatureList extends StatelessWidget {
  const _WhatsNewFeatureList();

  List<_WhatsNewFeature> _features(BuildContext context) => [
    _WhatsNewFeature(
      icon: LineIcons.checkCircle,
      title: context.l10n.whatsNewLanguagesTitle,
      body: context.l10n.whatsNewLanguagesBody,
    ),
    _WhatsNewFeature(
      icon: LineIcons.layerGroup,
      title: context.l10n.whatsNewPrivateTitle,
      body: context.l10n.whatsNewPrivateBody,
    ),
    _WhatsNewFeature(
      icon: LineIcons.heart,
      title: context.l10n.whatsNewReportsTitle,
      body: context.l10n.whatsNewReportsBody,
    ),
  ];

  @override
  Widget build(BuildContext context) {
    final features = _features(context);
    return Column(
      children: [
        for (var i = 0; i < features.length; i++) ...[
          _WhatsNewFeatureTile(feature: features[i]),
          if (i != features.length - 1) const SizedBox(height: 10),
        ],
      ],
    );
  }
}

class _WhatsNewFeature {
  final IconData icon;
  final String title;
  final String body;

  const _WhatsNewFeature({
    required this.icon,
    required this.title,
    required this.body,
  });
}

class _WhatsNewFeatureTile extends StatelessWidget {
  final _WhatsNewFeature feature;

  const _WhatsNewFeatureTile({required this.feature});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: context.appColors.card,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: context.appColors.border),
      ),
      child: Row(
        children: [
          Container(
            width: 42,
            height: 42,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(14),
              color: context.appColors.accent.withValues(alpha: 0.14),
            ),
            child: Icon(
              feature.icon,
              color: context.appColors.accent,
              size: 22,
            ),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  feature.title,
                  style: TextStyle(
                    color: context.appColors.textPrimary,
                    fontSize: 15,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  feature.body,
                  style: TextStyle(
                    color: context.appColors.textSecondary,
                    fontSize: 12.5,
                    height: 1.25,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _MobileAppFrame extends StatelessWidget {
  final Widget? child;

  const _MobileAppFrame({required this.child});

  @override
  Widget build(BuildContext context) {
    return ColoredBox(
      color: Theme.of(context).scaffoldBackgroundColor,
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 560),
          child: child ?? const SizedBox.shrink(),
        ),
      ),
    );
  }
}

class _PrivacyScreen extends ConsumerStatefulWidget {
  final Widget child;

  const _PrivacyScreen({required this.child});

  @override
  ConsumerState<_PrivacyScreen> createState() => _PrivacyScreenState();
}

class _PrivacyScreenState extends ConsumerState<_PrivacyScreen>
    with WidgetsBindingObserver {
  bool _lifecycleCovered = false;
  bool _didBackground = false;
  bool _locked = mobilePreferences?.getBool(appLockPreferenceKey) ?? false;
  bool _authInProgress = false;
  String? _errorMessage;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_locked) _authenticate();
    });
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    // While the biometric prompt is up, the OS transitions the app through
    // `inactive` (iOS) and `paused` (Android). Reacting to those the same
    // way we'd react to a real backgrounding sets _locked back to true and
    // re-fires _authenticate(), creating an infinite prompt loop. Ignore
    // lifecycle changes while auth is in flight.
    if (_authInProgress) return;

    if (state == AppLifecycleState.resumed) {
      // `_didBackground` is only set by a real `paused` (the prompt-induced
      // paused is filtered above), so it's our marker for "the user actually
      // backgrounded the app." If it's false, we're returning from the
      // biometric prompt or an app-switcher peek - don't auto-re-prompt;
      // let the user tap the Unlock button.
      final shouldReauth = _didBackground;
      setState(() {
        _lifecycleCovered = false;
        _didBackground = false;
      });
      if (shouldReauth && _locked && ref.read(appLockEnabledProvider)) {
        _authenticate();
      }
      return;
    }

    // Cover the screen for any non-resumed state so the user's content is
    // hidden in the app switcher / system overlay regardless of which exact
    // lifecycle state the OS chose.
    setState(() {
      _lifecycleCovered = true;
      // Only a full `paused` counts as a real backgrounding for the relock
      // decision. `inactive` and `hidden` are transient (system prompts,
      // app switcher peek, predictive back) and shouldn't force a re-auth.
      if (state == AppLifecycleState.paused) {
        _didBackground = true;
        if (ref.read(appLockEnabledProvider)) _locked = true;
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    ref.listen<bool>(appLockEnabledProvider, (_, enabled) {
      // The Settings toggle authenticates before flipping this provider, so
      // don't re-prompt here - that re-prompt was the trigger for the
      // historical loop. We just clear the cover when the user disables.
      if (!enabled) setState(() => _locked = false);
    });
    final covered = _lifecycleCovered || _locked;

    return Stack(
      children: [
        widget.child,
        Positioned.fill(
          child: BlockSemantics(
            blocking: covered,
            child: IgnorePointer(
              ignoring: !covered,
              child: AnimatedOpacity(
                opacity: covered ? 1 : 0,
                duration: motionDisabled(context)
                    ? Duration.zero
                    : const Duration(milliseconds: 120),
                child: _PrivacyCover(
                  showUnlock: _locked && !_lifecycleCovered,
                  unlockBusy: _authInProgress,
                  onUnlock: _authenticate,
                  message: _lifecycleCovered ? null : _errorMessage,
                ),
              ),
            ),
          ),
        ),
      ],
    );
  }

  Future<void> _authenticate() async {
    if (_authInProgress || !mounted || !ref.read(appLockEnabledProvider)) {
      return;
    }
    setState(() {
      _authInProgress = true;
      _errorMessage = null;
    });
    final strings = context.l10n;
    try {
      final auth = ref.read(biometricAuthenticatorProvider);
      final supported = await auth.isDeviceSupported();
      if (!supported) {
        // Fail closed: never turn App Lock off or reveal content because the
        // device cannot authenticate right now. The person can restore a
        // screen lock in device settings and unlock from the cover.
        if (mounted) {
          setState(() => _errorMessage = strings.appLockNeedsDeviceLock);
        }
        return;
      }
      // local_auth 3.x returns true only on success; everything else (including
      // user cancellation) is signalled via LocalAuthException.
      final authenticated = await auth.authenticate(
        reason: strings.appUnlockReason,
      );
      if (!authenticated) return;
      if (!mounted) return;
      setState(() => _locked = false);
    } on LocalAuthException catch (e) {
      if (!mounted) return;
      switch (e.code) {
        case LocalAuthExceptionCode.userCanceled:
        case LocalAuthExceptionCode.systemCanceled:
        case LocalAuthExceptionCode.timeout:
        case LocalAuthExceptionCode.userRequestedFallback:
          // Recoverable, no-fault outcomes. Leave the cover up with the
          // Unlock button so the user can retry on their own.
          break;
        case LocalAuthExceptionCode.temporaryLockout:
          setState(
            () =>
                _errorMessage = strings.settingsText('appLockTemporaryLockout'),
          );
          break;
        case LocalAuthExceptionCode.biometricLockout:
          setState(
            () =>
                _errorMessage = strings.settingsText('appLockBiometricLockout'),
          );
          break;
        case LocalAuthExceptionCode.biometricHardwareTemporarilyUnavailable:
          // Fail closed: a temporary sensor problem must never unlock or
          // disable App Lock. Keep the cover and let the person retry.
          setState(
            () => _errorMessage = strings.appLockTemporarilyUnavailable,
          );
          break;
        case LocalAuthExceptionCode.noBiometricsEnrolled:
        case LocalAuthExceptionCode.noCredentialsSet:
        case LocalAuthExceptionCode.noBiometricHardware:
          // Fail closed: keep App Lock on and explain how to unlock. Setting
          // a screen lock again lets the device PIN or biometrics through.
          setState(() => _errorMessage = strings.appLockNeedsDeviceLock);
          break;
        default:
          setState(() => _errorMessage = strings.appUnlockFailed);
      }
    } catch (_) {
      if (mounted) {
        setState(() => _errorMessage = strings.appUnlockFailed);
      }
    } finally {
      // Defer clearing the in-progress flag until after the next frame. The
      // `resumed` event that fires when the biometric prompt closes is
      // queued during auth and would otherwise sneak past the guard and
      // re-enter _authenticate(), restarting the loop.
      if (mounted) {
        WidgetsBinding.instance.addPostFrameCallback((_) {
          if (mounted) setState(() => _authInProgress = false);
        });
      }
    }
  }
}

class _PrivacyCover extends StatelessWidget {
  final bool showUnlock;
  final bool unlockBusy;
  final VoidCallback onUnlock;
  final String? message;

  const _PrivacyCover({
    required this.showUnlock,
    required this.unlockBusy,
    required this.onUnlock,
    this.message,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    // Material (not a bare ColoredBox): the cover sits above the app's
    // Scaffolds, so without it text falls back to Flutter's unstyled debug
    // text (large, monospace, underlined).
    return Material(
      color: theme.scaffoldBackgroundColor,
      child: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Semantics(
              label: context.l10n.privacyScreenLabel,
              child: Container(
                width: 96,
                height: 96,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: theme.colorScheme.surface,
                  border: Border.all(color: theme.dividerColor),
                ),
                child: Icon(
                  LineIcons.lock,
                  color: theme.colorScheme.primary,
                  size: 32,
                ),
              ),
            ),
            if (showUnlock) ...[
              const SizedBox(height: 20),
              ElevatedButton(
                onPressed: unlockBusy ? null : onUnlock,
                child: Text(
                  unlockBusy
                      ? context.l10n.unlockingAction
                      : context.l10n.unlockAction,
                ),
              ),
            ],
            if (message != null) ...[
              const SizedBox(height: 16),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 32),
                child: Semantics(
                  liveRegion: true,
                  label: message!,
                  excludeSemantics: true,
                  child: Text(
                    message!,
                    textAlign: TextAlign.center,
                    style: theme.textTheme.bodyMedium?.copyWith(
                      color: context.appColors.textSecondary,
                      height: 1.4,
                    ),
                  ),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

enum _Tab { home, journal, track, erp, insights }

class MobileHome extends ConsumerStatefulWidget {
  /// When set (genuinely new user who just chose a path), the home routes
  /// straight into that activity on first mount instead of teaching navigation.
  final FirstRunPath? firstRunPath;

  const MobileHome({super.key, this.firstRunPath});

  @override
  ConsumerState<MobileHome> createState() => _MobileHomeState();
}

class _MobileHomeState extends ConsumerState<MobileHome> {
  late _Tab _selectedTab = _savedTab();

  // Stable keys the spotlight tour measures — one per tab. The concluding step
  // is centered (target-less), so it needs no key.
  final Map<_Tab, GlobalKey> _tabKeys = {
    for (final tab in _Tab.values) tab: GlobalKey(),
  };
  bool _tourRunning = false;
  bool _analyticsConsentShowing = false;
  late final bool _offerAnalyticsConsentThisSession;

  @override
  void initState() {
    super.initState();
    // A meaningful action may finish by opening a quiet completion sheet. Do
    // not let the analytics choice race that sheet. Eligibility is captured
    // once when Home mounts, so an action recorded later in this session can
    // only make the prompt eligible after the app is opened again.
    _offerAnalyticsConsentThisSession =
        widget.firstRunPath == null &&
        analyticsConsentDecision == AnalyticsConsentDecision.undecided &&
        (mobilePreferences?.getInt(meaningfulActionCountKey) ?? 0) > 0;
    neutralHomeNavigation.addListener(_returnToToday);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _seedDemoData();
      _logTabOpened(_selectedTab);
      final path = widget.firstRunPath;
      if (path != null) _startFirstRun(path);
      if (_offerAnalyticsConsentThisSession) _maybeAskAnalyticsConsent();
    });
  }

  @override
  void dispose() {
    neutralHomeNavigation.removeListener(_returnToToday);
    super.dispose();
  }

  void _returnToToday() {
    if (!mounted || _selectedTab == _Tab.home) return;
    _selectTab(_Tab.home);
  }

  /// Routes a brand-new user straight into the activity they picked on S2, then
  /// (on completion) shows the honest result screen. "Explore" intentionally
  /// does nothing — the user lands on the simplified Today and looks around.
  Future<void> _startFirstRun(FirstRunPath path) async {
    if (path == FirstRunPath.explore) return;
    Telemetry.log('activity.started', {'kind': path.name});
    if (path == FirstRunPath.selfcheck) {
      Telemetry.log('selfcheck.started');
    }
    final result = await _pushFirstRunFlow(path);
    if (!mounted) return;
    if (result is FirstRunActivityResult) {
      await mobilePreferences?.setBool(firstActivityDoneKey, true);
      Telemetry.log('activity.completed', {
        'kind': path.name,
        if (result.intensityBefore != null) 'before': result.intensityBefore,
        if (result.intensityAfter != null) 'after': result.intensityAfter,
      });
      if (path == FirstRunPath.selfcheck) {
        Telemetry.log('selfcheck.completed');
        AppEvents.logFirstSelfCheckCompleted();
      }
      if (!mounted) return;
      // Reflect firstActivityDone on the Today screen (streak, score gating).
      setState(() {});
      await Navigator.of(context).push(
        MaterialPageRoute<void>(
          builder: (_) => FirstRunResultScreen(
            kind: path,
            result: result,
            onDone: () => Navigator.of(context).pop(),
          ),
        ),
      );
    } else {
      Telemetry.log('activity.abandoned', {'kind': path.name});
    }
  }

  Future<Object?> _pushFirstRunFlow(FirstRunPath path) {
    switch (path) {
      case FirstRunPath.urge:
        return Navigator.of(context).push(
          MaterialPageRoute<Object>(
            fullscreenDialog: true,
            builder: (_) => const CompulsionDelayFlow(firstRun: true),
          ),
        );
      case FirstRunPath.journal:
        return Navigator.of(context).push(
          MaterialPageRoute<Object>(
            fullscreenDialog: true,
            builder: (_) => const OcdEventFlow(
              initialType: OcdType.obsession,
              firstRun: true,
            ),
          ),
        );
      case FirstRunPath.erp:
        return Navigator.of(context).push(
          MaterialPageRoute<Object>(
            fullscreenDialog: true,
            builder: (_) =>
                ErpPlanPracticeFlow(plan: _firstRunErpPlan(), firstRun: true),
          ),
        );
      case FirstRunPath.selfcheck:
        return Navigator.of(context).push(
          MaterialPageRoute<Object>(
            fullscreenDialog: true,
            builder: (_) => const YbocsScreen(firstRun: true),
          ),
        );
      case FirstRunPath.explore:
        return Future<Object?>.value();
    }
  }

  /// A zero-config ERP plan for the first-run "practise" path — prefilled from
  /// the gentlest template and a short two-minute window, so the user practises
  /// immediately instead of authoring a plan first.
  ErpExercisePlan _firstRunErpPlan() {
    final template = erpExerciseTemplates.firstWhere(
      (t) => t.id == 'delay_reassurance',
      orElse: () => erpExerciseTemplates.first,
    );
    final now = DateTime.now();
    return ErpExercisePlan(
      exerciseId: template.id,
      exerciseTitle: template.canonicalTitle,
      triggerOrExposure: template.localizedSubtitle(context.l10n),
      fearPrediction: context.l10n.erpFirstRunPrediction,
      preventionCommitment: template
          .localizedQuickCues(context.l10n)
          .join(' · '),
      defaultSeconds: 2 * 60,
      createdAt: now,
      updatedAt: now,
    );
  }

  void _startTour({bool force = false}) {
    if (_tourRunning) return;
    if (!force && (mobilePreferences?.getBool(tabTourSeenKey) ?? false)) return;
    _selectTab(_Tab.home);
    // Let any in-flight transition settle (a Settings pop on replay, or the
    // Home mounting on first run) before measuring/showing the spotlight.
    Future.delayed(const Duration(milliseconds: 350), () {
      if (!mounted || _tourRunning) return;
      _tourRunning = true;
      showSpotlightTour(
        context,
        steps: _buildTourSteps(),
        onFinish: () {
          _tourRunning = false;
          mobilePreferences?.setBool(tabTourSeenKey, true);
        },
        onFinaleCta: () => _openNextStep(RecoveryStep.selfCheck),
      );
    });
  }

  List<TourStep> _buildTourSteps() {
    TourStep tab(_Tab t, String id) {
      final intro = localizedSectionIntro(context.l10n, id)!;
      return TourStep(
        targetKey: _tabKeys[t]!,
        title: intro.title,
        points: intro.points,
        onShow: () => _selectTab(t),
      );
    }

    return [
      tab(_Tab.home, 'today'),
      tab(_Tab.journal, 'journal'),
      tab(_Tab.track, 'track'),
      tab(_Tab.erp, 'recoveryHub'),
      tab(_Tab.insights, 'insights'),
      TourStep(
        title: context.l10n.shellText('tourFinalTitle'),
        points: [context.l10n.shellText('tourFinalBody')],
        ctaLabel: context.l10n.shellText('takeSelfCheck'),
        onShow: () => _selectTab(_Tab.home),
      ),
    ];
  }

  Future<void> _seedDemoData() async {
    final seeded = await DemoSeedService.seedIfNeeded();
    if (!mounted || !seeded) return;
    ref
      ..invalidate(journalProvider)
      ..invalidate(ocdProvider)
      ..invalidate(delaySessionProvider)
      ..invalidate(erpExercisePlanProvider)
      ..invalidate(erpExerciseSessionProvider)
      ..invalidate(exposureHierarchyProvider)
      ..invalidate(exposureStepProvider)
      ..invalidate(responsePreventionProvider)
      ..invalidate(urgeSurfProvider);
  }

  @override
  Widget build(BuildContext context) {
    // Replay requests (from Settings) re-run the tour on the live app.
    ref.listen<int>(tourRequestProvider, (_, _) => _startTour(force: true));

    final today = TodayScreen(
      onJournal: () => _openJournalEditor(context),
      onTrack: () => _openOcdFlow(context),
      onDelay: () => _openDelayFlow(context),
      onErp: _openErpTab,
      onInsights: _openInsightsTab,
      onNextStep: _openNextStep,
      onSettings: () => Navigator.of(
        context,
      ).push(MaterialPageRoute<void>(builder: (_) => const SettingsScreen())),
    );
    final pages = {
      _Tab.home: today,
      _Tab.journal: const JournalScreen(),
      _Tab.track: OcdTrackerScreen(
        onAdd: () => _openOcdFlow(context),
        onDelay: () => _openDelayFlow(context),
      ),
      _Tab.erp: const RecoveryHubScreen(),
      _Tab.insights: const AnalyticsScreen(),
    };

    final textScale = MediaQuery.textScalerOf(context).scale(1);
    final showFab =
        (_selectedTab == _Tab.journal || _selectedTab == _Tab.track) &&
        textScale < 2;
    final reduceMotion = motionDisabled(context);

    return Scaffold(
      body: KeyedSubtree(
        key: const ValueKey('mobile-page-body'),
        child: PageTransitionSwitcher(
          duration: AppMotion.medium,
          reverse: false,
          transitionBuilder: (child, primary, secondary) {
            if (motionDisabled(context)) return child;
            return FadeThroughTransition(
              animation: primary,
              secondaryAnimation: secondary,
              fillColor: Colors.transparent,
              child: child,
            );
          },
          child: KeyedSubtree(
            key: ValueKey(_selectedTab.name),
            child: pages[_selectedTab]!,
          ),
        ),
      ),
      floatingActionButtonLocation: FloatingActionButtonLocation.endFloat,
      floatingActionButton: AnimatedSlide(
        offset: showFab ? Offset.zero : const Offset(0, 1.6),
        duration: reduceMotion ? Duration.zero : AppMotion.medium,
        curve: Curves.easeOutCubic,
        child: AnimatedOpacity(
          opacity: showFab ? 1 : 0,
          duration: reduceMotion
              ? Duration.zero
              : const Duration(milliseconds: 220),
          child: IgnorePointer(
            ignoring: !showFab,
            child: _FloatingPenButton(
              icon: _selectedTab == _Tab.track
                  ? Icons.add_rounded
                  : LineIcons.penNib,
              semanticLabel: _selectedTab == _Tab.track
                  ? context.l10n.trackerEmptyAction
                  : context.l10n.journalNewEntryAction,
              onTap: switch (_selectedTab) {
                _Tab.journal => () => _openJournalEditor(context),
                _Tab.track => () => _openOcdFlow(context),
                _ => () => _showAddSheet(context),
              },
            ),
          ),
        ),
      ),
      bottomNavigationBar: SafeArea(
        key: const ValueKey('mobile-bottom-navigation'),
        top: false,
        minimum: const EdgeInsets.fromLTRB(20, 0, 20, 8),
        child: _FloatingTabBar(
          selectedTab: _selectedTab,
          tabKeys: _tabKeys,
          onSelected: (tab) {
            if (tab == _selectedTab) return;
            _selectTab(tab);
          },
        ),
      ),
    );
  }

  Future<void> _maybeAskAnalyticsConsent() async {
    if (_analyticsConsentShowing ||
        analyticsConsentDecision != AnalyticsConsentDecision.undecided) {
      return;
    }
    final actionName = mobilePreferences?.getString(lastMeaningfulActionKey);
    final action = MeaningfulAction.values.firstWhere(
      (value) => value.name == actionName,
      orElse: () => MeaningfulAction.journal,
    );
    _analyticsConsentShowing = true;
    await Future<void>.delayed(const Duration(milliseconds: 450));
    if (!mounted ||
        analyticsConsentDecision != AnalyticsConsentDecision.undecided) {
      _analyticsConsentShowing = false;
      return;
    }
    final strings = context.l10n;
    final share = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: Text(strings.analyticsPromptTitle),
        content: Text(strings.analyticsPromptBody),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: Text(strings.notNowAction),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext, true),
            child: Text(strings.shareAnonymousUsageAction),
          ),
        ],
      ),
    );
    _analyticsConsentShowing = false;
    try {
      if (share == true) {
        await mobilePreferences?.setString(
          analyticsConsentDecisionKey,
          AnalyticsConsentDecision.granted.name,
        );
        await ref.read(usageAnalyticsEnabledProvider.notifier).setEnabled(true);
        await usageAnalytics.setCollectionEnabled(true);
        AppEvents.logAnalyticsConsentGranted(action);
        await usageAnalytics.flush();
      } else {
        await mobilePreferences?.setString(
          analyticsConsentDecisionKey,
          AnalyticsConsentDecision.declined.name,
        );
        await ref
            .read(usageAnalyticsEnabledProvider.notifier)
            .setEnabled(false);
        await usageAnalytics.setCollectionEnabled(false);
      }
    } catch (_) {
      await mobilePreferences?.setString(
        analyticsConsentDecisionKey,
        AnalyticsConsentDecision.undecided.name,
      );
      await ref.read(usageAnalyticsEnabledProvider.notifier).setEnabled(false);
      await usageAnalytics.setCollectionEnabled(false).catchError((_) {});
      if (mounted) {
        showAppSnackBar(
          context,
          strings.settingsText('analyticsChangeFailed'),
          type: ToastType.error,
        );
      }
    }
  }

  void _openJournalEditor(BuildContext context) {
    if (_selectedTab != _Tab.journal) AppEvents.logJournalOpened();
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => JournalEntryEditor(date: DateTime.now()),
      ),
    );
  }

  void _openOcdFlow(
    BuildContext context, {
    OcdType initialType = OcdType.obsession,
  }) {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        fullscreenDialog: true,
        builder: (_) => OcdEventFlow(initialType: initialType),
      ),
    );
  }

  void _openDelayFlow(BuildContext context) {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        fullscreenDialog: true,
        builder: (_) => const CompulsionDelayFlow(),
      ),
    );
  }

  void _openErpTab() {
    if (_selectedTab == _Tab.erp) return;
    _selectTab(_Tab.erp);
  }

  void _openInsightsTab() {
    if (_selectedTab == _Tab.insights) return;
    _selectTab(_Tab.insights);
  }

  /// Deep-links the Today screen's "Your next step" card straight to the right
  /// tool. Pro-only steps are only ever recommended to Pro users (see
  /// [AnalyticsService.buildNextStep]); the requirePro guards are defensive.
  void _openNextStep(RecoveryStep step) {
    switch (step) {
      case RecoveryStep.selfCheck:
        Navigator.of(context).push(
          MaterialPageRoute<void>(
            fullscreenDialog: true,
            builder: (_) => const YbocsScreen(),
          ),
        );
      case RecoveryStep.buildHierarchy:
        if (!requirePro(
          context,
          ref,
          entryPoint: ProEntryPoint.exposureHierarchy,
        )) {
          return;
        }
        Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => const ExposureHierarchyScreen(),
          ),
        );
      case RecoveryStep.dailyPractice:
        AppEvents.logErpOpened();
        Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => const ErpExercisesScreen(showBack: true),
          ),
        );
      case RecoveryStep.reflect:
        if (!requirePro(
          context,
          ref,
          entryPoint: ProEntryPoint.reflectionJournal,
        )) {
          return;
        }
        Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => const ExposureReflectionScreen(),
          ),
        );
      case RecoveryStep.journal:
        _openJournalEditor(context);
    }
  }

  void _selectTab(_Tab tab) {
    mobilePreferences?.setString(mobileSelectedTabKey, tab.name);
    _logTabOpened(tab);
    setState(() => _selectedTab = tab);
  }

  void _logTabOpened(_Tab tab) {
    switch (tab) {
      case _Tab.journal:
        AppEvents.logJournalOpened();
      case _Tab.insights:
        AppEvents.logInsightsOpened();
      case _Tab.home:
      case _Tab.track:
      case _Tab.erp:
        break;
    }
  }

  _Tab _savedTab() {
    final saved = mobilePreferences?.getString(mobileSelectedTabKey);
    return _Tab.values.firstWhere(
      (tab) => tab.name == saved,
      orElse: () => _Tab.home,
    );
  }

  void _showAddSheet(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      backgroundColor: Colors.transparent,
      isScrollControlled: true,
      builder: (context) => _ActionSheet(
        onJournal: () {
          Navigator.pop(context);
          _openJournalEditor(context);
        },
        onOcd: () {
          Navigator.pop(context);
          _openOcdFlow(context);
        },
        onDelay: () {
          Navigator.pop(context);
          _openDelayFlow(context);
        },
        onErp: () {
          Navigator.pop(context);
          _openErpTab();
        },
      ),
    );
  }
}

class _FloatingTabBar extends StatelessWidget {
  final _Tab selectedTab;
  final Map<_Tab, GlobalKey> tabKeys;
  final ValueChanged<_Tab> onSelected;

  const _FloatingTabBar({
    required this.selectedTab,
    required this.tabKeys,
    required this.onSelected,
  });

  @override
  Widget build(BuildContext context) {
    final textScale = MediaQuery.textScalerOf(context).scale(1);
    final compactTextScale = textScale.clamp(1.0, 1.5).toDouble();
    final items = [
      _DockTabSpec(
        tab: _Tab.home,
        icon: LineIcons.home,
        label: context.l10n.navToday,
      ),
      _DockTabSpec(
        tab: _Tab.journal,
        icon: LineIcons.bookOpen,
        label: context.l10n.navJournal,
      ),
      _DockTabSpec(
        tab: _Tab.track,
        icon: LineIcons.bullseye,
        label: context.l10n.navTrack,
      ),
      _DockTabSpec(
        tab: _Tab.erp,
        icon: Icons.self_improvement_rounded,
        label: context.l10n.navRecovery,
      ),
      _DockTabSpec(
        tab: _Tab.insights,
        icon: LineIcons.barChart,
        label: context.l10n.navInsights,
      ),
    ];
    return LiquidGlass(
      borderRadius: 28,
      tint: context.appColors.card,
      opacity: 0.58,
      blurSigma: 22,
      saturation: 1.25,
      shadows: [
        BoxShadow(
          color: Colors.black.withValues(alpha: 0.30),
          blurRadius: 30,
          offset: const Offset(0, 14),
        ),
      ],
      child: SizedBox(
        height: 74 + ((compactTextScale - 1) * 20),
        child: ClipRRect(
          borderRadius: BorderRadius.circular(28),
          child: Row(
            children: [
              for (final item in items)
                _SegmentTabItem(
                  spec: item,
                  active: selectedTab == item.tab,
                  measureKey: tabKeys[item.tab],
                  onTap: () => onSelected(item.tab),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

class _FloatingPenButton extends StatelessWidget {
  final VoidCallback onTap;
  final IconData icon;
  final String semanticLabel;

  const _FloatingPenButton({
    required this.onTap,
    this.icon = LineIcons.penNib,
    this.semanticLabel = 'Add entry',
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final reduceMotion = motionDisabled(context);

    return Semantics(
      button: true,
      label: semanticLabel,
      child: PressScale(
        onTap: onTap,
        scale: 0.9,
        child: LiquidGlass(
          circle: true,
          tint: theme.colorScheme.primary,
          blurSigma: 18,
          shadows: [
            BoxShadow(
              color: Colors.black.withValues(alpha: 0.28),
              blurRadius: 18,
              offset: const Offset(0, 8),
            ),
            BoxShadow(
              color: theme.colorScheme.primary.withValues(alpha: 0.25),
              blurRadius: 16,
              offset: const Offset(0, 4),
            ),
          ],
          child: SizedBox(
            width: 52,
            height: 52,
            child: Center(
              child: AnimatedSwitcher(
                duration: reduceMotion
                    ? Duration.zero
                    : const Duration(milliseconds: 260),
                switchInCurve: Curves.easeOutBack,
                switchOutCurve: Curves.easeInCubic,
                transitionBuilder: (child, animation) => ScaleTransition(
                  scale: animation,
                  child: FadeTransition(opacity: animation, child: child),
                ),
                child: Icon(
                  icon,
                  key: ValueKey(icon.codePoint),
                  color: theme.colorScheme.onPrimary,
                  size: 26,
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _DockTabSpec {
  final _Tab tab;
  final IconData icon;
  final String label;

  const _DockTabSpec({
    required this.tab,
    required this.icon,
    required this.label,
  });
}

class _SegmentTabItem extends StatelessWidget {
  final _DockTabSpec spec;
  final bool active;
  final GlobalKey? measureKey;
  final VoidCallback onTap;

  const _SegmentTabItem({
    required this.spec,
    required this.active,
    required this.measureKey,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final inactiveColor = context.appColors.textSecondary;
    final activeColor = theme.colorScheme.primary;
    final textScale = MediaQuery.textScalerOf(context).scale(1);
    final compactTextScale = textScale.clamp(1.0, 1.5).toDouble();
    final activeBackground = activeColor.withValues(alpha: 0.14);
    final duration = motionDisabled(context)
        ? Duration.zero
        : const Duration(milliseconds: 240);

    return Expanded(
      child: Tooltip(
        message: spec.label,
        child: Semantics(
          button: true,
          selected: active,
          label: spec.label,
          child: PressScale(
            scale: 0.96,
            onTap: onTap,
            child: SizedBox.expand(
              key: measureKey,
              child: Stack(
                children: [
                  Positioned.fill(
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(4, 5, 4, 5),
                      child: AnimatedContainer(
                        duration: duration,
                        curve: Curves.easeOutCubic,
                        decoration: BoxDecoration(
                          color: active ? activeBackground : Colors.transparent,
                          borderRadius: BorderRadius.circular(20),
                          border: active
                              ? Border.all(
                                  color: activeColor.withValues(alpha: 0.10),
                                )
                              : null,
                        ),
                      ),
                    ),
                  ),
                  AnimatedPositioned(
                    duration: duration,
                    curve: Curves.easeOutCubic,
                    top: 0,
                    left: active ? 18 : 28,
                    right: active ? 18 : 28,
                    height: 3,
                    child: AnimatedOpacity(
                      opacity: active ? 1 : 0,
                      duration: duration,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          color: activeColor,
                          borderRadius: const BorderRadius.vertical(
                            bottom: Radius.circular(999),
                          ),
                        ),
                      ),
                    ),
                  ),
                  Center(
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(4, 9, 4, 6),
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          AnimatedScale(
                            scale: active ? 1.05 : 1,
                            duration: duration,
                            curve: Curves.easeOutCubic,
                            child: Icon(
                              spec.icon,
                              size: 23,
                              color: active ? activeColor : inactiveColor,
                            ),
                          ),
                          const SizedBox(height: 5),
                          FittedBox(
                            fit: BoxFit.scaleDown,
                            child: AnimatedDefaultTextStyle(
                              duration: duration,
                              curve: Curves.easeOutCubic,
                              style: TextStyle(
                                color: active ? activeColor : inactiveColor,
                                fontSize: 10.5,
                                fontWeight: active
                                    ? FontWeight.w900
                                    : FontWeight.w700,
                              ),
                              child: Text(
                                spec.label,
                                maxLines: 1,
                                softWrap: false,
                                textScaler: TextScaler.linear(compactTextScale),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _ActionSheet extends StatelessWidget {
  final VoidCallback onJournal;
  final VoidCallback onOcd;
  final VoidCallback onDelay;
  final VoidCallback onErp;

  const _ActionSheet({
    required this.onJournal,
    required this.onOcd,
    required this.onDelay,
    required this.onErp,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return SafeArea(
      child: ConstrainedBox(
        constraints: BoxConstraints(
          maxHeight: MediaQuery.sizeOf(context).height * 0.88,
        ),
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: LiquidGlass(
            borderRadius: 28,
            shadows: [
              BoxShadow(
                color: Colors.black.withValues(alpha: 0.30),
                blurRadius: 30,
                offset: const Offset(0, 12),
              ),
            ],
            child: SingleChildScrollView(
              padding: const EdgeInsets.fromLTRB(20, 12, 20, 20),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Center(
                    child: ExcludeSemantics(
                      child: Container(
                        width: 42,
                        height: 4,
                        decoration: BoxDecoration(
                          color: theme.dividerColor,
                          borderRadius: BorderRadius.circular(100),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 22),
                  FadeSlideIn(
                    duration: AppMotion.medium,
                    offset: AppMotion.smallOffset,
                    child: Semantics(
                      header: true,
                      child: Text(
                        context.l10n.shellText('addPrompt'),
                        style: theme.textTheme.titleLarge?.copyWith(
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  FadeSlideIn(
                    delay: const Duration(milliseconds: 40),
                    duration: AppMotion.medium,
                    offset: AppMotion.smallOffset,
                    child: _SheetAction(
                      icon: LineIcons.penNib,
                      title: context.l10n.shellText('addJournal'),
                      onTap: onJournal,
                    ),
                  ),
                  const SizedBox(height: 10),
                  FadeSlideIn(
                    delay: const Duration(milliseconds: 80),
                    duration: AppMotion.medium,
                    offset: AppMotion.smallOffset,
                    child: _SheetAction(
                      icon: LineIcons.bullseye,
                      title: context.l10n.shellText('addOcd'),
                      onTap: onOcd,
                    ),
                  ),
                  const SizedBox(height: 10),
                  FadeSlideIn(
                    delay: const Duration(milliseconds: 120),
                    duration: AppMotion.medium,
                    offset: AppMotion.smallOffset,
                    child: _SheetAction(
                      icon: Icons.self_improvement_rounded,
                      title: context.l10n.shellText('addErp'),
                      onTap: onErp,
                    ),
                  ),
                  const SizedBox(height: 10),
                  FadeSlideIn(
                    delay: const Duration(milliseconds: 160),
                    duration: AppMotion.medium,
                    offset: AppMotion.smallOffset,
                    child: _SheetAction(
                      icon: LineIcons.hourglassHalf,
                      title: context.l10n.shellText('addDelay'),
                      onTap: onDelay,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _SheetAction extends StatelessWidget {
  final IconData icon;
  final String title;
  final VoidCallback onTap;

  const _SheetAction({
    required this.icon,
    required this.title,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final fill = context.appColors.input;
    final textColor = context.appColors.textPrimary;

    return Semantics(
      button: true,
      label: title,
      child: ExcludeSemantics(
        child: PressScale(
          onTap: onTap,
          child: Container(
            constraints: const BoxConstraints(minHeight: 44),
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(
              color: fill,
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: theme.dividerColor),
            ),
            child: Row(
              children: [
                Icon(icon, color: theme.colorScheme.primary),
                const SizedBox(width: 14),
                Expanded(
                  child: Text(
                    title,
                    style: theme.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                      color: textColor,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
