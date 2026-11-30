import 'dart:async';

import 'package:flutter/foundation.dart'
    show TargetPlatform, defaultTargetPlatform, kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_quill/flutter_quill.dart'
    show FlutterQuillLocalizations;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:intl/intl.dart';

import 'app_preferences.dart';
import 'desktop/onboarding.dart';
import 'desktop/shell.dart';
import 'l10n/app_language.dart';
import 'l10n/app_localizations.dart';
import 'mobile/main_shell.dart';
import 'services/app_events.dart';
import 'services/material_file_store.dart';
import 'services/notification_service.dart';
import 'services/pro_service.dart';
import 'services/review_prompt.dart';
import 'services/telemetry.dart';
import 'services/usage_analytics.dart';
import 'theme/app_theme.dart';
import 'widgets/app_snack_bar.dart';
import 'widgets/platform.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Android 15+ enforces edge-to-edge for apps targeting API 35 or newer.
  // Opt in explicitly so older Android versions exercise the same inset
  // behavior and the UI does not change at an OS-version boundary.
  if (!kIsWeb && defaultTargetPlatform == TargetPlatform.android) {
    await SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  }

  GoogleFonts.config.allowRuntimeFetching = false;

  await initAppPreferences();
  final startupLanguage =
      AppLanguage.fromPreference(
        appPreferences?.getString(languagePreferenceKey),
      ) ??
      AppLanguage.english;
  final startupLocale = resolveEffectiveLocale(
    startupLanguage,
    WidgetsBinding.instance.platformDispatcher.locales,
  );
  final startupStrings = await AppLocalizations.delegate.load(startupLocale);
  await initUsageAnalytics();
  // Order matters: recordSessionStart anchors the install day, and first_open
  // must be attributable to that same first session.
  await Telemetry.recordSessionStart();
  AppEvents.logFirstOpen();

  if (!kIsDesktop) {
    // Remove recordings an interrupted session left in the temporary folder.
    unawaited(MaterialFileStore.sweepRecordingScratch());
    await ReviewPromptService.recordSessionStart();
    await NotificationService.init(strings: startupStrings);
    // Re-arm the saved reminder so it survives app updates and reinstalls of
    // the schedule (the OS clears pending notifications on app upgrade).
    if (appPreferences?.getBool(reminderEnabledKey) ?? false) {
      await NotificationService.scheduleDailyReminder(
        TimeOfDay(
          hour:
              appPreferences?.getInt(reminderHourKey) ??
              NotificationService.defaultHour,
          minute:
              appPreferences?.getInt(reminderMinuteKey) ??
              NotificationService.defaultMinute,
        ),
        strings: startupStrings,
      );
    }
    final hasStarted = appPreferences?.getBool(hasStartedKey) ?? false;
    final releaseSeen =
        appPreferences?.getString(lastSeenReleaseKey) == currentReleaseId;
    final releaseScheduled =
        appPreferences?.getString(releaseAnnouncementScheduledKey) ==
        currentReleaseId;
    final canUseExistingReminderPermission =
        appPreferences?.getBool(reminderEnabledKey) ?? false;
    if (hasStarted &&
        !releaseSeen &&
        !releaseScheduled &&
        canUseExistingReminderPermission) {
      await NotificationService.scheduleUpdateAnnouncement(
        DateTime.now().add(const Duration(hours: 6)),
        strings: startupStrings,
      );
      await appPreferences?.setString(
        releaseAnnouncementScheduledKey,
        currentReleaseId,
      );
    }
  } else {
    // Desktop: notifications (macOS) + review session for later settings/polish.
    await ReviewPromptService.recordSessionStart();
    await NotificationService.init(strings: startupStrings);
    if (appPreferences?.getBool(reminderEnabledKey) ?? false) {
      await NotificationService.scheduleDailyReminder(
        TimeOfDay(
          hour:
              appPreferences?.getInt(reminderHourKey) ??
              NotificationService.defaultHour,
          minute:
              appPreferences?.getInt(reminderMinuteKey) ??
              NotificationService.defaultMinute,
        ),
        strings: startupStrings,
      );
    }
  }

  ProService.init();

  runApp(const ProviderScope(child: PatternsApp()));
}

class PatternsApp extends ConsumerWidget {
  const PatternsApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final appearance = ref.watch(appearanceProvider);
    final language = ref.watch(languageProvider);
    final mobileThemeMode = switch (appearance) {
      AppAppearance.system => ThemeMode.system,
      AppAppearance.light => ThemeMode.light,
      AppAppearance.dark => ThemeMode.dark,
    };
    return MaterialApp(
      onGenerateTitle: (context) => AppLocalizations.of(context).appTitle,
      debugShowCheckedModeBanner: false,
      theme: kIsDesktop ? AppTheme.darkTheme : AppTheme.mobileLightTheme,
      darkTheme: kIsDesktop ? AppTheme.darkTheme : AppTheme.mobileDarkTheme,
      themeMode: kIsDesktop ? ThemeMode.dark : mobileThemeMode,
      scaffoldMessengerKey: rootScaffoldMessengerKey,
      localizationsDelegates: const [
        AppLocalizations.delegate,
        FlutterQuillLocalizations.delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      supportedLocales: enabledAppLocales,
      locale: localeOverrideForBuild(language),
      localeListResolutionCallback: (preferredLocales, supportedLocales) =>
          localeOverrideForBuild(language) ??
          resolveSystemLocale(preferredLocales),
      navigatorKey: kIsDesktop
          ? desktopRootNavigatorKey
          : mobileRootNavigatorKey,
      builder: (context, child) {
        // Existing DateFormat/NumberFormat call sites that do not pass a
        // locale still follow language changes, including system changes.
        Intl.defaultLocale = Localizations.localeOf(context).toLanguageTag();
        return kIsDesktop
            ? child ?? const SizedBox.shrink()
            : MobileAppFrame(child: child);
      },
      home: kIsDesktop ? const DesktopRoot() : const MobileShell(),
    );
  }
}
