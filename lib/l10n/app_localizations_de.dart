// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for German (`de`).
class AppLocalizationsDe extends AppLocalizations {
  AppLocalizationsDe([String locale = 'de']) : super(locale);

  @override
  String get appTitle => 'Patterns';

  @override
  String get settingsTitle => 'Einstellungen';

  @override
  String get settingsDataSection => 'Daten';

  @override
  String get settingsExportDataTitle => 'Daten exportieren';

  @override
  String get settingsExportDataSubtitle =>
      'Ihre Einträge in einer lokalen ZIP-Sicherung speichern';

  @override
  String get settingsImportDataTitle => 'Daten importieren';

  @override
  String get settingsImportDataSubtitle =>
      'Einträge aus einer ZIP- oder JSON-Sicherung wiederherstellen';

  @override
  String get settingsRemindersSection => 'Erinnerungen';

  @override
  String get settingsDailyReminderTitle => 'Tägliche Erinnerung';

  @override
  String settingsDailyReminderAt(String time) {
    return 'Eine sanfte Erinnerung um $time';
  }

  @override
  String get settingsDailyReminderOff =>
      'Eine sanfte tägliche Erinnerung zum Einchecken';

  @override
  String get settingsReminderTimeTitle => 'Erinnerungszeit';

  @override
  String get settingsPrivacySection => 'Datenschutz';

  @override
  String get settingsPrivacySafetySubtitle =>
      'Wie Ihre lokalen Daten behandelt werden';

  @override
  String get settingsAnalyticsTitle => 'Anonyme Nutzungsanalyse teilen';

  @override
  String get settingsAnalyticsSubtitle =>
      'Nur Ereignisse zur Funktionsnutzung teilen. Persönliche Daten zur Zwangsstörung werden nie einbezogen.';

  @override
  String get settingsAppLockTitle => 'App-Sperre';

  @override
  String get settingsAppLockSubtitle =>
      'Beim erneuten Öffnen von Patterns die Gerätesperre verlangen';

  @override
  String get settingsWipeTitle => 'Alle Daten löschen';

  @override
  String get settingsWipeSubtitle =>
      'Lokale Einträge löschen und App-Einstellungen zurücksetzen';

  @override
  String get settingsProSection => 'Patterns Pro';

  @override
  String get settingsProActiveTitle => 'Patterns Pro ist aktiv';

  @override
  String get settingsProActiveSubtitle =>
      'Alle Selbsthilfeübungen sind freigeschaltet. Vielen Dank.';

  @override
  String get settingsUnlockProTitle => 'Patterns Pro freischalten';

  @override
  String get settingsUnlockProSubtitle =>
      'Einmalige Freischaltung aller Selbsthilfeübungen';

  @override
  String get settingsRestorePurchasesTitle => 'Käufe wiederherstellen';

  @override
  String get settingsRestorePurchasesSubtitle =>
      'Eine frühere Patterns-Pro-Freischaltung wiederherstellen';

  @override
  String get settingsRestoreHint =>
      'Pro schon gekauft? Melde dich im App Store mit dem Apple Account an, mit dem du gekauft hast, und tippe dann auf „Käufe wiederherstellen“.';

  @override
  String get feedbackMessagePlaceholder => 'Deine Nachricht';

  @override
  String get feedbackEmailLabel => 'Deine E-Mail (optional, für eine Antwort)';

  @override
  String get feedbackPrivacyNote =>
      'Wird per E-Mail an den Entwickler gesendet. Lass alles weg, was privat bleiben soll.';

  @override
  String get feedbackSendAction => 'Senden';

  @override
  String get feedbackSent => 'Danke! Deine Nachricht wurde gesendet.';

  @override
  String get feedbackOffline =>
      'Du bist offline. Deine Nachricht ist gespeichert.';

  @override
  String get feedbackConnectionFailed =>
      'Senden fehlgeschlagen. Prüfe deine Verbindung.';

  @override
  String get feedbackRateLimited => 'Bitte warte ein paar Minuten.';

  @override
  String get feedbackServerFailed =>
      'Senden fehlgeschlagen. Versuche es später erneut.';

  @override
  String get feedbackEmailInvalid => 'Prüfe die E-Mail-Adresse.';

  @override
  String get settingsRedeemCodeTitle => 'Code einlösen';

  @override
  String get settingsRedeemCodeSubtitle =>
      'Patterns Pro mit einem Angebotscode freischalten';

  @override
  String get settingsRedeemCodeFailed =>
      'Die Codeeinlösung konnte nicht geöffnet werden. Bitte versuchen Sie es erneut.';

  @override
  String get settingsVersionLabel => 'Version';

  @override
  String get settingsHelpSection => 'Hilfe';

  @override
  String get settingsReplayTourTitle => 'App-Tour wiederholen';

  @override
  String get settingsReplayTourSubtitle =>
      'Noch einmal ansehen, was die einzelnen Tabs tun';

  @override
  String get settingsShowWelcomeTitle => 'Willkommensseiten anzeigen';

  @override
  String get settingsShowWelcomeSubtitle =>
      'Die Einführung beim nächsten Öffnen von Patterns anzeigen';

  @override
  String get settingsFeedbackSection => 'Feedback';

  @override
  String get settingsRateTitle => 'Patterns bewerten';

  @override
  String get settingsRateSubtitle => 'Teilen Sie Ihre Meinung im Store';

  @override
  String get settingsSendFeedbackTitle => 'Feedback senden';

  @override
  String get settingsSendFeedbackSubtitle =>
      'Teilen Sie eine Idee oder melden Sie ein Problem';

  @override
  String get appearanceTitle => 'Darstellung';

  @override
  String get appearanceSystem => 'System';

  @override
  String get appearanceLight => 'Hell';

  @override
  String get appearanceDark => 'Dunkel';

  @override
  String get languageTitle => 'Sprache';

  @override
  String get languageSubtitle => 'Wählen Sie die Sprache für Patterns';

  @override
  String get calmInsightsTitle => 'Sachliche Einblicke';

  @override
  String get calmInsightsSubtitle =>
      'Blendet Serien und berechnete Werte aus. Ihre erfassten Daten bleiben verfügbar.';

  @override
  String get calmRecentActivityTitle => 'Ihre letzten Aktivitäten';

  @override
  String get calmNoRecentActivity =>
      'In den letzten 7 Tagen wurde nichts erfasst. Dieser Bereich ist bereit, wenn Sie ihn brauchen.';

  @override
  String calmJournalActivity(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Tagebucheinträge',
      one: '1 Tagebucheintrag',
    );
    return '$_temp0';
  }

  @override
  String calmTrackedActivity(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count erfasste Momente',
      one: '1 erfasster Moment',
    );
    return '$_temp0';
  }

  @override
  String calmDelayActivity(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count aufgeschobene Zwangshandlungen',
      one: '1 aufgeschobene Zwangshandlung',
    );
    return '$_temp0';
  }

  @override
  String calmErpActivity(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count ERP-Übungen',
      one: '1 ERP-Übung',
    );
    return '$_temp0';
  }

  @override
  String calmExposureActivity(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count abgeschlossene Expositionen',
      one: '1 abgeschlossene Exposition',
    );
    return '$_temp0';
  }

  @override
  String get recoveryMetricsTitle => 'Übungsaktivität';

  @override
  String get recoveryMetricsTeaserTitle => 'Ihre Übungsaktivität im Überblick';

  @override
  String get recoveryMetricsCalmTeaserBody =>
      'Sehen Sie Expositionen, Übungseinheiten und erfasste Veränderungen des Drangs aus Ihren ERP-Werkzeugen. Mit Patterns Pro freischalten.';

  @override
  String get recoveryMetricsDetailedTeaserBody =>
      'Sehen Sie Übungsserien, abgeschlossene Expositionen und erfasste Veränderungen des Drangs aus Ihren ERP-Werkzeugen. Mit Patterns Pro freischalten.';

  @override
  String get recoveryMetricsUnlockPro => 'Patterns Pro freischalten';

  @override
  String get recoveryMetricsEmptyTitle => 'Ihre Übungsaktivität erscheint hier';

  @override
  String get recoveryMetricsCalmEmptyBody =>
      'Üben Sie einen Aufschub, eine ERP-Einheit oder einen Expositionsschritt, um hier sachliche Aktivitätszahlen zu sehen.';

  @override
  String get recoveryMetricsDetailedEmptyBody =>
      'Üben Sie einen Aufschub, eine ERP-Einheit oder einen Expositionsschritt, um Ihren Aktivitätsverlauf und Ihre Übungsserie aufzubauen.';

  @override
  String get recoveryMetricsExposuresDone => 'Expositionen abgeschlossen';

  @override
  String get recoveryMetricsSessionsPracticed => 'Einheiten geübt';

  @override
  String get recoveryMetricsAverageUrgeDrop =>
      'Durchschnittliche erfasste Drangänderung';

  @override
  String get recoveryMetricsThisWeek => 'Diese Woche';

  @override
  String recoveryMetricsDayStreak(int days) {
    String _temp0 = intl.Intl.pluralLogic(
      days,
      locale: localeName,
      other: '$days Tage Serie',
      one: '1 Tag Serie',
    );
    return '$_temp0';
  }

  @override
  String get systemDefault => 'Systemstandard';

  @override
  String get cancelAction => 'Abbrechen';

  @override
  String get doneAction => 'Fertig';

  @override
  String get doneForNowAction => 'Für den Moment fertig';

  @override
  String get completionSavedTitle => 'Gespeichert';

  @override
  String get completionPracticeTitle => 'Übung erfasst';

  @override
  String get completionJournalBody =>
      'Ihr Tagebucheintrag wurde auf diesem Gerät gespeichert.';

  @override
  String get completionTrackedBody =>
      'Der erfasste Moment wurde auf diesem Gerät gespeichert.';

  @override
  String get completionTrackedUpdatedBody =>
      'Der erfasste Moment wurde aktualisiert.';

  @override
  String get completionDelayBody =>
      'Ihre Übung zum Aufschieben einer Zwangshandlung wurde erfasst.';

  @override
  String get completionErpBody => 'Ihre ERP-Übung wurde erfasst.';

  @override
  String get notificationOpenAction => 'Mitteilung öffnen';

  @override
  String get dailyReminderChannelName => 'Tägliche Erinnerung';

  @override
  String get dailyReminderChannelDescription =>
      'Eine sanfte tägliche Erinnerung für einen Moment mit Patterns.';

  @override
  String get dailyReminderTitle => 'Ein ruhiger Moment';

  @override
  String get dailyReminderBody =>
      'Nehmen Sie sich einen behutsamen Moment mit Patterns, wenn Sie bereit sind.';

  @override
  String get practiceTimerChannelName => 'Übungs-Timer';

  @override
  String get practiceTimerChannelDescription =>
      'Ein sanfter Hinweis, wenn ein zeitlich begrenztes Übungsfenster endet.';

  @override
  String get appUpdatesChannelName => 'App-Aktualisierungen';

  @override
  String get appUpdatesChannelDescription =>
      'Gelegentliche Hinweise auf wichtige neue Selbsthilfeübungen in Patterns.';

  @override
  String get updateAnnouncementTitle => 'Neue Selbsthilfeübungen in Patterns';

  @override
  String get updateAnnouncementBody =>
      'Neue Selbsthilfeübungen, sachliche Aktivitätszusammenfassungen und eine ruhigere Startseite sind verfügbar.';

  @override
  String get practiceWindowCompleteTitle => 'Übungszeit beendet';

  @override
  String get practiceWindowCompleteBody =>
      'Nehmen Sie sich einen Moment, um wahrzunehmen, was geschehen ist.';

  @override
  String get erpWindowCompleteTitle => 'ERP-Übungszeit beendet';

  @override
  String get erpWindowCompleteBody =>
      'Nehmen Sie sich einen Moment, um über das Geschehene nachzudenken.';

  @override
  String get navToday => 'Heute';

  @override
  String get navHome => 'Start';

  @override
  String get navJournal => 'Tagebuch';

  @override
  String get navTrack => 'Erfassen';

  @override
  String get navTracker => 'Tracker';

  @override
  String get navRecovery => 'Übungen';

  @override
  String get navInsights => 'Einblicke';

  @override
  String get navSettings => 'Einstellungen';

  @override
  String get exportReportTitle => 'Bericht exportieren';

  @override
  String get exportReportDescription =>
      'Speichern Sie einen gemeinsamen PDF-Bericht aus Tagebuch, Zwangsprotokoll und Einblicken. Sie entscheiden, wo Sie ihn speichern und ob Sie ihn teilen.';

  @override
  String get exportTimeWindow => 'Zeitraum';

  @override
  String get exportStart => 'Start';

  @override
  String get exportEnd => 'Ende';

  @override
  String get exportIncludeSections => 'Abschnitte einschließen';

  @override
  String get exportAnalyticsSummary => 'Analyseübersicht';

  @override
  String get exportJournalEntries => 'Tagebucheinträge';

  @override
  String get exportOcdEvents => 'Zwangsmomente';

  @override
  String get exportYbocsSelfChecks => 'Y-BOCS-Selbstchecks';

  @override
  String exportEntrySummary(int total, int journal, int ocd, int selfChecks) {
    String _temp0 = intl.Intl.pluralLogic(
      total,
      locale: localeName,
      other: '$total Einträge',
      one: '1 Eintrag',
      zero: 'Keine Einträge',
    );
    String _temp1 = intl.Intl.pluralLogic(
      selfChecks,
      locale: localeName,
      other: '$selfChecks Selbstchecks',
      one: '1 Selbstcheck',
    );
    return '$_temp0 in diesem Zeitraum ($journal Tagebuch, $ocd Zwangsmomente, $_temp1)';
  }

  @override
  String get exportLargeReport =>
      'Dieser Bericht ist groß und die Erstellung kann einen Moment dauern.';

  @override
  String get exportPrivacyWarning =>
      'Dadurch entsteht ein unverschlüsseltes PDF. Speichern Sie es an einem privaten Ort.';

  @override
  String get exportSavePdf => 'PDF speichern';

  @override
  String get exportSelectSectionError =>
      'Wählen Sie mindestens einen Abschnitt für den Export.';

  @override
  String get exportNoEntriesError =>
      'Keine Einträge entsprechen diesem Zeitraum und dieser Auswahl.';

  @override
  String get exportReportSaved => 'Bericht gespeichert';

  @override
  String get exportReportFailed => 'Bericht konnte nicht erstellt werden';

  @override
  String get rangeSevenDays => '7 T';

  @override
  String get rangeThirtyDays => '30 T';

  @override
  String get rangeNinetyDays => '90 T';

  @override
  String get rangeYear => 'Jahr';

  @override
  String get rangeAll => 'Alle';

  @override
  String get rangeCustom => 'Benutzerdefiniert';

  @override
  String get rangeLastSevenDays => 'Letzte 7 Tage';

  @override
  String get rangeLastThirtyDays => 'Letzte 30 Tage';

  @override
  String get rangeLastNinetyDays => 'Letzte 90 Tage';

  @override
  String get rangeLastYear => 'Letztes Jahr';

  @override
  String get rangeAllTime => 'Gesamter Zeitraum';

  @override
  String get pdfPersonalReport => 'Persönlicher Bericht';

  @override
  String pdfGenerated(String date) {
    return 'Erstellt am $date';
  }

  @override
  String get pdfDisclaimer =>
      'Dieser Bericht enthält persönliche Notizen, die in Patterns zur Selbstreflexion erstellt wurden. Er ist keine medizinische Beratung und ersetzt keine Behandlung durch qualifiziertes Fachpersonal.';

  @override
  String get pdfJournalCount => 'Tagebucheinträge';

  @override
  String get pdfOcdCount => 'Zwangsmomente';

  @override
  String get pdfAverageDistress => 'Durchschnittliche Belastung';

  @override
  String get pdfObsessions => 'Obsessionen';

  @override
  String get pdfCompulsions => 'Zwänge';

  @override
  String get pdfNoJournalEntries =>
      'Keine Tagebucheinträge in diesem Zeitraum.';

  @override
  String get pdfNoOcdEvents => 'Keine Zwangsmomente in diesem Zeitraum.';

  @override
  String get pdfObsession => 'Obsession';

  @override
  String get pdfCompulsion => 'Zwangshandlung';

  @override
  String pdfDistressScore(int score) {
    return 'Belastung $score/10';
  }

  @override
  String get pdfThought => 'Gedanke';

  @override
  String get pdfUrge => 'Drang';

  @override
  String pdfResponse(String text) {
    return 'Reaktion: $text';
  }

  @override
  String pdfActionTaken(String text) {
    return 'Ergriffene Handlung: $text';
  }

  @override
  String get pdfYbocsDescription =>
      'Ein Selbstcheck in der App auf Grundlage der Yale-Brown Obsessive Compulsive Scale (Y-BOCS). Der Gesamtwert reicht bis 40, mit jeweils bis zu 20 Punkten für Zwangsgedanken und Zwangshandlungen.';

  @override
  String get pdfMostRecentTotal => 'Neueste Gesamtpunktzahl';

  @override
  String get pdfTakenOn => 'Erfasst am';

  @override
  String get pdfObsessionsSubtotal => 'Zwischensumme Obsessionen';

  @override
  String get pdfCompulsionsSubtotal => 'Zwischensumme Zwänge';

  @override
  String get pdfChangeAcrossRange => 'Veränderung im Zeitraum';

  @override
  String get pdfSelfChecksInRange => 'Selbstchecks im Zeitraum';

  @override
  String get pdfThemesFlagged => 'Markierte Themen';

  @override
  String get pdfSingleSelfCheck => 'Ein Selbstcheck in diesem Zeitraum';

  @override
  String pdfChangeSince(String change, String date) {
    return '$change seit $date';
  }

  @override
  String get pdfDate => 'Datum';

  @override
  String get pdfTotal => 'Gesamt';

  @override
  String get pdfBand => 'Bereich';

  @override
  String get severitySubclinical => 'Subklinisch';

  @override
  String get severityMild => 'Leicht';

  @override
  String get severityModerate => 'Mittelgradig';

  @override
  String get severitySevere => 'Schwer';

  @override
  String get severityExtreme => 'Extrem';

  @override
  String get backAction => 'Zurück';

  @override
  String get onboardingSafetyFootnote =>
      'Datenschutz ist eingebaut. Keine Diagnose und kein Ersatz für professionelle Hilfe.';

  @override
  String get onboardingHeadline =>
      'Ein ruhiger Ort zum Üben im Umgang mit einer Zwangsstörung.';

  @override
  String get onboardingIntroduction =>
      'Halten Sie den aufdringlichen Gedanken fest, schieben Sie die Zwangshandlung auf und üben Sie Schritt für Schritt eine andere Reaktion.';

  @override
  String get onboardingPrivacy =>
      'Ihre Daten zur Zwangsstörung werden auf Ihrem Gerät gespeichert. Kein Konto. Nichts wird mit unseren Servern synchronisiert.';

  @override
  String get getStartedAction => 'Loslegen';

  @override
  String get importExistingDataAction => 'Vorhandene Daten importieren';

  @override
  String get onboardingQuestion => 'Was würde Ihnen gerade helfen?';

  @override
  String get onboardingPickOne =>
      'Wählen Sie eine Option. Alles andere können Sie später ausprobieren.';

  @override
  String get onboardingUrgeTitle => 'Ich kämpfe gerade mit einem Drang';

  @override
  String get onboardingUrgeSubtitle =>
      'Schaffen Sie etwas Abstand zwischen Drang und Ritual.';

  @override
  String get onboardingJournalTitle => 'Ich möchte etwas aufschreiben';

  @override
  String get onboardingJournalSubtitle =>
      'Bringen Sie den Gedanken aus dem Kopf aufs Papier.';

  @override
  String get onboardingErpTitle =>
      'Ich möchte üben, eine Zwangshandlung nicht auszuführen';

  @override
  String get onboardingErpSubtitle =>
      'Eine kurze, geführte Reizkonfrontation mit Reaktionsverhinderung (ERP).';

  @override
  String get onboardingSelfCheckTitle =>
      'Ich möchte meine aktuellen Muster ansehen';

  @override
  String get onboardingSelfCheckSubtitle =>
      'Der Y-BOCS-Selbstcheck. Etwa 10 Minuten.';

  @override
  String get onboardingExploreTitle => 'Ich sehe mich nur um';

  @override
  String get onboardingExploreSubtitle =>
      'Schauen Sie sich zunächst in Ruhe um.';

  @override
  String get whatsNew20Title => 'Neu entwickelt für das iPhone';

  @override
  String get whatsNew20Body =>
      'Patterns 2.0 ist jetzt eine native iPhone-App, entwickelt mit Apples eigenen Werkzeugen.';

  @override
  String get whatsNew20NativeTitle => 'Wie gewohnt auf dem iPhone';

  @override
  String get whatsNew20NativeBody =>
      'Vertraute Bedienelemente überall. Wischen Sie über einen Listeneintrag oder halten Sie ihn gedrückt, um Schnellaktionen zu sehen.';

  @override
  String get whatsNew20FastTitle => 'Schneller und flüssiger';

  @override
  String get whatsNew20FastBody =>
      'Bildschirme öffnen sich schneller und das Scrollen bleibt flüssig.';

  @override
  String get whatsNew20SettingsTitle =>
      'Passt sich Ihren iPhone-Einstellungen an';

  @override
  String get whatsNew20SettingsBody =>
      'Textgröße, Fetter Text, VoiceOver, Bewegung reduzieren und Dunkelmodus werden automatisch übernommen.';

  @override
  String get whatsNew20PhotosTitle => 'Fotos privat hinzufügen';

  @override
  String get whatsNew20PhotosBody =>
      'Wählen Sie Expositionsbilder direkt aus Fotos. Patterns sieht nur die Bilder, die Sie auswählen.';

  @override
  String get whatsNew20ExploreAction => 'Patterns 2.0 entdecken';

  @override
  String get whatsNew20AndroidTitle => 'Neu gebaut für Android';

  @override
  String get whatsNew20AndroidBody =>
      'Patterns 2.0 ist jetzt eine native Android-App. Alles, was Sie gespeichert haben, ist noch da.';

  @override
  String get whatsNew20AndroidNativeTitle =>
      'Sieht aus und fühlt sich an wie Android';

  @override
  String get whatsNew20AndroidNativeBody =>
      'Durchgehend Material Design, mit Vorschau der Zurück-Geste und Layouts, die größere Bildschirme nutzen.';

  @override
  String get whatsNew20AndroidSettingsTitle =>
      'Funktioniert mit Ihren Telefoneinstellungen';

  @override
  String get whatsNew20AndroidSettingsBody =>
      'Schriftgröße, TalkBack, dunkles Design und Animationen entfernen werden automatisch übernommen.';

  @override
  String get whatsNew20AndroidPersonaliseTitle =>
      'Patterns nach Ihren Wünschen';

  @override
  String get whatsNew20AndroidPersonaliseBody =>
      'Beantworten Sie unter Einstellungen › Ihre Angaben ein paar kurze Fragen, um Vorschläge für den Einstieg zu sehen.';

  @override
  String get whatsNew20AndroidNote =>
      'Ihre Einträge, Pläne und Einstellungen bleiben, wie sie waren. Beim Update wurde nichts hochgeladen.';

  @override
  String get whatsNew20AndroidAnnouncementTitle => 'Patterns 2.0 ist da';

  @override
  String get whatsNew20AndroidAnnouncementBody =>
      'Patterns ist jetzt eine native Android-App. Ihre Einträge sind alle noch da.';

  @override
  String get whatsNewTitle => 'Üben ohne Druck';

  @override
  String get whatsNewBody =>
      'Patterns 1.10 bietet sachliche Einblicke, ruhigere Abschlüsse, bessere Barrierefreiheit und eine optionale Sprachauswahl.';

  @override
  String get whatsNewLanguagesTitle => 'Sachliche Einblicke';

  @override
  String get whatsNewLanguagesBody =>
      'Wählen Sie sachliche Aktivitätsübersichten statt berechneter Punktzahlen, Serien und Konsistenzwerte.';

  @override
  String get whatsNewPrivateTitle => 'Ein klarer Abschluss';

  @override
  String get whatsNewPrivateBody =>
      'Tagebuch-, Tracking-, Aufschub- und ERP-Sitzungen enden jetzt mit einer sachlichen Bestätigung und „Für den Moment fertig“.';

  @override
  String get whatsNewReportsTitle => 'Barriereärmer, in Ihrer Sprache';

  @override
  String get whatsNewReportsBody =>
      'Verbesserte Beschriftungen und weniger Bewegung ergänzen Englisch, brasilianisches Portugiesisch, Deutsch, Japanisch, Spanisch und Französisch.';

  @override
  String get whatsNewExploreAction => 'Patterns 1.10 entdecken';

  @override
  String get continueToPatternsAction => 'Weiter zu Patterns';

  @override
  String get whatsNewNotificationNote =>
      'Ihre Einträge bleiben unverändert. Sprache und Sachliche Einblicke bleiben auf diesem Gerät und werden weder in Analysen noch in exportierte Sicherungen aufgenommen.';

  @override
  String get formatBold => 'Fett';

  @override
  String get formatItalic => 'Kursiv';

  @override
  String get formatBulletedList => 'Aufzählung';

  @override
  String get formatToggleHint =>
      'Doppeltippen, um diese Formatierung ein- oder auszuschalten.';

  @override
  String get journalEditorLabel => 'Tagebuch-Editor';

  @override
  String get journalEditorHint =>
      'Geben Sie Ihren Tagebuchtext ein. Die Formatierungssteuerung folgt auf den Editor.';

  @override
  String timerRemaining(String time) {
    return 'Verbleibende Zeit: $time';
  }

  @override
  String recoveryScoreSemantics(int score) {
    return 'Übungswert: $score von 100.';
  }

  @override
  String get privacySafetyTitle => 'Datenschutz & Sicherheit';

  @override
  String get privacyLocalContent =>
      'Tagebucheinträge, Zwangsmomente, Belastungswerte, Reflexionen und App-Einstellungen werden lokal auf diesem Gerät gespeichert. Wenn die Sicherung Ihres Telefons (Google oder iCloud) aktiviert ist, kann sie diese Daten enthalten. Diese Sicherungen verwaltet Google oder Apple, nicht Patterns.';

  @override
  String get privacyPurchases =>
      'Patterns Pro wird vom jeweiligen App-Store verarbeitet. Patterns erhält keine Zahlungskartendaten.';

  @override
  String get privacyExports =>
      'Ein manueller Export erstellt nur dort eine unverschlüsselte JSON-Sicherung oder einen PDF-Bericht, wo Sie ihn speichern oder teilen.';

  @override
  String get privacyAnalytics =>
      'Anonyme Nutzungsanalysen sind deaktiviert, bis Sie sie einschalten. Wenn sie aktiviert sind, sendet Patterns benannte Ereignisse zur Funktionsnutzung, eine zufällige Installations-ID, die Plattform, die App-Version und die Ereigniszeit an den eigenen Dienst. Tagebucheinträge, Daten zur Zwangsstörung, erstellte Zusammenfassungen, Gebietsschema und Sprachauswahl werden nie einbezogen. Beim Ausschalten werden ausstehende Ereignisse und die lokale Analyse-ID gelöscht.';

  @override
  String get privacyClinicalBoundary =>
      'Patterns ist ein Selbsthilfetool für persönliche Reflexion und Übungen zur Reizkonfrontation mit Reaktionsverhinderung (ERP). Es diagnostiziert oder behandelt keine Zwangsstörung, ersetzt keine qualifizierte fachliche Betreuung und bietet keine Notfallhilfe.';

  @override
  String get viewPrivacyPolicyAction => 'Vollständige Datenschutzerklärung';

  @override
  String get closeAction => 'Schließen';

  @override
  String get proPaywallTitle => 'Patterns Pro';

  @override
  String get proPaywallIncludedTools =>
      'Enthält außerdem alle Pro-Werkzeuge für Planung, Übungen, Auswertungen und Reflexion.';

  @override
  String get proPaywallAlreadyPurchased =>
      'Pro bereits gekauft? Sie werden nicht erneut belastet.';

  @override
  String get proPaywallTryAgainAction => 'Erneut versuchen';

  @override
  String get proPaywallRestorePurchasesAction => 'Käufe wiederherstellen';

  @override
  String get proPaywallRestoreShortAction => 'Wiederherstellen';

  @override
  String get proPaywallUnlockAction => 'Pro freischalten';

  @override
  String proPaywallUnlockWithPrice(String price) {
    return 'Pro freischalten · $price';
  }

  @override
  String get proPaywallPurchasesUnavailable =>
      'In-App-Käufe sind auf diesem Gerät nicht verfügbar.';

  @override
  String get proPaywallProductUnavailable =>
      'Patterns Pro ist momentan nicht verfügbar. Bitte versuchen Sie es später erneut.';

  @override
  String get proPaywallProductLoadFailed =>
      'Patterns Pro konnte nicht geladen werden. Bitte versuchen Sie es später erneut.';

  @override
  String get proPaywallPurchaseStartFailed =>
      'Der Kauf konnte nicht gestartet werden.';

  @override
  String get proPaywallPurchaseFailed =>
      'Der Kauf konnte nicht abgeschlossen werden. Bitte versuchen Sie es erneut.';

  @override
  String get proPaywallRestoreNotFound =>
      'Für dieses Konto wurde kein früherer Kauf gefunden. Wenn Sie Pro mit einem anderen Konto gekauft haben, melden Sie sich damit an und versuchen Sie es erneut.';

  @override
  String get proPaywallRestoreFailed =>
      'Käufe konnten nicht wiederhergestellt werden. Bitte versuchen Sie es erneut.';

  @override
  String get proPaywallWelcomeBack => 'Willkommen zurück';

  @override
  String get proPaywallAllSet => 'Alles eingerichtet';

  @override
  String get proPaywallRestoredBody =>
      'Patterns Pro wurde auf diesem Gerät wiederhergestellt.';

  @override
  String get proPaywallUnlockedBody =>
      'Patterns Pro ist freigeschaltet. Alle Selbsthilfeübungen sind jetzt verfügbar.';

  @override
  String get proPaywallContinueAction => 'Weiter';

  @override
  String get proPaywallLoadingLabel => 'Patterns Pro wird geladen';

  @override
  String get proPaywallHeroTitle => 'Alle Werkzeuge, einmal freigeschaltet';

  @override
  String proPaywallOneTimePrice(String price) {
    return '$price · einmalig';
  }

  @override
  String get proPaywallEveryToolTitle => 'Alle Pro-Werkzeuge';

  @override
  String get proPaywallEveryToolBody =>
      'Expositionsleitern, Urge Surfing, Programme und mehr.';

  @override
  String get proPaywallPayOnceTitle => 'Einmal zahlen';

  @override
  String get proPaywallPayOnceBody =>
      'Kein Abo, keine Verlängerung, nichts mehr zu zahlen.';

  @override
  String get proPaywallNewPhoneTitle => 'Auf einem neuen Telefon';

  @override
  String get proPaywallNewPhoneBodyApple =>
      'Stellen Sie Pro mit demselben Apple Account kostenlos wieder her.';

  @override
  String get proPaywallNewPhoneBodyGoogle =>
      'Stellen Sie Pro mit demselben Google-Konto kostenlos wieder her.';

  @override
  String get proPaywallSeeAllTools => 'Alle Pro-Werkzeuge ansehen';

  @override
  String get proHeadlineSettings => 'Mehr als protokollieren: aktiv üben';

  @override
  String get proHeadlineTodayNextStep => 'Auf der heutigen Übung aufbauen';

  @override
  String get proHeadlineRecoveryMetrics => 'Ihre Übungsaktivitäten ansehen';

  @override
  String get proHeadlineExposureHierarchy =>
      'Eine klare Expositionshierarchie erstellen';

  @override
  String get proHeadlineExposureMaterials =>
      'Übungsmaterialien beisammenhalten';

  @override
  String get proHeadlineStructuredPrograms =>
      'Übungen in eine Routine integrieren';

  @override
  String get proHeadlineActionPlanner =>
      'Ihre Reaktion planen, bevor die Zwangsstörung auftritt';

  @override
  String get proHeadlineImplementationIntentions =>
      'Die nächste Entscheidung erleichtern';

  @override
  String get proHeadlineUrgeSurfing => 'Üben, den Drang auszuhalten';

  @override
  String get proHeadlineResponsePrevention =>
      'Die gewählte Reaktion festhalten';

  @override
  String get proHeadlineUncertaintyTraining =>
      'Üben, dem Vielleicht Raum zu geben';

  @override
  String get proHeadlineBehavioralExperiments =>
      'Vorhersagen der Zwangsstörung überprüfen';

  @override
  String get proHeadlineReflectionJournal =>
      'Festhalten, was jede Übung gezeigt hat';

  @override
  String get proBenefitGeneralPlans =>
      'Expositionshierarchien und Übungspläne erstellen';

  @override
  String get proBenefitGeneralResponsePrevention =>
      'Gezielte Werkzeuge zur Reaktionsverhinderung nutzen';

  @override
  String get proBenefitGeneralReview =>
      'Übungsaktivitäten und Reflexionen ansehen';

  @override
  String get proBenefitMetricsActivity =>
      'Übungsaktivitäten im Zeitverlauf ansehen';

  @override
  String get proBenefitMetricsNonjudgmental =>
      'Aufgezeichnete Aktivitäten ansehen, ohne einzelne Tage zu bewerten';

  @override
  String get proBenefitMetricsPatterns => 'Sachliche Übungsmuster erkunden';

  @override
  String get proBenefitExposureLadder =>
      'Schritte von leichter bis schwieriger ordnen';

  @override
  String get proBenefitExposureMaterials =>
      'Skripte, Loops, Bilder und Links griffbereit halten';

  @override
  String get proBenefitExposureRepeatable =>
      'Einen Plan in wiederholbare Übungen umsetzen';

  @override
  String get proBenefitProgramsStructure =>
      'Einer ruhigen Wochenstruktur folgen';

  @override
  String get proBenefitProgramsTasks => 'Übungsaufgaben an einem Ort sammeln';

  @override
  String get proBenefitProgramsReview =>
      'Ansehen, was beim Weitermachen geholfen hat';

  @override
  String get proBenefitPlanningAhead =>
      'Vor einem schwierigen Moment eine Reaktion wählen';

  @override
  String get proBenefitPlanningIfThen => 'Praktische Wenn-dann-Pläne erstellen';

  @override
  String get proBenefitPlanningReturn =>
      'Bei wachsender Unsicherheit zum Plan zurückkehren';

  @override
  String get proBenefitInMomentTools =>
      'Im Moment gezielte Übungswerkzeuge nutzen';

  @override
  String get proBenefitInMomentPrivacy =>
      'Entscheidungen ohne sensible Einzelheiten festhalten';

  @override
  String get proBenefitInMomentRepetition =>
      'Toleranz durch wiederholbare Übungen aufbauen';

  @override
  String get proBenefitReflectionCompare =>
      'Vorhersagen mit dem tatsächlichen Verlauf vergleichen';

  @override
  String get proBenefitReflectionCapture =>
      'Erkenntnisse nach einer Übung festhalten';

  @override
  String get proBenefitReflectionPatterns =>
      'Hilfreiche Muster im Zeitverlauf erkennen';

  @override
  String get proRestoreChecking => 'Ihre Käufe werden geprüft…';

  @override
  String get proRestoreSucceeded =>
      'Patterns Pro wurde wiederhergestellt. Alle Selbsthilfeübungen sind wieder freigeschaltet.';

  @override
  String get desktopProTitle => 'Patterns Desktop Pro freischalten';

  @override
  String get desktopProSubtitle =>
      'Eine einmalige Lizenz für offline nutzbare, desktopoptimierte Recovery-Werkzeuge.';

  @override
  String get desktopFeatureHierarchyTitle => 'Hierarchie-Builder';

  @override
  String get desktopFeatureHierarchyDescription =>
      'Expositionsschritte und -hierarchien erstellen und festhalten.';

  @override
  String get desktopFeatureErpTitle => 'ERP-Übungsprotokolle';

  @override
  String get desktopFeatureErpDescription =>
      'Reaktionsverhinderung und zeitlich begrenzte Übungen festhalten.';

  @override
  String get desktopFeatureUrgeTitle => 'Urge Surfing';

  @override
  String get desktopFeatureUrgeDescription =>
      'Veränderungen des Drangs mit einem Live-Timer festhalten.';

  @override
  String get desktopFeatureActivityTitle => 'Recovery-Aktivität';

  @override
  String get desktopFeatureActivityDescription =>
      'Sachliche Aktivitäten und Wochenmuster ansehen.';

  @override
  String get desktopOneTimeLicense => 'Einmalige Lizenz';

  @override
  String desktopOneTimePrice(String price) {
    return '$price, einmaliger Kauf';
  }

  @override
  String get desktopPurchaseLicenseAction => 'Lizenz kaufen';

  @override
  String get desktopCheckoutUnavailable =>
      'Die Kaufseite ist in diesem Build nicht verfügbar.';

  @override
  String get desktopAlreadyPurchased =>
      'Bereits gekauft? Geben Sie Ihren Lizenzschlüssel ein';

  @override
  String get desktopLicensePrompt =>
      'Geben Sie Ihren Lemon-Squeezy-Lizenzschlüssel ein:';

  @override
  String get desktopLicenseLabel => 'Lizenzschlüssel';

  @override
  String get desktopLicenseHint => 'Lizenzschlüssel aus dem Beleg einfügen';

  @override
  String get desktopLicenseActivating => 'Lizenz wird aktiviert…';

  @override
  String get desktopActivateLicenseAction => 'Lizenz aktivieren';

  @override
  String get desktopLicenseBackAction => 'Zurück';

  @override
  String get desktopLicenseInvalid =>
      'Geben Sie den vollständigen Lizenzschlüssel aus Ihrem Beleg ein.';

  @override
  String get desktopLicenseRejected =>
      'Diese Lizenz konnte nicht für Patterns Desktop Pro bestätigt werden. Prüfen Sie den Schlüssel und versuchen Sie es erneut.';

  @override
  String get desktopLicenseUnavailable =>
      'Der Lizenzdienst ist nicht erreichbar. Prüfen Sie Ihre Verbindung und versuchen Sie es erneut.';

  @override
  String get desktopLicenseNotConfigured =>
      'Die Lizenzaktivierung ist in diesem Build nicht verfügbar.';

  @override
  String get journalTitle => 'Tagebuch';

  @override
  String get journalSearchAction => 'Tagebuch durchsuchen';

  @override
  String get journalChooseDateAction => 'Datum auswählen';

  @override
  String get journalSearchHint => 'Einträge durchsuchen';

  @override
  String get journalClearSearchAction => 'Suche löschen';

  @override
  String get journalNoMatchesTitle => 'Keine Treffer';

  @override
  String journalNoMatchesBody(String query) {
    return 'Kein Eintrag passt zu „$query“.';
  }

  @override
  String get journalEmptyTitle => 'Noch keine Tagebucheinträge';

  @override
  String get journalEmptyBody =>
      'Ein paar ruhige Zeilen genügen für den Anfang.';

  @override
  String get journalLoadError =>
      'Die Tagebucheinträge konnten nicht geladen werden. Versuchen Sie es erneut.';

  @override
  String get journalLoadingLabel => 'Tagebucheinträge werden geladen';

  @override
  String get journalSavingStatus => 'Wird gespeichert…';

  @override
  String get journalSavedStatus => 'Gespeichert';

  @override
  String get journalUnsavedStatus => 'Nicht gespeichert';

  @override
  String get journalClearDayAction => 'Diesen Tag löschen';

  @override
  String get journalSaveAction => 'Speichern';

  @override
  String get journalStartWritingPlaceholder => 'Schreiben Sie los…';

  @override
  String get journalFormatSelectionHint => 'Text zum Formatieren auswählen';

  @override
  String get journalClearedMessage =>
      'Der Eintrag für diesen Tag wurde gelöscht.';

  @override
  String get journalNothingToSaveMessage =>
      'Noch gibt es nichts zu speichern. Schreiben Sie eine Zeile, wenn Sie bereit sind.';

  @override
  String get journalClearDayTitle => 'Diesen Tag löschen?';

  @override
  String journalClearDayBody(String date) {
    return 'Dadurch wird alles gelöscht, was für $date gespeichert ist. Sie können später jederzeit wieder für diesen Tag schreiben.';
  }

  @override
  String get journalKeepEntryAction => 'Behalten';

  @override
  String get journalTodayEntry => 'Heutiger Eintrag';

  @override
  String get journalOpenEntryAction => 'Eintrag öffnen';

  @override
  String journalOpenEntryHint(String date) {
    return 'Öffnet den Tagebucheintrag für $date.';
  }

  @override
  String get journalWorkspaceTitle => 'Tagebuch-Arbeitsbereich';

  @override
  String get journalSubtitle => 'Ihr Raum zum Nachdenken und Loslassen.';

  @override
  String get journalNewEntryAction => 'Neuer Eintrag';

  @override
  String get journalEarlierSection => 'Früher';

  @override
  String get journalNoEntryForDate =>
      'Für dieses Datum gibt es keinen Eintrag.';

  @override
  String get journalCreateEntryAction => 'Eintrag erstellen';

  @override
  String journalEntryTimestamp(String date, String time) {
    return '$date um $time';
  }

  @override
  String get journalDeleteEntryAction => 'Eintrag löschen';

  @override
  String get journalDeleteEntryTitle => 'Eintrag löschen?';

  @override
  String get journalDeleteEntryBody =>
      'Dieser Tagebucheintrag wird dauerhaft gelöscht.';

  @override
  String get journalDeletedMessage => 'Der Tagebucheintrag wurde gelöscht.';

  @override
  String get journalEditAction => 'Bearbeiten';

  @override
  String journalEditingDate(String date) {
    return 'Bearbeitung: $date';
  }

  @override
  String get journalUnsavedChangesStatus => 'Ungespeicherte Änderungen';

  @override
  String get journalEntrySavedMessage => 'Tagebucheintrag gespeichert';

  @override
  String journalReadOnlyLabel(String date) {
    return 'Schreibgeschützter Tagebucheintrag für $date';
  }

  @override
  String get journalThemeContamination => 'Kontamination';

  @override
  String get journalThemeUncertainty => 'Unsicherheit';

  @override
  String get journalThemeChecking => 'Kontrollieren';

  @override
  String get journalThemeRelationship => 'Beziehung';

  @override
  String get journalThemeHealth => 'Gesundheit';

  @override
  String get todayGreetingMorning => 'Guten Morgen';

  @override
  String get todayGreetingAfternoon => 'Guten Tag';

  @override
  String get todayGreetingEvening => 'Guten Abend';

  @override
  String get todayEncouragement =>
      'Sie schaffen das. Eine Entscheidung nach der anderen.';

  @override
  String get todayContinuePractice => 'Praxis fortsetzen';

  @override
  String get todaySeeAllAction => 'Alle anzeigen';

  @override
  String get todayQuickActions => 'Schnellaktionen';

  @override
  String get todayChooseActivity => 'Was möchten Sie tun?';

  @override
  String get todayWriteSomethingTitle => 'Etwas aufschreiben';

  @override
  String get todayWriteSomethingBody =>
      'Bringen Sie einen Gedanken aus dem Kopf aufs Papier.';

  @override
  String get todayDelayUrgeTitle => 'Einen Drang aufschieben';

  @override
  String get todayDelayUrgeBody => 'Schaffen Sie Abstand, bevor Sie reagieren.';

  @override
  String get todayPracticeErpTitle => 'Üben (ERP)';

  @override
  String get todayPracticeErpBody => 'Eine kurze, angeleitete Übung.';

  @override
  String get todayFirstJournalTitle => 'Einen weiteren Moment notieren';

  @override
  String get todayFirstJournalBody =>
      'Einen Gedanken zu benennen kann helfen, ihn zu beobachten.';

  @override
  String get todayFirstErpTitle => 'Erneut üben';

  @override
  String get todayFirstErpBody =>
      'Probieren Sie eine weitere kurze, angeleitete ERP-Übung.';

  @override
  String get todayFirstDelayTitle => 'Zwei Minuten aufschieben';

  @override
  String get todayFirstDelayBody =>
      'Wenn der Drang stark ist, schaffen Sie etwas Abstand, bevor Sie handeln.';

  @override
  String get todayStartPracticeAction => 'Übung starten';

  @override
  String get todayStartDelayAction => 'Aufschub starten';

  @override
  String get todayProTitle => 'Mit Patterns Pro fortfahren';

  @override
  String get todayProBody =>
      'Erstellen Sie einen Plan, üben Sie und sehen Sie Ihre Aktivitäten im Zeitverlauf an.';

  @override
  String get todayHideSevenDays => '7 Tage ausblenden';

  @override
  String get todayPracticeProgress => 'Übungsverlauf';

  @override
  String get todaySteadyPractice => 'Regelmäßige Praxis';

  @override
  String get todayStartGently => 'Behutsam beginnen';

  @override
  String get todayPracticeActiveBody =>
      'Ihre erfassten Aktivitäten ergeben mit der Zeit ein längerfristiges Bild.';

  @override
  String get todayPracticeEmptyBody =>
      'Dies verändert sich, wenn Sie schreiben, erfassen und üben.';

  @override
  String get todayProgressDisclaimer =>
      'Dies spiegelt die Häufigkeit erfasster Übungen wider, keine Diagnose oder klinische Beurteilung. In einer schwierigen Woche kann der Wert niedriger sein.';

  @override
  String get todayProgressStartedTitle => 'Ihre Aktivitäten nehmen Gestalt an';

  @override
  String get todayProgressPendingBody =>
      'Ein Verlaufswert erscheint, nachdem an mehreren Tagen Aktivitäten erfasst wurden.';

  @override
  String get todayScoreNew => 'Neu';

  @override
  String get todayScoreStrong => 'Stark';

  @override
  String get todayScoreSteady => 'Stetig';

  @override
  String get todayScoreBuilding => 'Im Aufbau';

  @override
  String get todayScoreStarting => 'Am Anfang';

  @override
  String get todayBeginCheckIn => 'Beginnen Sie mit einem kurzen Check-in';

  @override
  String get todayNoChange => 'Keine Veränderung zum vorherigen Zeitraum';

  @override
  String todayPointsUp(int points) {
    String _temp0 = intl.Intl.pluralLogic(
      points,
      locale: localeName,
      other: '$points Punkte höher',
      one: '1 Punkt höher',
    );
    return '$_temp0 als im vorherigen Zeitraum';
  }

  @override
  String todayPointsDown(int points) {
    String _temp0 = intl.Intl.pluralLogic(
      points,
      locale: localeName,
      other: '$points Punkte niedriger',
      one: '1 Punkt niedriger',
    );
    return '$_temp0 als im vorherigen Zeitraum';
  }

  @override
  String get todayNextStep => 'Ihr nächster Schritt';

  @override
  String get todayNextSelfCheckTitle => 'Stand festhalten';

  @override
  String get todayNextSelfCheckBody =>
      'Ein Selbstcheck kann einen Ausgangswert für spätere Vergleiche festhalten.';

  @override
  String get todayNextSelfCheckAction => 'Selbstcheck starten';

  @override
  String get todayNextHierarchyTitle => 'Praxis vorbereiten';

  @override
  String get todayNextHierarchyBody =>
      'Erstellen Sie eine Expositionsleiter von leichteren zu schwierigeren Schritten.';

  @override
  String get todayNextHierarchyAction => 'Leiter erstellen';

  @override
  String get todayNextPracticeTitle => 'Heutige Übung auswählen';

  @override
  String get todayNextPracticeBody =>
      'Wählen Sie für heute eine machbare ERP-Übung.';

  @override
  String get todayNextPracticeAction => 'Übung starten';

  @override
  String get todayNextReflectTitle => 'Übung reflektieren';

  @override
  String get todayNextReflectBody =>
      'Halten Sie fest, was Ihnen bei der heutigen Übung aufgefallen ist.';

  @override
  String get todayNextReflectAction => 'Reflektieren';

  @override
  String get todayNextJournalTitle => 'Über den heutigen Tag nachdenken';

  @override
  String get todayNextJournalBody =>
      'Notieren Sie, was Ihnen bei Ihrer Übung aufgefallen ist.';

  @override
  String get todayNextJournalAction => 'Tagebuch öffnen';

  @override
  String get todayCompulsionDelay => 'Zwangsaufschub';

  @override
  String get todayStartErp => 'ERP-Übung starten';

  @override
  String get todayResistUrgeBody =>
      'Bleiben Sie beim Drang, bevor Sie entscheiden, was Sie tun.';

  @override
  String get todayBuildToleranceBody =>
      'Üben Sie einen machbaren Schritt in Ihrem Tempo.';

  @override
  String get todayResumeAction => 'Fortsetzen';

  @override
  String get todayStartAction => 'Starten';

  @override
  String get todayJournalBody =>
      'Schreiben und reflektieren Sie in Ihrem privaten Tagebuch.';

  @override
  String get todayExposureTools => 'Expositionswerkzeuge';

  @override
  String get todayExposureToolsBody =>
      'Hierarchie, Materialien und Unsicherheitsübungen.';

  @override
  String get todayInsightsBody => 'Sehen Sie Ihre erfassten Aktivitäten an.';

  @override
  String get todaySelfCheckTitle => 'Eigene Muster verstehen';

  @override
  String get todaySelfCheckDuration => 'Optional · etwa 10 Min.';

  @override
  String get todayInsightsPlaceholder =>
      'Ihre Einblicke erscheinen hier, sobald Sie Aktivitäten erfassen.';

  @override
  String get todayDailyCheckInComplete => 'Täglicher Check-in erfasst';

  @override
  String get todayDailyCheckIn => 'Täglicher Check-in';

  @override
  String get todayDailyCompleteBody =>
      'Für heute ist ein Tagebucheintrag erfasst.';

  @override
  String get todayDailyBody =>
      'Schreiben Sie einen kurzen Tagebucheintrag, wenn Sie bereit sind.';

  @override
  String get todayOpenAction => 'Öffnen';

  @override
  String get todayCheckInAction => 'Eintragen';

  @override
  String get todayRecoveryScore => 'Übungswert';

  @override
  String todayActivitiesLastSevenDays(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Aktivitäten in den letzten 7 Tagen',
      one: '1 Aktivität in den letzten 7 Tagen',
    );
    return '$_temp0';
  }

  @override
  String get todayActivityRecorded => 'Aus erfassten Aktivitäten berechnet';

  @override
  String get todayPracticesRecorded => 'Erfasste Übungen';

  @override
  String get todayPracticeStreak => 'Übungsserie';

  @override
  String todaySessionsCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Sitzungen',
      one: '1 Sitzung',
    );
    return '$_temp0';
  }

  @override
  String todayDaysCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Tage',
      one: '1 Tag',
    );
    return '$_temp0';
  }

  @override
  String get todayPickUpBody => 'Fahren Sie bei der zuvor erfassten Zeit fort.';

  @override
  String get todayPracticeUrgesBody =>
      'Üben Sie zu warten, bevor Sie auf einen Drang reagieren.';

  @override
  String get todayReadCheckIn => 'Heutigen Check-in lesen';

  @override
  String get todayOpenJournalMore => 'Tagebuch zum Lesen oder Ergänzen öffnen';

  @override
  String get todayShortJournal => 'Einen kurzen Tagebucheintrag schreiben';

  @override
  String get todayExplore => 'Entdecken';

  @override
  String get todayReflectProcess => 'Reflektieren und verarbeiten';

  @override
  String get todayRecoveryTools => 'Selbsthilfeübungen';

  @override
  String get todaySupportPractice => 'Unterstützung für Ihre Praxis';

  @override
  String get todayTrackBody => 'Gedanken und Dränge erfassen';

  @override
  String get todaySeePatterns => 'Erfasste Muster ansehen';

  @override
  String todayScoreA11y(int score, String label) {
    return 'Übungsverlauf: $score von 100, $label';
  }

  @override
  String todayTimerA11y(String elapsed, String planned) {
    return 'Übungszeit: $elapsed von $planned vergangen';
  }

  @override
  String todayDayActiveA11y(String day) {
    return '$day: Aktivität erfasst';
  }

  @override
  String todayDayInactiveA11y(String day) {
    return '$day: keine Aktivität erfasst';
  }

  @override
  String get trackerTitle => 'Erfassen';

  @override
  String get trackerPauseUrgeAction => 'Vor einer Reaktion warten';

  @override
  String get trackerFilterGroupLabel => 'Erfasste Momente filtern';

  @override
  String get trackerFilterAll => 'Alle';

  @override
  String get trackerFilterObsessions => 'Zwangsgedanken';

  @override
  String get trackerFilterCompulsions => 'Zwangshandlungen';

  @override
  String get trackerLoadingLabel => 'Erfasste Momente werden geladen';

  @override
  String get trackerLoadError =>
      'Ihre erfassten Momente konnten nicht geladen werden. Bitte versuchen Sie es erneut.';

  @override
  String get trackerEditTitle => 'Ereignis bearbeiten';

  @override
  String get trackerAddTitle => 'Ereignis erfassen';

  @override
  String get trackerTypeGroupLabel => 'Ereignistyp';

  @override
  String get trackerTypeObsession => 'Zwangsgedanke';

  @override
  String get trackerTypeCompulsion => 'Zwangshandlung';

  @override
  String get trackerThoughtLabel => 'Was sagte der Gedanke?';

  @override
  String get trackerUrgeLabel => 'Wie lautete der Drang?';

  @override
  String get trackerThoughtHint => 'Benennen Sie den Gedanken oder das Bild.';

  @override
  String get trackerUrgeHint =>
      'Benennen Sie den Drang oder die Zwangshandlung.';

  @override
  String get trackerActionLabel => 'Wozu hat die Zwangsstörung Sie gedrängt?';

  @override
  String get trackerActionHint => 'Eine kurze Notiz genügt.';

  @override
  String get trackerResponseLabel => 'Was Sie stattdessen getan haben';

  @override
  String get trackerResponseHint =>
      'Halten Sie jede gewählte Reaktion fest, auch ein teilweises Aufschieben.';

  @override
  String get trackerSavingAction => 'Speichern…';

  @override
  String get trackerUpdateAction => 'Ereignis aktualisieren';

  @override
  String get trackerSaveAction => 'Ereignis speichern';

  @override
  String get trackerContentRequired =>
      'Wenn Sie bereit sind, schreiben Sie ein paar Worte dazu, was passiert ist.';

  @override
  String get trackerSaveError =>
      'Ihr Ereignis konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.';

  @override
  String get trackerUpdateError =>
      'Ihr Ereignis konnte nicht aktualisiert werden. Bitte versuchen Sie es erneut.';

  @override
  String get trackerEditTooltip => 'Ereignis bearbeiten';

  @override
  String get trackerDeleteTooltip => 'Ereignis löschen';

  @override
  String trackerDistressValue(int value) {
    return 'Belastung $value von 10';
  }

  @override
  String trackerDistressShortValue(int value) {
    return '$value/10';
  }

  @override
  String get trackerNoStrategy => 'Keine Reaktion notiert';

  @override
  String trackerEventSummary(
    String type,
    String date,
    int distress,
    String content,
    String response,
  ) {
    return '$type. $date. Belastung $distress von 10. $content. Reaktion: $response';
  }

  @override
  String get trackerDeleteTitle => 'Ereignis löschen?';

  @override
  String get trackerDeleteBody =>
      'Dadurch wird das Ereignis aus Ihrem lokalen Verlauf auf diesem Gerät entfernt.';

  @override
  String get trackerDeleteAction => 'Löschen';

  @override
  String get trackerDeletedMessage => 'Ereignis gelöscht';

  @override
  String get trackerDeleteError =>
      'Ihr Ereignis konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.';

  @override
  String get trackerDistressLabel => 'Belastung, 0 bis 10';

  @override
  String get trackerEmptyTitle => 'Noch keine Ereignisse';

  @override
  String get trackerEmptyBody =>
      'Erfassen Sie nur, was hilfreich erscheint. Eine kurze Notiz genügt.';

  @override
  String get trackerEmptyAction => 'Zwangsmoment erfassen';

  @override
  String get insightsTitle => 'Einblicke';

  @override
  String get insightsExportReport => 'Bericht exportieren';

  @override
  String get insightsObsessionsLogged => 'Erfasste Zwangsgedanken';

  @override
  String get insightsThemesFound => 'Erkannte Themen';

  @override
  String get insightsCompulsions => 'Zwangshandlungen';

  @override
  String get insightsAverageIntensityShort => 'Durchschnittliche Intensität';

  @override
  String get insightsOutOfTenShort => '/10';

  @override
  String get insightsPracticeProgress => 'Übungsverlauf';

  @override
  String get insightsScoreNeedsMoreActivity =>
      'Eine Punktzahl erscheint nach einigen Übungen an verschiedenen Tagen, damit sie einen Verlauf statt eines einzelnen Moments zeigt. Die Sitzungen unten werden bereits gezählt.';

  @override
  String get insightsScoreEmpty =>
      'Nach einigen Übungen erscheint hier eine Punktzahl. Im Moment gibt es noch nichts zu messen.';

  @override
  String insightsComparedPreviousDays(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'den vorherigen $count Tagen',
      one: 'dem vorherigen Tag',
    );
    return 'im Vergleich zu $_temp0';
  }

  @override
  String get insightsComparedPreviousRange =>
      'im Vergleich zum vorherigen Zeitraum';

  @override
  String get insightsPracticeProgressBoundary =>
      'Zeigt, wie oft Sie üben, nicht eine Diagnose oder Ihren klinischen Zustand. In einer schwierigen Woche kann die Zahl niedriger sein.';

  @override
  String get insightsMoodOverTime => 'Stimmung im Zeitverlauf';

  @override
  String get insightsMoodGood => 'Gut';

  @override
  String get insightsMoodOkay => 'Okay';

  @override
  String get insightsMoodLow => 'Niedrig';

  @override
  String get insightsYbocsOverTime => 'Y-BOCS im Zeitverlauf';

  @override
  String get insightsYbocsEmpty =>
      'Nach dem Selbstcheck beginnt Ihr erfasster Gesamtwert hier eine Linie.';

  @override
  String get insightsOutOfFortyShort => '/40';

  @override
  String insightsYbocsSingleResult(String severity) {
    return 'Bereich $severity. Wiederholen Sie den Selbstcheck in einigen Wochen, um einen weiteren erfassten Punkt hinzuzufügen.';
  }

  @override
  String insightsYbocsSeverityRange(String severity, String range) {
    return '$severity ($range)';
  }

  @override
  String insightsAcrossSelfChecks(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Selbstchecks',
      one: '1 Selbstcheck',
    );
    return 'über $_temp0';
  }

  @override
  String get insightsYbocsBoundary =>
      'Eine Momentaufnahme, keine Diagnose. Erfasste Gesamtwerte können schwanken, und ein höherer Wert bestimmt nicht Ihren Verlauf.';

  @override
  String get insightsAverageUrgeIntensity =>
      'Durchschnittliche Drangintensität';

  @override
  String get insightsErpPractice => 'ERP-Übung';

  @override
  String insightsSessions(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Sitzungen',
      one: 'Sitzung',
    );
    return '$_temp0';
  }

  @override
  String get insightsConsistency => 'Regelmäßigkeit';

  @override
  String insightsActiveDays(int active, int total) {
    return '$active von $total Tagen';
  }

  @override
  String insightsActivityMapSummary(int active, int total) {
    return 'An $active von $total Tagen wurde Aktivität erfasst';
  }

  @override
  String get insightsTopThemes => 'Häufigste Themen';

  @override
  String get insightsThemesEmpty =>
      'Themen erscheinen, wenn Sie erfassen, worauf sich die Zwangsstörung richtet.';

  @override
  String insightsThemeShare(String theme, int percent) {
    return '$theme, $percent Prozent der erfassten Themen';
  }

  @override
  String get insightsChangeRange => 'Zeitraum ändern';

  @override
  String get insightsOverviewTab => 'Übersicht';

  @override
  String get insightsObsessionsTab => 'Zwangsgedanken';

  @override
  String get insightsCompulsionsTab => 'Zwangshandlungen';

  @override
  String get insightsErpTab => 'ERP';

  @override
  String insightsDeltaIncrease(String value, String comparison) {
    return '↑ Anstieg um $value, $comparison';
  }

  @override
  String insightsDeltaDecrease(String value, String comparison) {
    return '↓ Rückgang um $value, $comparison';
  }

  @override
  String insightsDeltaUnchanged(String comparison) {
    return '→ Keine Änderung, $comparison';
  }

  @override
  String get insightsNoData => 'Noch keine Daten';

  @override
  String get insightsLoading => 'Einblicke werden geladen';

  @override
  String get insightsLoadError =>
      'Ihre Einblicke konnten nicht geladen werden. Bitte versuchen Sie es erneut.';

  @override
  String insightsChartPoint(String date, String value) {
    return '$date: $value';
  }

  @override
  String insightsChartSummary(String title, String values) {
    return '$title. Erfasste Punkte: $values';
  }

  @override
  String get ybocsSeveritySubclinical => 'Subklinisch';

  @override
  String get ybocsSeverityMild => 'Leicht';

  @override
  String get ybocsSeverityModerate => 'Mittelgradig';

  @override
  String get ybocsSeveritySevere => 'Schwer';

  @override
  String get ybocsSeverityExtreme => 'Extrem';

  @override
  String get insightsThemeContamination => 'Kontamination';

  @override
  String get insightsThemeHarm => 'Schaden';

  @override
  String get insightsThemeChecking => 'Kontrollieren';

  @override
  String get insightsThemeReassurance => 'Rückversicherung';

  @override
  String get insightsThemeHealth => 'Gesundheit';

  @override
  String get insightsThemeRelationship => 'Beziehung';

  @override
  String get insightsThemeSymmetry => 'Symmetrie';

  @override
  String get insightsThemeMoral => 'Moral';

  @override
  String get insightsThemeRumination => 'Grübeln';

  @override
  String get insightsThemeUncertainty => 'Unsicherheit';

  @override
  String get insightsThemeOther => 'Sonstiges';

  @override
  String get recoveryTitle => 'Übungen';

  @override
  String get recoverySubtitle =>
      'Hilfen und Übungen, passend zu Ihrem aktuellen Schritt.';

  @override
  String get recoveryImmediateHelpTitle =>
      'Unterstützung in einem schwierigen Moment';

  @override
  String recoveryToolTitle(String tool) {
    String _temp0 = intl.Intl.selectLogic(tool, {
      'emergencyToolkit': 'Hilfe für schwierige Momente',
      'copingLibrary': 'Hilfen zum Bewältigen',
      'compulsionDelay': 'Zwangshandlung aufschieben',
      'ybocsSelfCheck': 'Selbstcheck zur Zwangsstörung',
      'recoveryMetrics': 'Übungsaktivität',
      'exposureHierarchy': 'Expositionshierarchie',
      'exposureMaterials': 'Expositionsmaterialien',
      'structuredPrograms': 'Strukturierte Programme',
      'actionPlanner': 'Handlungsplan',
      'implementationIntentions': 'Wenn-dann-Pläne',
      'guidedErp': 'Geführte ERP-Übung',
      'urgeSurfing': 'Drang wie eine Welle beobachten',
      'responsePrevention': 'Reaktionsverhinderung',
      'uncertaintyTraining': 'Unsicherheit üben',
      'behavioralExperiments': 'Verhaltensexperimente',
      'reflectionJournal': 'Reflexionstagebuch',
      'other': 'Selbsthilfeübung',
    });
    return '$_temp0';
  }

  @override
  String recoveryToolSubtitle(String tool) {
    String _temp0 = intl.Intl.selectLogic(tool, {
      'emergencyToolkit': 'Kurze Übungen zum Ankommen.',
      'copingLibrary': 'Ankommen und neu orientieren.',
      'compulsionDelay': 'Vor dem Reagieren Raum schaffen.',
      'ybocsSelfCheck': 'Ein Y-BOCS-Selbstcheck.',
      'recoveryMetrics': 'Aufgezeichnete Aktivität ansehen.',
      'exposureHierarchy': 'Ihre Stufenleiter aufbauen.',
      'exposureMaterials': 'Skripte und Links sammeln.',
      'structuredPrograms': 'Begleitete Wochen durchgehen.',
      'actionPlanner': 'Reaktionen vorausplanen.',
      'implementationIntentions': 'Wenn-dann-Pläne erstellen.',
      'guidedErp': 'Einen Plan üben.',
      'urgeSurfing': 'Bei der Welle bleiben.',
      'responsePrevention': 'Festhalten, was Sie stattdessen getan haben.',
      'uncertaintyTraining': 'Dem Vielleicht Raum geben.',
      'behavioralExperiments': 'Die Vorhersage der Zwangsstörung prüfen.',
      'reflectionJournal': 'Festhalten, was Ihnen aufgefallen ist.',
      'other': 'Eine Selbsthilfeübung öffnen.',
    });
    return '$_temp0';
  }

  @override
  String recoveryStageTitle(String stage) {
    String _temp0 = intl.Intl.selectLogic(stage, {
      'assess': 'Einschätzen',
      'plan': 'Planen',
      'practice': 'Üben',
      'review': 'Rückblick',
      'other': 'Hilfen',
    });
    return '$_temp0';
  }

  @override
  String recoveryStageSubtitle(String stage) {
    String _temp0 = intl.Intl.selectLogic(stage, {
      'assess': 'Sehen Sie, wo Sie gerade stehen.',
      'plan': 'Bereiten Sie Ihre Übung vor.',
      'practice': 'Machen Sie eine Übung.',
      'review': 'Halten Sie fest, was Ihnen aufgefallen ist.',
      'other': 'Wählen Sie, was hilfreich ist.',
    });
    return '$_temp0';
  }

  @override
  String get recoveryProBadge => 'Patterns Pro';

  @override
  String recoveryOpenToolHint(String title) {
    return '$title öffnen';
  }

  @override
  String recoveryLockedToolHint(String title) {
    return '$title erfordert Patterns Pro';
  }

  @override
  String get delayNameUrgeValidation =>
      'Wenn Sie bereit sind, benennen Sie kurz den Drang, bei dem Sie bleiben möchten.';

  @override
  String get delayOutcomeValidation =>
      'Wenn Sie bereit sind, wählen Sie aus, was Sie am Ende getan haben.';

  @override
  String get delaySaveError =>
      'Ihre Übung konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.';

  @override
  String get delayStopEarlyTitle => 'Früher aufhören?';

  @override
  String get delayStopEarlyBody =>
      'Es ist in Ordnung aufzuhören. Die gewartete Zeit kann trotzdem gespeichert werden.';

  @override
  String get delayKeepGoingAction => 'Weitermachen';

  @override
  String get delayStopAction => 'Ich muss aufhören';

  @override
  String get delaySetupTitle => 'Den Drang pausieren';

  @override
  String get delayUrgeQuestion =>
      'Bei welchem Drang möchten Sie gerade bleiben?';

  @override
  String get delayUrgeHint =>
      'Zum Beispiel: das Schloss prüfen, waschen oder online suchen';

  @override
  String get delayUrgeBeforeLabel => 'Wie stark ist der Drang gerade?';

  @override
  String get delayDurationQuestion => 'Wie lange möchten Sie warten?';

  @override
  String get delayDurationGroupLabel => 'Dauer des Aufschubs';

  @override
  String get delayBeginAction => 'Beginnen';

  @override
  String get delayCountdownTitle => 'Sie bleiben bei dem Gefühl';

  @override
  String get delayCountdownBody =>
      'Nehmen Sie den Drang wahr, ohne zu handeln. Sie entscheiden, was als Nächstes passiert.';

  @override
  String get delayReflectionTitle => 'Was ist passiert?';

  @override
  String delayReflectionStatus(String status) {
    String _temp0 = intl.Intl.selectLogic(status, {
      'completed':
          'Die geplante Zeit ist beendet. Die Angaben unten sind freiwillig.',
      'early':
          'Sie haben den Timer früher beendet. Die Angaben unten sind freiwillig.',
      'other': 'Der Timer ist beendet. Die Angaben unten sind freiwillig.',
    });
    return '$_temp0';
  }

  @override
  String get delayUrgeAfterLabel => 'Wie stark ist der Drang jetzt?';

  @override
  String get delayOutcomeQuestion => 'Was haben Sie mit dem Drang gemacht?';

  @override
  String get delayOutcomeGroupLabel => 'Aufgezeichnetes Ergebnis';

  @override
  String get delayNoteLabel => 'Ist Ihnen etwas aufgefallen? (optional)';

  @override
  String get delayNoteHint => 'Eine kurze Notiz reicht.';

  @override
  String get delaySavingAction => 'Wird gespeichert…';

  @override
  String get delaySaveAction => 'Übung speichern';

  @override
  String delayMinutes(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Min.',
      one: '1 Min.',
    );
    return '$_temp0';
  }

  @override
  String get delayCustomAction => 'Eigene Dauer';

  @override
  String get delayCustomTitle => 'Eigener Aufschub';

  @override
  String delayOutcome(String outcome) {
    String _temp0 = intl.Intl.selectLogic(outcome, {
      'resisted': 'Nicht ausgeführt',
      'delayed': 'Aufgeschoben',
      'performed': 'Ausgeführt',
      'other': 'Nicht ausgewählt',
    });
    return '$_temp0';
  }

  @override
  String delayUrgeValue(int value) {
    return 'Drang $value von 10';
  }

  @override
  String delayCustomMinutesValue(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Minuten',
      one: '1 Minute',
    );
    return 'Eigener Aufschub: $_temp0';
  }

  @override
  String erpFlowText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'outcomeValidation':
          'Wenn Sie bereit sind, wählen Sie aus, was während der Übung passiert ist.',
      'saveError':
          'Ihre ERP-Übung konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'stopTitle': 'Früher aufhören?',
      'stopBody':
          'Es ist in Ordnung aufzuhören. Die geübte Zeit kann trotzdem gespeichert werden.',
      'keepGoing': 'Weitermachen',
      'stop': 'Aufhören',
      'anxietyBefore': 'Wie stark ist der Drang oder die Angst gerade?',
      'duration': 'Dauer',
      'start': 'Übung starten',
      'countdownCue': 'Üben ohne',
      'resisting': 'Reaktion, die Sie nicht ausführen',
      'countdownBody':
          'Sie müssen die Vorhersage nicht widerlegen, bevor der Timer endet.',
      'stopEarly': 'Früher aufhören',
      'reflectionTitle': 'Notizen (optional)',
      'reflectionBody':
          'Die Angaben unten sind freiwillig. Halten Sie nur fest, was für Sie hilfreich ist.',
      'anxietyAfter': 'Wie stark ist es jetzt?',
      'outcomeQuestion': 'Was haben Sie getan?',
      'whatHappened': 'Was ist tatsächlich passiert?',
      'whatHappenedHint':
          'Was ist Ihnen während oder nach der Übung aufgefallen?',
      'learning': 'Für das nächste Mal',
      'learningHint':
          'Woran möchten Sie sich erinnern, wenn die Zwangsstörung das nächste Mal Gewissheit verlangt?',
      'exposure': 'Exposition',
      'prediction': 'Vorhersage',
      'commitment': 'Vorhaben',
      'saving': 'Wird gespeichert…',
      'save': 'Übung speichern',
      'other': 'ERP-Übung',
    });
    return '$_temp0';
  }

  @override
  String erpReflectionStatus(String status) {
    String _temp0 = intl.Intl.selectLogic(status, {
      'completed': 'Die geplante Zeit ist beendet.',
      'early': 'Sie haben den Timer früher beendet.',
      'other': 'Der Timer ist beendet.',
    });
    return '$_temp0';
  }

  @override
  String erpOutcome(String outcome) {
    String _temp0 = intl.Intl.selectLogic(outcome, {
      'resisted': 'Reaktion nicht ausgeführt',
      'delayed': 'Reaktion aufgeschoben',
      'performed': 'Reaktion ausgeführt',
      'other': 'Nicht ausgewählt',
    });
    return '$_temp0';
  }

  @override
  String erpIntensityValue(int value) {
    return 'Intensität $value von 10';
  }

  @override
  String erpPlanText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Geführte ERP-Übung',
      'subtitle':
          'Nutzen Sie einen Plan erneut, üben Sie und halten Sie fest, was passiert ist.',
      'myPlans': 'Meine ERP-Pläne',
      'newAction': 'Neu',
      'plansError': 'ERP-Pläne sind gerade nicht verfügbar.',
      'recentPractice': 'Letzte Übungen',
      'historyError': 'Der Übungsverlauf ist gerade nicht verfügbar.',
      'archiveTitle': 'Diesen Plan archivieren?',
      'archiveBody':
          'Er wird aus Ihren aktiven Plänen entfernt, vergangene Übungen bleiben aber im Verlauf.',
      'keepAction': 'Behalten',
      'archiveAction': 'Archivieren',
      'exposureValidation':
          'Wenn Sie bereit sind, benennen Sie die Situation, mit der Sie üben möchten.',
      'commitmentValidation':
          'Wählen Sie die Reaktion, die Sie nicht ausführen möchten, damit der Plan gespeichert werden kann.',
      'saveError':
          'Ihr ERP-Plan konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'updated': 'ERP-Plan aktualisiert.',
      'created': 'ERP-Plan erstellt.',
      'editTitle': 'ERP-Plan bearbeiten',
      'createTitle': 'ERP-Plan erstellen',
      'exerciseType': 'Übungsart',
      'exposureTarget': 'Expositionsziel',
      'ocdPrediction': 'Vorhersage der Zwangsstörung',
      'preventionCommitment': 'Vorhaben zur Reaktionsverhinderung',
      'defaultDuration': 'Standarddauer',
      'saving': 'Wird gespeichert…',
      'saveAction': 'Plan speichern',
      'createAction': 'Plan erstellen',
      'emptyTitle': 'Erstellen Sie Ihren ersten ERP-Plan',
      'emptyBody':
          'Notieren Sie Exposition, Vorhersage und die Reaktion, die Sie nicht ausführen möchten. Danach können Sie den Plan wiederverwenden.',
      'moreActions': 'Weitere Planaktionen',
      'editAction': 'Plan bearbeiten',
      'archivePlanAction': 'Plan archivieren',
      'practiceGuide': 'Übungsleitfaden',
      'historyEmpty': 'Abgeschlossene Übungen erscheinen hier.',
      'customDuration': 'Eigene Dauer',
      'other': 'ERP-Plan',
    });
    return '$_temp0';
  }

  @override
  String erpPlanResist(String response) {
    return 'Nicht ausführen: $response';
  }

  @override
  String erpPlanRatingChange(int before, int after) {
    return '$before → $after';
  }

  @override
  String get erpFirstRunPrediction =>
      'Die Zwangsstörung sagt, dass sich das Unbehagen nur ändert, wenn Sie reagieren.';

  @override
  String erpTemplateTitle(String template) {
    String _temp0 = intl.Intl.selectLogic(template, {
      'delayChecking': 'Kontrollieren aufschieben',
      'delayReassurance': 'Rückversicherung aufschieben',
      'delayGoogling': 'Googeln aufschieben',
      'delayRumination': 'Grübeln aufschieben',
      'delayWashing': 'Waschen aufschieben',
      'other': 'Geführte ERP',
    });
    return '$_temp0';
  }

  @override
  String erpTemplateSubtitle(String template) {
    String _temp0 = intl.Intl.selectLogic(template, {
      'delayChecking': 'Üben Sie für kurze Zeit, etwas ungeprüft zu lassen.',
      'delayReassurance':
          'Warten Sie, bevor Sie jemanden um Gewissheit bitten.',
      'delayGoogling':
          'Schieben Sie die Suche nach Gewissheit oder Beweisen auf.',
      'delayRumination':
          'Bemerken Sie mentales Problemlösen, ohne ihm zu folgen.',
      'delayWashing':
          'Warten Sie, bevor Sie erneut waschen, reinigen oder desinfizieren.',
      'other': 'Üben Sie, eine Reaktion aufzuschieben.',
    });
    return '$_temp0';
  }

  @override
  String erpTemplateIntro(String template) {
    String _temp0 = intl.Intl.selectLogic(template, {
      'delayChecking':
          'Erstellen Sie einen wiederverwendbaren Plan für Momente, in denen die Zwangsstörung Sie drängt, Schlösser, Schalter, Nachrichten, Symptome oder Fehler erneut zu prüfen.',
      'delayReassurance':
          'Erstellen Sie einen Plan für den Drang, zu fragen, zu gestehen, zu erklären oder sich bestätigen zu lassen, dass alles in Ordnung ist.',
      'delayGoogling':
          'Erstellen Sie einen Plan für Momente, in denen die Zwangsstörung Sie nach Symptomen, Bedeutungen, Risiken, Regeln oder Berichten suchen lässt, bis Sie sich sicher fühlen.',
      'delayRumination':
          'Erstellen Sie einen Plan für mentale Zwänge wie Wiederholen, Beweisen, Überprüfen oder Lösen.',
      'delayWashing':
          'Erstellen Sie einen Plan für den Drang zu waschen, zu reinigen, zu desinfizieren oder neu anzufangen, weil sich etwas verunreinigt anfühlt.',
      'other': 'Erstellen Sie einen wiederverwendbaren ERP-Übungsplan.',
    });
    return '$_temp0';
  }

  @override
  String erpTemplateWhy(String template) {
    String _temp0 = intl.Intl.selectLogic(template, {
      'delayChecking':
          'Mit ERP können Sie üben, Unsicherheit da sein zu lassen, ohne sofort ein Ritual auszuführen.',
      'delayReassurance':
          'Wiederholt Bestätigung zu suchen kann sich im Moment hilfreich anfühlen. Wenn Sie es aufschieben, können Sie üben, etwas nicht zu wissen.',
      'delayGoogling':
          'Das Aufschieben der Suche unterbricht die Gewissheitsschleife und lässt Sie üben, eine Frage unbeantwortet zu lassen.',
      'delayRumination':
          'Grübeln kann wie Denken wirken. ERP lässt Sie üben, die Schleife zu verlassen, ohne das Argument zu Ende zu führen.',
      'delayWashing':
          'Durch Warten können Sie üben, ein Verunreinigungsgefühl da sein zu lassen, ohne sofort ein Ritual auszuführen.',
      'other':
          'Bei ERP üben Sie, Unsicherheit ohne ein sofortiges Ritual zuzulassen.',
    });
    return '$_temp0';
  }

  @override
  String erpTemplatePrompt(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'delayCheckingExposure':
          'Was lassen Sie ungeprüft oder prüfen Sie nur einmal?',
      'delayCheckingPrediction':
          'Was sagt die Zwangsstörung voraus, wenn Sie nicht erneut prüfen?',
      'delayCheckingCommitment':
          'Welches Kontrollritual möchten Sie nicht ausführen?',
      'delayReassuranceExposure': 'Um welche Bestätigung möchten Sie bitten?',
      'delayReassurancePrediction':
          'Was sagt die Zwangsstörung voraus, wenn Sie nicht fragen?',
      'delayReassuranceCommitment':
          'Welche Nachricht, welches Geständnis oder welche Frage möchten Sie zurückhalten?',
      'delayGooglingExposure':
          'Welche Suche oder Frage lassen Sie unbeantwortet?',
      'delayGooglingPrediction':
          'Was müssen Sie laut der Zwangsstörung jetzt wissen?',
      'delayGooglingCommitment':
          'Welche Suche, welchen Artikel oder welches Forum möchten Sie meiden?',
      'delayRuminationExposure':
          'Welche Gedankenschleife lassen Sie unvollendet?',
      'delayRuminationPrediction':
          'Was müssen Sie laut der Zwangsstörung lösen oder beweisen?',
      'delayRuminationCommitment':
          'Welche mentale Prüfung oder Argumentation möchten Sie nicht fortsetzen?',
      'delayWashingExposure':
          'Welche normale Hygienegrenze möchten Sie einhalten?',
      'delayWashingPrediction':
          'Was sagt die Zwangsstörung voraus, wenn Sie nicht erneut waschen?',
      'delayWashingCommitment':
          'Welches zusätzliche Waschen, Reinigen oder Desinfizieren möchten Sie nicht ausführen?',
      'other': 'Welche Reaktion möchten Sie nicht ausführen?',
    });
    return '$_temp0';
  }

  @override
  String erpTemplateInstruction(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'delayChecking1': 'Legen Sie vor Beginn eine Kontrollregel fest.',
      'delayChecking2':
          'Prüfen Sie einmal wie geplant, wenn dies zur normalen Sicherheit gehört.',
      'delayChecking3': 'Prüfen Sie während des Timers nicht erneut.',
      'delayChecking4': 'Bemerken Sie den Drang, ohne mit ihm zu verhandeln.',
      'delayReassurance1':
          'Legen Sie vor Beginn fest, um welche Bestätigung Sie bitten würden.',
      'delayReassurance2':
          'Senden Sie während des Timers keine Nachricht und stellen Sie die Frage nicht.',
      'delayReassurance3':
          'Lassen Sie das Unbehagen da sein, ohne Gewissheit zu suchen.',
      'delayReassurance4':
          'Kehren Sie so behutsam wie möglich zu Ihrer vorherigen Tätigkeit zurück.',
      'delayGoogling1':
          'Legen Sie die Suche fest, bevor Sie etwas anderes öffnen.',
      'delayGoogling2': 'Schließen Sie das Suchfeld oder den Browser-Tab.',
      'delayGoogling3': 'Starten Sie den Timer, bevor Sie etwas anderes lesen.',
      'delayGoogling4': 'Lassen Sie die Frage vorerst unbeantwortet.',
      'delayRumination1':
          'Benennen Sie die Schleife: überprüfen, lösen, beweisen oder kontrollieren.',
      'delayRumination2': 'Lassen Sie den Gedanken unvollendet.',
      'delayRumination3':
          'Lenken Sie die Aufmerksamkeit auf eine gewöhnliche Aufgabe oder Empfindung zurück.',
      'delayRumination4':
          'Beginnen Sie jedes Mal behutsam neu, wenn die Schleife Sie zurückzieht.',
      'delayWashing1': 'Legen Sie vor Beginn die normale Hygienegrenze fest.',
      'delayWashing2':
          'Beginnen Sie mit einer Verzögerung, die herausfordernd, aber möglich wirkt.',
      'delayWashing3':
          'Halten Sie Ihre Hände während des Timers von Waschbecken und Desinfektionsmittel fern.',
      'delayWashing4':
          'Lassen Sie das Unbehagen da sein, ohne es perfekt machen zu wollen.',
      'other': 'Folgen Sie Ihrem gewählten Plan.',
    });
    return '$_temp0';
  }

  @override
  String erpTemplateCue(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'delayChecking1': 'Einmal prüfen',
      'delayChecking2': 'Nicht erneut prüfen',
      'delayChecking3': 'Drang bemerken',
      'delayReassurance1': 'Frage zurückhalten',
      'delayReassurance2': 'Unsicherheit zulassen',
      'delayReassurance3': 'Sanft zurückkehren',
      'delayGoogling1': 'Suche schließen',
      'delayGoogling2': 'Timer starten',
      'delayGoogling3': 'Unbeantwortet lassen',
      'delayRumination1': 'Schleife benennen',
      'delayRumination2': 'Unvollendet lassen',
      'delayRumination3': 'Zur Aufgabe zurückkehren',
      'delayWashing1': 'Grenze festlegen',
      'delayWashing2': 'Waschen aufschieben',
      'delayWashing3': 'Unbehagen zulassen',
      'other': 'Plan folgen',
    });
    return '$_temp0';
  }

  @override
  String structuredProgramText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Strukturierte Programme',
      'subtitle':
          'Folgen Sie in Ihrem eigenen Tempo einem Plan von Woche zu Woche.',
      'themeGroup': 'Nach Zwangsthema',
      'themeGroupEmpty':
          'Wählen Sie ein Thema, wenn es zu Ihrer gewünschten Übung passt.',
      'themeGroupMatched':
          'Themen aus Ihrem letzten Selbstcheck sind unten gekennzeichnet.',
      'generalGroup': 'Allgemeine Übungen',
      'generalCaption':
          'Fertigkeiten, die bei verschiedenen Themen genutzt werden können.',
      'enrollError':
          'Dieses Programm konnte nicht geöffnet werden. Bitte versuchen Sie es erneut.',
      'started': 'Begonnen',
      'notStarted': 'Nicht begonnen',
      'openHint': 'Programmdetails öffnen',
      'selfCheckMatch': 'Passt zu Ihrem Selbstcheck',
      'tapToStart': 'Zum Starten tippen',
      'progressLoadError':
          'Die Programmaktivität konnte nicht geladen werden. Bitte versuchen Sie es erneut.',
      'activityRecorded': 'Ihre Aufgabenauswahl wird lokal gespeichert.',
      'taskSaveError':
          'Diese Aufgabenänderung konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'weekComplete': 'Alle Aufgaben als abgeschlossen markiert',
      'weekNotComplete': 'Aufgaben verbleiben',
      'weekToggleHint': 'Diese Woche ein- oder ausklappen',
      'taskToggleHint': 'Diese Aufgabe markieren oder Markierung entfernen',
      'other': 'Programm',
    });
    return '$_temp0';
  }

  @override
  String structuredProgramProgress(int done, int total, int percent) {
    return '$done von $total Aufgaben, $percent Prozent';
  }

  @override
  String structuredProgramSummary(int count, String subtitle) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Wochen · $subtitle',
      one: '1 Woche · $subtitle',
    );
    return '$_temp0';
  }

  @override
  String structuredProgramComplete(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Aufgaben sind',
      one: '1 Aufgabe ist',
    );
    return 'Alle $_temp0 als abgeschlossen markiert.';
  }

  @override
  String structuredProgramTaskProgress(int done, int total) {
    return '$done von $total Aufgaben als abgeschlossen markiert';
  }

  @override
  String structuredProgramCompactProgress(int done, int total) {
    return '$done/$total';
  }

  @override
  String exposureHierarchyText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Expositionshierarchie',
      'newAction': 'Neu',
      'subtitle':
          'Erstellen Sie eine Leiter möglicher Expositionen und üben Sie jeweils einen Schritt.',
      'loadError':
          'Ihre Hierarchien sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'archiveTitle': 'Diese Hierarchie archivieren?',
      'archiveBody':
          'Dadurch wird die Hierarchie aus Ihrer aktiven Liste entfernt. Die gespeicherten Schritte bleiben auf diesem Gerät.',
      'keepAction': 'Behalten',
      'archiveAction': 'Archivieren',
      'archiveSuccess': 'Hierarchie archiviert.',
      'archiveError':
          'Diese Hierarchie konnte nicht archiviert werden. Bitte versuchen Sie es erneut.',
      'emptyTitle': 'Erste Leiter beginnen',
      'emptyBody':
          'Listen Sie mögliche Expositionen von leichter bis schwerer auf und wählen Sie Ihr eigenes Tempo.',
      'buildAction': 'Hierarchie erstellen',
      'newTitle': 'Neue Hierarchie',
      'nameLabel': 'Name',
      'nameHint': 'Zum Beispiel Türgriffe berühren',
      'themeLabel': 'Thema (optional)',
      'themeHint': 'Zum Beispiel Kontamination',
      'generalTheme': 'Allgemein',
      'stepsTitle': 'Schritte, leichtere zuerst',
      'addAction': 'Hinzufügen',
      'createAction': 'Hierarchie erstellen',
      'saving': 'Wird gespeichert…',
      'titleValidation': 'Geben Sie dieser Leiter einen Namen.',
      'stepValidation': 'Fügen Sie mindestens einen Expositionsschritt hinzu.',
      'createSuccess': 'Hierarchie gespeichert.',
      'createError':
          'Diese Hierarchie konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'stepHint': 'Welche Exposition könnten Sie üben?',
      'difficulty': 'Schwierigkeit',
      'anxiety': 'Erwartete Angst',
      'materialAction': 'Material',
      'statusNotStarted': 'Nicht begonnen',
      'statusInProgress': 'In Arbeit',
      'statusDone': 'Erledigt',
      'statusError':
          'Der Status dieses Schritts konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'moveUp': 'Schritt nach oben verschieben',
      'moveDown': 'Schritt nach unten verschieben',
      'removeStep': 'Schritt entfernen',
      'openHierarchy': 'Hierarchie öffnen',
      'archiveHierarchy': 'Hierarchie archivieren',
      'other': 'Expositionshierarchie',
    });
    return '$_temp0';
  }

  @override
  String exposureHierarchySummary(int done, int count, String theme) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$done von $count Schritten · $theme',
      one: '$done von 1 Schritt · $theme',
      zero: '$theme',
    );
    return '$_temp0';
  }

  @override
  String exposureStepLabel(int number) {
    return 'Schritt $number';
  }

  @override
  String exposureRating(int value) {
    return '$value von 10';
  }

  @override
  String exposureStepMetrics(int difficulty, int anxiety) {
    return 'Schwierigkeit $difficulty von 10 · Erwartete Angst $anxiety von 10';
  }

  @override
  String exposureProgress(int percent) {
    return '$percent % der Schritte als erledigt markiert';
  }

  @override
  String exposureMaterialsText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Expositionsmaterialien',
      'newAction': 'Neu',
      'subtitle':
          'Bewahren Sie Skripte, Schleifenaufnahmen, Bilder und Links für eine Exposition zusammen auf.',
      'loadError':
          'Ihre Materialien sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'typeScript': 'Skript',
      'typeLoopTape': 'Schleifenaufnahme',
      'typeImage': 'Bild',
      'typeLink': 'Link',
      'deleteTitle': 'Dieses Material löschen?',
      'deleteBody':
          'Dadurch wird das Material einschließlich einer gespeicherten Datei von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Material löschen',
      'deleteSuccess': 'Material gelöscht.',
      'deleteError':
          'Dieses Material konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'emptyTitle': 'Materialien sammeln',
      'emptyBody':
          'Speichern Sie ein Skript, eine Schleifenaufnahme, ein Bild oder einen Link für eine von Ihnen gewählte Exposition.',
      'addAction': 'Material hinzufügen',
      'readScript': 'Skript lesen',
      'openLink': 'Link öffnen',
      'viewImage': 'Bild ansehen',
      'linkError': 'Dieser Link konnte nicht geöffnet werden.',
      'imageMissing': 'Dieses Bild ist auf diesem Gerät nicht mehr verfügbar.',
      'recordingMissing':
          'Diese Aufnahme ist auf diesem Gerät nicht mehr verfügbar.',
      'stop': 'Stopp',
      'playLoop': 'Schleife abspielen',
      'microphoneNeeded':
          'Für eine Schleifenaufnahme ist Mikrofonzugriff erforderlich. Sie können dies in den Geräteeinstellungen ändern.',
      'nameValidation': 'Geben Sie diesem Material einen Namen.',
      'scriptValidation': 'Fügen Sie den Skripttext hinzu.',
      'linkValidation': 'Fügen Sie einen Link ein.',
      'imageValidation': 'Wählen Sie ein Bild.',
      'recordingValidation': 'Nehmen Sie vor dem Speichern eine Schleife auf.',
      'saveSuccess': 'Material gespeichert.',
      'saveError':
          'Dieses Material konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'titleLabel': 'Titel',
      'titleHint': 'Ein kurzer, wiedererkennbarer Name',
      'saveAction': 'Material speichern',
      'scriptLabel': 'Skript',
      'scriptHint': 'Der Text, den Sie während der Exposition lesen möchten',
      'linkLabel': 'Link',
      'pickImage': 'Bild auswählen',
      'changeImage': 'Bild ändern',
      'rerecord': 'Erneut aufnehmen',
      'recorderHint':
          'Nehmen Sie einen kurzen Clip zur Wiedergabe in Schleife auf.',
      'record': 'Aufnehmen',
      'recording': 'Aufnahme',
      'other': 'Expositionsmaterial',
    });
    return '$_temp0';
  }

  @override
  String exposureMaterialEditorTitle(String type) {
    return 'Neu: $type';
  }

  @override
  String exposureRecordingSeconds(int seconds) {
    return 'Aufnahme · $seconds s';
  }

  @override
  String responsePreventionText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Reaktionsprävention',
      'logAction': 'Erfassen',
      'subtitle':
          'Erfassen Sie den Auslöser, die gewählte Reaktion und die Belastung zu diesem Zeitpunkt.',
      'loadError':
          'Ihre Reaktionsprotokolle sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'deleteTitle': 'Dieses Reaktionsprotokoll löschen?',
      'deleteBody':
          'Dadurch wird das Protokoll dauerhaft von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Reaktionsprotokoll löschen',
      'deleteSuccess': 'Reaktionsprotokoll gelöscht.',
      'deleteError':
          'Dieses Reaktionsprotokoll konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'outcomeResisted': 'Nicht ausgeführt',
      'outcomeDelayed': 'Verzögert',
      'outcomePartial': 'Teilweise ausgeführt',
      'outcomePerformed': 'Ausgeführt',
      'emptyTitle': 'Eine Reaktion erfassen',
      'emptyBody':
          'Erfassen Sie nach einem Auslöser, was Sie gewählt und welche Belastung Sie bemerkt haben.',
      'emptyAction': 'Reaktion erfassen',
      'editorTitle': 'Reaktion erfassen',
      'situationLabel': 'Was hat es ausgelöst?',
      'situationHint':
          'Der Auslöser und die von der Zwangsstörung angeregte Reaktion',
      'outcomeQuestion': 'Was haben Sie getan?',
      'distressLabel': 'Belastung zu diesem Zeitpunkt',
      'noteLabel': 'Notiz (optional)',
      'noteHint': 'Alles, woran Sie sich erinnern möchten',
      'saveAction': 'Protokoll speichern',
      'situationValidation':
          'Fügen Sie eine kurze Beschreibung des Auslösers hinzu.',
      'saveSuccess': 'Reaktionsprotokoll gespeichert.',
      'saveError':
          'Dieses Reaktionsprotokoll konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'other': 'Reaktionsprävention',
    });
    return '$_temp0';
  }

  @override
  String responsePreventionDistress(int value) {
    return 'Belastung $value von 10';
  }

  @override
  String responsePreventionLogSummary(
    String outcome,
    String date,
    int distress,
    String situation,
  ) {
    return '$outcome · $date · Belastung $distress von 10 · $situation';
  }

  @override
  String urgeSurfText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Urge-Surfing',
      'subtitle':
          'Beobachten Sie einen Drang für eine gewählte Zeit, ohne ihn ändern oder danach handeln zu müssen.',
      'startAction': 'Surf beginnen',
      'historyTitle': 'Frühere Surfs',
      'emptyHistory':
          'Noch keine Surfs gespeichert. Ein erfasster Surf erscheint hier.',
      'loadError':
          'Ihre gespeicherten Surfs sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'triggerFallback': 'Ein Drang',
      'setupTitle': 'Vor dem Surf',
      'triggerLabel': 'Was ist der Drang? (optional)',
      'triggerHint': 'Zum Beispiel der Drang, meine Hände erneut zu waschen',
      'initialUrgeLabel': 'Drang zu Beginn',
      'durationQuestion': 'Wie lange möchten Sie ihn beobachten?',
      'begin': 'Beginnen',
      'surfingTitle': 'Den Drang beobachten',
      'surfingBody':
          'Nehmen Sie Gedanken und Empfindungen wahr und entscheiden Sie, was Sie als Nächstes tun. Sie können jederzeit aufhören.',
      'currentUrgeLabel': 'Drang im Moment',
      'doneAction': 'Für den Moment fertig',
      'reflectionTitle': 'Festhalten, was Sie bemerkt haben',
      'waveTitle': 'Erfasste Drangstärken',
      'finalUrgeLabel': 'Drang am Ende',
      'noteLabel': 'Notiz (optional)',
      'noteHint': 'Was haben Sie bemerkt?',
      'saveAction': 'Surf speichern',
      'finishAction': 'Beenden',
      'saveSuccess': 'Surf-Protokoll gespeichert.',
      'finishSuccess': 'Übung beendet.',
      'saveError':
          'Dieser Surf konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'timerComplete': 'Beobachtungszeit beendet.',
      'other': 'Urge-Surfing',
    });
    return '$_temp0';
  }

  @override
  String urgeSurfRating(int value) {
    return 'Drang $value von 10';
  }

  @override
  String urgeSurfDuration(int minutes) {
    String _temp0 = intl.Intl.pluralLogic(
      minutes,
      locale: localeName,
      other: '$minutes Minuten',
      one: '1 Minute',
    );
    return '$_temp0';
  }

  @override
  String urgeSurfRecordedDuration(int minutes, int seconds) {
    return '$minutes Min. $seconds Sek.';
  }

  @override
  String urgeSurfHistorySummary(
    int initial,
    int peak,
    int finalLevel,
    String duration,
  ) {
    return 'Beginn bei $initial von 10 · höchster erfasster Wert $peak von 10 · Ende bei $finalLevel von 10 · $duration';
  }

  @override
  String urgeSurfSessionSemantics(String trigger, String date, String summary) {
    return '$trigger · $date · $summary';
  }

  @override
  String urgeSurfWaveSummary(int initial, int peak) {
    return 'Beginn bei $initial von 10 · höchster erfasster Wert $peak von 10';
  }

  @override
  String urgeSurfTimerDisplay(int minutes, String seconds) {
    return '$minutes:$seconds';
  }

  @override
  String urgeSurfTimeRemaining(int minutes, int seconds) {
    return 'Noch $minutes Min. $seconds Sek.';
  }

  @override
  String emergencyToolkitText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Unterstützung für jetzt',
      'pauseTitle': 'Vor einer Reaktion innehalten',
      'pauseBody':
          'Sie müssen nicht sofort auf den Drang reagieren. Wählen Sie unten eine Selbsthilfeübung und gehen Sie langsam vor.',
      'boundary':
          'Diese Werkzeuge bieten keine Notfall- oder klinische Versorgung. Wenn Sie in unmittelbarer Gefahr sind, wenden Sie sich an die örtlichen Notfalldienste.',
      'breathe': 'Atmen',
      'breatheSubtitle': 'Einem ruhigen Atemrhythmus folgen',
      'delay': 'Den Drang aufschieben',
      'delaySubtitle': 'Mit einem Timer Abstand schaffen',
      'surf': 'Auf der Drangwelle bleiben',
      'surfSubtitle': 'Den Drang wahrnehmen, ohne danach zu handeln',
      'coping': 'Bewältigungstechniken',
      'copingSubtitle': 'Erdung, Akzeptanz und mehr',
      'remindersTitle': 'Ein paar Erinnerungen',
      'reminderThought':
          'Ein Gedanke verlangt keine Reaktion. Ich kann ihn wahrnehmen, ohne zu handeln.',
      'reminderUrge':
          'Ein Drang kann sich mit der Zeit verändern. Ich kann wählen, was ich als Nächstes tue.',
      'reminderUncertainty':
          'Ich kann der Unsicherheit in diesem Moment Raum geben.',
      'breatheIn': 'Einatmen',
      'hold': 'Halten',
      'breatheOut': 'Ausatmen',
      'breathingHint':
          'Folgen Sie dem Kreis: 4 Sekunden einatmen, halten, 4 Sekunden ausatmen, dann halten.',
      'other': 'Unterstützungswerkzeug',
    });
    return '$_temp0';
  }

  @override
  String ybocsText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Selbstcheck zur Zwangsstörung',
      'introBody':
          'Ein geführter Selbstcheck auf Grundlage der Yale-Brown Obsessive Compulsive Scale (Y-BOCS) zu den Mustern, die Sie bemerken, und dazu, wie sehr sie Sie beeinträchtigen.',
      'spotTitle': 'Muster wahrnehmen',
      'spotBody':
          'Wählen Sie Zwangsgedanken und Zwangshandlungen aus, die Sie erlebt haben.',
      'impactTitle': 'Auswirkungen festhalten',
      'impactBody':
          'Beantworten Sie 10 Fragen dazu, wie sehr sie Ihren Alltag beeinflussen.',
      'resultIntroTitle': 'Ergebnis ansehen',
      'resultIntroBody':
          'Sehen Sie erfasste Themen, Teilwerte und den Schweregradbereich.',
      'begin': 'Beginnen',
      'retakeAction': 'Erneut durchführen',
      'privacyDuration':
          'Dauert etwa 10 Minuten. Ihre Antworten bleiben auf diesem Gerät, sofern Sie sie nicht selbst exportieren.',
      'disclaimer':
          'Dieser Selbstcheck kann Ihnen helfen, Ihre Erfahrung zu beschreiben. Er stellt keine Diagnose einer Zwangsstörung und keine Notfallhilfe dar. Nur qualifizierte Fachpersonen können eine Zwangsstörung diagnostizieren.',
      'historyTitle': 'Ihr Verlauf',
      'historyBody': 'Ihre zuvor erfassten Gesamtwerte werden hier angezeigt.',
      'deleteTitle': 'Selbstcheck löschen?',
      'deleteBody':
          'Dadurch wird dieser Selbstcheck dauerhaft von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Selbstcheck löschen',
      'deleteSuccess': 'Selbstcheck gelöscht.',
      'deleteError':
          'Dieser Selbstcheck konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'checklistTitle': 'Was kommt Ihnen bekannt vor?',
      'checklistBody':
          'Wählen Sie alles aus, was Sie jetzt oder früher erlebt haben. Überspringen Sie, was nicht passt.',
      'obsessions': 'Zwangsgedanken',
      'obsessionsDescription': 'Ungewollte Gedanken, Bilder oder Impulse',
      'compulsions': 'Zwangshandlungen',
      'compulsionsDescription':
          'Verhaltensweisen oder gedankliche Handlungen als Reaktion auf Belastung',
      'continueAction': 'Weiter',
      'seeResults': 'Ergebnis ansehen',
      'next': 'Weiter',
      'resultsTitle': 'Ihr Ergebnis',
      'retake': 'Wiederholen',
      'saved': 'Gespeichert',
      'saveHistory': 'In meinem Verlauf speichern',
      'saving': 'Wird gespeichert…',
      'saveSuccess': 'In Ihrem Verlauf gespeichert.',
      'saveError':
          'Dieser Selbstcheck konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.',
      'breakdownTitle': 'Erfasste Teilwerte',
      'typesTitle': 'Erfasste Arten',
      'typesNone':
          'In diesem Selbstcheck wurde keine Art von Zwangsgedanken oder Zwangshandlungen erfasst.',
      'typesBoth':
          'In diesem Selbstcheck wurden Zwangsgedanken und Zwangshandlungen erfasst.',
      'typesObsessions': 'In diesem Selbstcheck wurden Zwangsgedanken erfasst.',
      'typesCompulsions':
          'In diesem Selbstcheck wurden Zwangshandlungen erfasst.',
      'themesTitle': 'Erfasste Themen',
      'themesBody':
          'Die Kategorien der Checkliste, in denen Sie Einträge ausgewählt haben.',
      'nextStepsTitle': 'Zu diesem Ergebnis',
      'nextStepsBody':
          'Dieses Ergebnis ist eine selbst berichtete Momentaufnahme, keine Diagnose und keine Notfallhilfe. Wenn diese Muster Ihr Leben beeinträchtigen, können Sie sie mit einer qualifizierten Fachperson besprechen. Wenn Sie in unmittelbarer Gefahr sind, wenden Sie sich an die örtlichen Notfalldienste.',
      'other': 'Y-BOCS-Selbstcheck',
    });
    return '$_temp0';
  }

  @override
  String ybocsSelectedCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'Weiter · $count ausgewählt',
      one: 'Weiter · 1 ausgewählt',
      zero: 'Weiter',
    );
    return '$_temp0';
  }

  @override
  String ybocsQuestionProgress(int current, int total) {
    return 'Frage $current von $total';
  }

  @override
  String ybocsScoreOutOf(int score, int maximum) {
    return '$score von $maximum';
  }

  @override
  String ybocsHistorySummary(String severity, int score, String date) {
    return '$severity · $score von 40 · $date';
  }

  @override
  String ybocsSeveritySummary(
    String severity,
    String score,
    String description,
  ) {
    return '$severity · $score · $description';
  }

  @override
  String ybocsSubtotalSummary(String label, String score) {
    return '$label · $score';
  }

  @override
  String ybocsCategorySelectedCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Einträge ausgewählt',
      one: '1 Eintrag ausgewählt',
    );
    return '$_temp0';
  }

  @override
  String structuredProgramTaskChanged(String status) {
    String _temp0 = intl.Intl.selectLogic(status, {
      'completed': 'Aufgabe als abgeschlossen markiert.',
      'notCompleted': 'Aufgabe als nicht abgeschlossen markiert.',
      'other': 'Aufgabe aktualisiert.',
    });
    return '$_temp0';
  }

  @override
  String structuredProgramTitle(String program) {
    String _temp0 = intl.Intl.selectLogic(program, {
      'delay4wk': '4 Wochen: Zwänge aufschieben',
      'uncertainty3wk': 'Unsicherheitstoleranz',
      'other': 'Strukturiertes Programm',
    });
    return '$_temp0';
  }

  @override
  String structuredProgramSubtitle(String program) {
    String _temp0 = intl.Intl.selectLogic(program, {
      'delay4wk': 'Übe Woche für Woche, Zwänge aufzuschieben',
      'uncertainty3wk': 'Übe, mit dem Nichtwissen zu leben',
      'other': 'Ein geführter Übungsplan',
    });
    return '$_temp0';
  }

  @override
  String structuredProgramWeek(String week) {
    String _temp0 = intl.Intl.selectLogic(week, {
      'delayW1': 'Woche 1 · Bemerken und benennen',
      'delayW2': 'Woche 2 · Den Abstand vergrößern',
      'delayW3': 'Woche 3 · Länger dabeibleiben',
      'delayW4': 'Woche 4 · Tägliche Übung',
      'uncertaintyW1': 'Woche 1 · Offenlassen',
      'uncertaintyW2': 'Woche 2 · Vielleicht, vielleicht nicht',
      'uncertaintyW3': 'Woche 3 · Sein lassen',
      'other': 'Programmwoche',
    });
    return '$_temp0';
  }

  @override
  String structuredProgramTask(String task) {
    String _temp0 = intl.Intl.selectLogic(task, {
      'w1a': '3 Dränge festhalten, ohne sofort zu handeln',
      'w1b': 'Eine Zwangshandlung dreimal um 1 Minute aufschieben',
      'w2a': 'Zwangshandlungen um 5 Minuten aufschieben',
      'w2b': 'Einmal einen Drang wie eine Welle beobachten',
      'w3a': 'Um 15 Minuten aufschieben',
      'w3b': 'Dem Drang widerstehen, wiederholt Bestätigung zu suchen',
      'w4a': 'Jeden Tag eine Exposition durchführen',
      'w4b': 'Festhalten, was Ihnen aufgefallen ist',
      'u1a': 'Eine Frage unbeantwortet lassen',
      'u1b': 'Einmaligem Kontrollieren widerstehen',
      'u2a': 'Dreimal mit „vielleicht, vielleicht auch nicht“ antworten',
      'u2b': 'Die Online-Suche zu einer Sorge aufschieben',
      'u3a': 'Einen Tag lang keine Gewissheit suchen',
      'u3b': 'Festhalten, was Ihnen aufgefallen ist',
      'other': 'Programmaufgabe',
    });
    return '$_temp0';
  }

  @override
  String ocdTrackTitle(String track) {
    String _temp0 = intl.Intl.selectLogic(track, {
      'contamination': 'Verunreinigung und Waschen',
      'checking': 'Kontrollieren und Zweifel',
      'harm': 'Schadens- und Tabugedanken',
      'relationship': 'Beziehungszweifel',
      'justRight': 'Genau-richtig-Gefühl und Symmetrie',
      'other': 'Zwangsthema',
    });
    return '$_temp0';
  }

  @override
  String ocdTrackBlurb(String track) {
    String _temp0 = intl.Intl.selectLogic(track, {
      'contamination':
          'Für Ängste, dass etwas schmutzig, ansteckend oder unsicher zu berühren ist, und das folgende Waschen oder Reinigen.',
      'checking':
          'Für Schlösser, Herdplatten, Schalter, Nachrichten und anderes, zu dem Sie zurückkehren, weil es sich nicht sicher genug anfühlt.',
      'harm':
          'Für aufdringliche Gedanken über Schaden oder Themen, die gewalttätig, sexuell oder blasphemisch wirken, sowie folgende Zwangshandlungen oder Vermeidung.',
      'relationship':
          'Für wiederkehrende Zweifel daran, ob eine Beziehung richtig ist, ob Sie genug fühlen oder was der Zweifel bedeutet.',
      'justRight':
          'Für Dinge, die gleichmäßig, geordnet oder wiederholt sein müssen, bis sie sich richtig anfühlen.',
      'other': 'Ein nach einem Zwangsthema geordneter Übungspfad.',
    });
    return '$_temp0';
  }

  @override
  String ocdTrackTheme(String track) {
    String _temp0 = intl.Intl.selectLogic(track, {
      'contamination': 'Verunreinigung',
      'checking': 'Kontrollieren',
      'harm': 'Schadens- und Tabugedanken',
      'relationship': 'Beziehungszweifel',
      'justRight': 'Genau richtig',
      'other': 'Zwangsthema',
    });
    return '$_temp0';
  }

  @override
  String ocdTrackChecklistNote(String track) {
    String _temp0 = intl.Intl.selectLogic(track, {
      'relationship':
          'Die Y-BOCS-Checkliste entstand vor der Forschung zu beziehungsbezogenen Zwängen. Daher ist dieses Thema keine ihrer Kategorien. Sie können diesen Übungspfad trotzdem nutzen.',
      'other':
          'Dieses Thema ist nicht als Kategorie der Y-BOCS-Checkliste vertreten.',
    });
    return '$_temp0';
  }

  @override
  String ocdTrackWeek(String week) {
    String _temp0 = intl.Intl.selectLogic(week, {
      'ct1': 'Woche 1 · Berühren, dann warten',
      'ct2': 'Woche 2 · Einmal waschen, nicht dreimal',
      'ct3': 'Woche 3 · Mit nach Hause nehmen',
      'ck1': 'Woche 1 · Einmal schauen',
      'ck2': 'Woche 2 · Kein mentales Wiederholen',
      'ck3': 'Woche 3 · Ungeklärt lassen',
      'hm1': 'Woche 1 · Da sein lassen',
      'hm2': 'Woche 2 · Nicht mehr fragen',
      'hm3': 'Woche 3 · Kein innerer Gerichtsprozess',
      'rl1': 'Woche 1 · Nicht mehr testen',
      'rl2': 'Woche 2 · Keine Rückversicherung',
      'rl3': 'Woche 3 · Mit Vielleicht leben',
      'jr1': 'Woche 1 · Schief lassen',
      'jr2': 'Woche 2 · Nicht wiederholen',
      'jr3': 'Woche 3 · Gut genug',
      'other': 'Themenwoche',
    });
    return '$_temp0';
  }

  @override
  String ocdTrackTask(String task) {
    String _temp0 = intl.Intl.selectLogic(task, {
      'ct1a':
          'Etwas leicht unsauber Wirkendes berühren und die Hände fünf Minuten nicht waschen',
      'ct1b': 'Den Drang davor und danach festhalten, ohne zu waschen',
      'ct2a':
          'Einmal normal waschen und nicht zu einer zweiten Runde zurückkehren',
      'ct2b': 'Eine Oberfläche zu Hause eine Woche lang ungereinigt lassen',
      'ct3a':
          'An einen Ort gehen, der danach meist zum Waschen anregt, und zu Hause nicht waschen',
      'ct3b':
          'Die Vorhersage der Zwangsstörung neben dem tatsächlichen Geschehen notieren',
      'ck1a': 'Eine Sache einmal prüfen und ohne zweiten Blick weggehen',
      'ck1b': 'Einmal das Haus ohne abschließenden Rundgang verlassen',
      'ck2a':
          'Wenn der Drang zum mentalen Wiederholen kommt, den Zweifel ungeklärt lassen',
      'ck2b':
          'Eine Nachricht senden, ohne sie davor oder danach erneut zu lesen',
      'ck3a': 'Einen Tag lang nichts ein zweites Mal prüfen',
      'ck3b': 'Festhalten, was geschah und was die Zwangsstörung vorhersagte',
      'hm1a':
          'Einen aufdringlichen Gedanken eine Minute da sein lassen, ohne mit ihm zu streiten oder ihn wegzudrängen',
      'hm1b':
          'Die mentale Prüfung bemerken, bevor sie beginnt, und sie sein lassen',
      'hm2a':
          'Nicht fragen, ob Sie ein guter Mensch sind, und auch nicht nach einer Antwort suchen',
      'hm2b':
          'In einer Situation bleiben, die Sie wegen des Gedankens gemieden haben',
      'hm3a': 'Einen Tag lang Gefühle nicht als Beweis über sich selbst prüfen',
      'hm3b': 'Festhalten, wie die Woche war, ohne sich zu bewerten',
      'rl1a': 'Einen Verträglichkeitstest bemerken und einmal auslassen',
      'rl1b': 'Einen Beziehungszweifel zehn Minuten unbeantwortet lassen',
      'rl2a':
          'Einen Tag lang weder Partner, Freunde noch das Internet fragen, ob die Beziehung richtig ist',
      'rl2b': 'Etwas zusammen tun, ohne dabei Ihre Gefühle zu überwachen',
      'rl3a':
          'Mit „vielleicht, vielleicht auch nicht“ antworten, wenn die Frage kommt',
      'rl3b':
          'Über die Woche nachdenken, ohne eine Zukunftsentscheidung zu treffen',
      'jr1a':
          'Einen Gegenstand leicht versetzt lassen und das Gefühl da sein lassen',
      'jr1b': 'Etwas einmal tun, obwohl es sich nicht abgeschlossen anfühlt',
      'jr2a':
          'Eine Handlung nicht wiederholen, um sie richtig wirken zu lassen',
      'jr2b': 'Etwas schreiben, ohne den Wortlaut nachträglich auszugleichen',
      'jr3a': 'Einen Tag lang mehrere Dinge absichtlich unvollendet lassen',
      'jr3b':
          'Festhalten, was mit dem Nicht-richtig-Gefühl geschah, ohne es zu verändern',
      'other': 'Themenaufgabe',
    });
    return '$_temp0';
  }

  @override
  String ybocsQuestionPrompt(String question) {
    String _temp0 = intl.Intl.selectLogic(question, {
      'o_time': 'Wie viel meiner Zeit nehmen Zwangsgedanken ein?',
      'o_interfere': 'Wie sehr beeinträchtigen die Zwangsgedanken mein Leben?',
      'o_distress':
          'Wie viel Belastung verursachen die Zwangsgedanken bei mir?',
      'o_resist': 'Wie sehr versuche ich, den Zwangsgedanken zu widerstehen?',
      'o_control': 'Wie viel Kontrolle habe ich über die Zwangsgedanken?',
      'c_time':
          'Wie viel Zeit verbringe ich mit Zwangshandlungen wie Ritualen oder Kontrollieren?',
      'c_interfere':
          'Wie sehr beeinträchtigen die Zwangshandlungen mein Leben?',
      'c_distress':
          'Wie ängstlich oder aufgewühlt wäre ich, wenn ich die Zwangshandlung nicht ausführen könnte?',
      'c_resist': 'Wie sehr versuche ich, den Zwangshandlungen zu widerstehen?',
      'c_control': 'Wie viel Kontrolle habe ich über die Zwangshandlungen?',
      'other': 'Frage des Selbstchecks',
    });
    return '$_temp0';
  }

  @override
  String ybocsQuestionOption(String option) {
    String _temp0 = intl.Intl.selectLogic(option, {
      'o_time_0': 'Gar nicht',
      'o_time_1': 'Wenig: weniger als eine Stunde täglich oder gelegentlich',
      'o_time_2': 'Mäßig: 1 bis 3 Stunden täglich oder häufiges Eindringen',
      'o_time_3': 'Viel: 3 bis 8 Stunden täglich oder sehr häufiges Eindringen',
      'o_time_4': 'Fast ständig: mehr als 8 Stunden täglich',
      'o_interfere_0': 'Gar nicht',
      'o_interfere_1': 'Wenig: Sie beeinflussen mein Handeln kaum',
      'o_interfere_2':
          'Etwas: Sie beeinträchtigen mich, aber ich komme noch zurecht',
      'o_interfere_3': 'Stark: Sie behindern meinen Alltag deutlich',
      'o_interfere_4': 'So stark, dass ich kaum funktionieren kann',
      'o_distress_0': 'Keine',
      'o_distress_1': 'Wenig: nicht sehr beunruhigend',
      'o_distress_2': 'Mäßig: beunruhigend, aber handhabbar',
      'o_distress_3': 'Stark: sehr beunruhigend',
      'o_distress_4': 'Fast ständige, stark einschränkende Belastung',
      'o_resist_0':
          'Ich versuche immer zu widerstehen, oder sie treten kaum auf',
      'o_resist_1': 'Ich versuche meistens zu widerstehen',
      'o_resist_2': 'Ich bemühe mich teilweise zu widerstehen',
      'o_resist_3': 'Ich gebe fast allen ohne großen Widerstand nach',
      'o_resist_4': 'Ich gebe ihnen vollständig und bereitwillig nach',
      'o_control_0': 'Volle Kontrolle: Ich kann sie leicht beiseiteschieben',
      'o_control_1': 'Viel Kontrolle: Meist kann ich sie stoppen oder umlenken',
      'o_control_2': 'Etwas Kontrolle: Manchmal gelingt es, manchmal nicht',
      'o_control_3': 'Wenig Kontrolle: Ich kann sie selten stoppen',
      'o_control_4': 'Keine Kontrolle: Sie fühlen sich völlig unfreiwillig an',
      'c_time_0': 'Gar nicht',
      'c_time_1': 'Wenig: weniger als eine Stunde täglich oder gelegentlich',
      'c_time_2': 'Mäßig: 1 bis 3 Stunden täglich oder häufige Rituale',
      'c_time_3': 'Viel: 3 bis 8 Stunden täglich oder sehr häufige Rituale',
      'c_time_4': 'Fast ständig: mehr als 8 Stunden täglich',
      'c_interfere_0': 'Gar nicht',
      'c_interfere_1': 'Wenig: Sie beeinflussen mein Handeln kaum',
      'c_interfere_2':
          'Etwas: Sie beeinträchtigen mich, aber ich komme noch zurecht',
      'c_interfere_3': 'Stark: Sie behindern meinen Alltag deutlich',
      'c_interfere_4': 'So stark, dass ich kaum funktionieren kann',
      'c_distress_0': 'Gar nicht',
      'c_distress_1': 'Etwas unruhig',
      'c_distress_2': 'Mäßig ängstlich',
      'c_distress_3': 'Sehr ängstlich',
      'c_distress_4': 'Überwältigende, stark einschränkende Angst',
      'c_resist_0':
          'Ich versuche immer zu widerstehen, oder sie treten kaum auf',
      'c_resist_1': 'Ich versuche meistens zu widerstehen',
      'c_resist_2': 'Ich bemühe mich teilweise zu widerstehen',
      'c_resist_3': 'Ich gebe fast allen ohne großen Widerstand nach',
      'c_resist_4': 'Ich gebe ihnen vollständig und bereitwillig nach',
      'c_control_0': 'Volle Kontrolle: Ich kann mich leicht davon abhalten',
      'c_control_1': 'Viel Kontrolle: Meist kann ich aufhören oder aufschieben',
      'c_control_2': 'Etwas Kontrolle: Manchmal gelingt es, manchmal nicht',
      'c_control_3':
          'Wenig Kontrolle: Ich kann selten aufhören oder aufschieben',
      'c_control_4': 'Keine Kontrolle: Ich muss sie zu Ende führen',
      'other': 'Antwortoption',
    });
    return '$_temp0';
  }

  @override
  String ybocsCategoryTitle(String category) {
    String _temp0 = intl.Intl.selectLogic(category, {
      'aggressive': 'Aggressive oder schadensbezogene Themen',
      'contamination': 'Kontamination',
      'sexual': 'Sexuelle Themen',
      'hoarding_obs': 'Horten oder Aufbewahren',
      'religious': 'Religiöse oder moralische Skrupulosität',
      'symmetry_obs': 'Symmetrie oder Genauigkeit',
      'somatic': 'Körper oder Krankheit',
      'misc_obs': 'Andere Zwangsgedanken',
      'washing': 'Waschen oder Reinigen',
      'checking': 'Kontrollieren',
      'repeating': 'Wiederholungsrituale',
      'counting': 'Zählen',
      'ordering': 'Ordnen oder Ausrichten',
      'misc_comp': 'Andere Zwangshandlungen',
      'other': 'Anderes Thema',
    });
    return '$_temp0';
  }

  @override
  String ybocsSymptomLabel(String symptom) {
    String _temp0 = intl.Intl.selectLogic(symptom, {
      'agg_harm_self': 'Angst, ich könnte mir selbst schaden',
      'agg_harm_others': 'Angst, ich könnte jemand anderem schaden',
      'agg_violent': 'Gewalttätige oder schreckliche Bilder in meinem Kopf',
      'agg_blurt': 'Angst, Beleidigungen oder Obszönitäten herauszuplatzen',
      'agg_impulse': 'Angst, einem ungewollten Impuls zu folgen',
      'agg_responsible':
          'Angst, für etwas Schreckliches verantwortlich zu sein',
      'con_dirt': 'Sorge wegen Schmutz oder Keimen',
      'con_bodily': 'Ekel vor Körperausscheidungen oder Sekreten',
      'con_chemicals': 'Sorge wegen Haushaltschemikalien oder Reinigern',
      'con_ill': 'Angst, durch Kontamination krank zu werden',
      'con_spread': 'Angst, Kontamination auf andere zu übertragen',
      'con_sticky': 'Klebrige Stoffe oder Rückstände stören mich',
      'sex_forbidden':
          'Verbotene oder ungewollte sexuelle Gedanken oder Bilder',
      'sex_others': 'Sexuelle Gedanken über andere, die mich belasten',
      'sex_orientation': 'Ungewollte Zweifel an meiner sexuellen Orientierung',
      'sex_aggressive': 'Aggressive sexuelle Gedanken gegenüber anderen',
      'hoard_discard': 'Angst, etwas wegzuwerfen, das ich brauchen könnte',
      'hoard_value':
          'Gefühl, Dinge hätten einen Wert, den ich nicht loslassen kann',
      'rel_sacrilege': 'Sorge wegen Sakrileg oder Gotteslästerung',
      'rel_rightwrong': 'Übermäßige Sorge um Richtig und Falsch oder Moral',
      'rel_punish': 'Angst vor Strafe durch Gott oder das Schicksal',
      'sym_even':
          'Bedürfnis, dass Dinge gleichmäßig, ausgewogen oder „genau richtig“ sind',
      'sym_exact': 'Bedürfnis nach Genauigkeit, Ordnung oder Präzision',
      'sym_incomplete':
          'Gefühl der Unvollständigkeit, bis es sich richtig anfühlt',
      'som_illness': 'Übermäßige Sorge um Krankheit',
      'som_body': 'Übermäßige Sorge um ein Körperteil oder das Aussehen',
      'misc_know': 'Bedürfnis, Dinge zu wissen oder sich zu erinnern',
      'misc_saywrong': 'Angst, etwas Falsches zu sagen',
      'misc_lucky': 'Glücks- oder Unglückszahlen, Wörter oder Farben',
      'misc_sounds':
          'Aufdringliche Geräusche, Wörter oder Musik, die ich nicht stoppen kann',
      'misc_lose': 'Angst, Dinge zu verlieren',
      'wash_hands': 'Übermäßiges oder ritualisiertes Händewaschen',
      'wash_shower': 'Übermäßiges Duschen, Baden oder Pflegen',
      'wash_clean': 'Übermäßiges Reinigen von Haushaltsgegenständen',
      'wash_avoid': 'Dinge vermeiden, die ich als kontaminiert ansehe',
      'chk_locks': 'Schlösser, Geräte, Wasserhähne oder Herd kontrollieren',
      'chk_harm':
          'Kontrollieren, dass ich niemandem geschadet habe oder schaden werde',
      'chk_mistake': 'Kontrollieren, dass ich keinen Fehler gemacht habe',
      'chk_body': 'Meinen Körper auf Krankheitszeichen kontrollieren',
      'rep_reread': 'Erneutes Lesen oder Schreiben',
      'rep_routine':
          'Routinehandlungen wiederholen, etwa durch Türen gehen oder auf und ab gehen',
      'rep_untilright': 'Wiederholen, bis es sich „genau richtig“ anfühlt',
      'cnt_count': 'Gegenstände, Schritte oder Handlungen zählen',
      'cnt_numbers': 'Dinge eine bestimmte Anzahl von Malen tun',
      'ord_arrange': 'Dinge anordnen, bis sie symmetrisch oder genau sind',
      'ord_align': 'Gegenstände wiederholt ausrichten oder gerade stellen',
      'mc_mental':
          'Gedankliche Rituale wie stille Gebete, Sätze oder Überprüfen',
      'mc_reassure': 'Wiederholt um Bestätigung bitten oder beichten',
      'mc_touch': 'Dinge berühren, antippen oder reiben müssen',
      'mc_lists': 'Übermäßiges Erstellen von Listen',
      'mc_avoid': 'Situationen vermeiden, um einen Impuls zu verhindern',
      'other': 'Anderes Symptom',
    });
    return '$_temp0';
  }

  @override
  String ybocsSeverityBlurb(String severity) {
    String _temp0 = intl.Intl.selectLogic(severity, {
      'subclinical':
          'Dieser Gesamtwert liegt im subklinischen Y-BOCS-Bereich. Das Ergebnis ist eine Momentaufnahme, keine Diagnose.',
      'mild':
          'Dieser Gesamtwert liegt im leichten Y-BOCS-Bereich. Das Ergebnis ist eine Momentaufnahme, keine Diagnose.',
      'moderate':
          'Dieser Gesamtwert liegt im mittleren Y-BOCS-Bereich. Das Ergebnis ist eine Momentaufnahme, keine Diagnose.',
      'severe':
          'Dieser Gesamtwert liegt im schweren Y-BOCS-Bereich. Das Ergebnis ist eine Momentaufnahme, keine Diagnose. Erwägen Sie, die Auswirkungen mit einer qualifizierten Fachperson zu besprechen.',
      'extreme':
          'Dieser Gesamtwert liegt im extremen Y-BOCS-Bereich. Das Ergebnis ist eine Momentaufnahme, keine Diagnose. Erwägen Sie, sich zur Unterstützung an eine qualifizierte Fachperson zu wenden. Wenn Sie in unmittelbarer Gefahr sind, wenden Sie sich an die örtlichen Notfalldienste.',
      'other':
          'Dieser erfasste Gesamtwert ist eine Momentaufnahme, keine Diagnose.',
    });
    return '$_temp0';
  }

  @override
  String behavioralExperimentText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Verhaltensexperimente',
      'newAction': 'Neu',
      'subtitle':
          'Vergleichen Sie eine Vorhersage der Zwangsstörung mit dem, was Sie nach einer geplanten Handlung beobachten.',
      'loadError':
          'Ihre Experimente sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'deleteTitle': 'Dieses Experiment löschen?',
      'deleteBody':
          'Dadurch wird das Experiment dauerhaft von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Experiment löschen',
      'deleteSuccess': 'Experiment gelöscht.',
      'deleteError':
          'Dieses Experiment konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'statusPlanned': 'Geplant',
      'statusCompleted': 'Abgeschlossen',
      'outcomeLabel': 'Was passiert ist',
      'learningLabel': 'Meine Notiz',
      'recordAction': 'Beobachtung festhalten',
      'emptyTitle': 'Ein Verhaltensexperiment planen',
      'emptyBody':
          'Notieren Sie die Vorhersage der Zwangsstörung, wählen Sie eine kleine Handlung und halten Sie später Ihre Beobachtung fest.',
      'emptyAction': 'Neues Experiment',
      'outcomeEditorTitle': 'Beobachtung festhalten',
      'newEditorTitle': 'Neues Experiment',
      'predictedLabel': 'Die Zwangsstörung sagte voraus',
      'testActionLabel': 'Geplante Handlung',
      'outcomeInputLabel': 'Was ist tatsächlich passiert?',
      'outcomeInputHint':
          'Halten Sie Ihre Beobachtung fest, ohne das Ergebnis zu bewerten',
      'learningInputLabel': 'Möchten Sie etwas notieren? (optional)',
      'learningInputHint': 'Ein Detail, an das Sie sich erinnern möchten',
      'predictionInputLabel': 'Was sagt die Zwangsstörung voraus?',
      'predictionInputHint':
          'Zum Beispiel: Wenn ich nicht noch einmal kontrolliere, wird das Haus überflutet',
      'confidenceQuestion': 'Wie sicher fühlt sich die Vorhersage an?',
      'experimentInputLabel': 'Mit welcher Handlung prüfen Sie die Vorhersage?',
      'experimentInputHint':
          'Zum Beispiel: Nach einer normalen Kontrolle gehen und beobachten, was passiert',
      'saveOutcome': 'Beobachtung speichern',
      'saveExperiment': 'Experiment speichern',
      'outcomeValidation':
          'Fügen Sie eine kurze Notiz zu Ihrer Beobachtung hinzu.',
      'planValidation':
          'Fügen Sie sowohl die Vorhersage der Zwangsstörung als auch Ihre geplante Handlung hinzu.',
      'outcomeSaveSuccess': 'Beobachtung gespeichert.',
      'planSaveSuccess':
          'Experiment gespeichert. Halten Sie nach der Durchführung fest, was passiert ist.',
      'saveError':
          'Dieses Experiment konnte nicht gespeichert werden. Ihr Text ist noch vorhanden. Bitte versuchen Sie es erneut.',
      'other': 'Verhaltensexperiment',
    });
    return '$_temp0';
  }

  @override
  String behavioralExperimentConfidence(String percent) {
    return '$percent sicher';
  }

  @override
  String behavioralExperimentCardSummary(
    String status,
    String date,
    String confidence,
    String prediction,
    String experiment,
  ) {
    return '$status · $date · $confidence. Vorhersage: $prediction. Geplante Handlung: $experiment.';
  }

  @override
  String exposureReflectionText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Reflexionen nach Expositionen',
      'newAction': 'Neu',
      'subtitle':
          'Halten Sie fest, was Ihnen nach einer Exposition aufgefallen ist. Ergänzen Sie nur Details, die Ihnen nützlich erscheinen.',
      'loadError':
          'Ihre Reflexionen sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'deleteTitle': 'Diese Reflexion löschen?',
      'deleteBody':
          'Dadurch wird die Reflexion dauerhaft von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Reflexion löschen',
      'deleteSuccess': 'Reflexion gelöscht.',
      'deleteError':
          'Diese Reflexion konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'emptyTitle': 'Über eine Exposition nachdenken',
      'emptyBody':
          'Halten Sie fest, was passiert ist, was die Zwangsstörung vorhergesagt hat und woran Sie sich erinnern möchten. Nur die erste Frage ist erforderlich.',
      'emptyAction': 'Neue Reflexion',
      'editorTitle': 'Neue Reflexion',
      'whatHappenedLabel': 'Was ist passiert?',
      'whatHappenedHint':
          'Die Exposition oder Übung, die Sie durchgeführt haben',
      'predictionLabel': 'Was hat die Zwangsstörung vorhergesagt?',
      'predictionHint':
          'Das Ergebnis, das laut der Zwangsstörung eintreten könnte',
      'actualLabel': 'Was haben Sie beobachtet?',
      'actualHint': 'Was während oder nach der Exposition passiert ist',
      'learningLabel': 'Möchten Sie sich an etwas erinnern? (optional)',
      'learningHint': 'Ein Detail, das später nützlich sein könnte',
      'nextTimeLabel': 'Möchten Sie etwas ändern? (optional)',
      'nextTimeHint': 'Lassen Sie dies leer, wenn Ihnen nichts einfällt',
      'saveAction': 'Reflexion speichern',
      'validation':
          'Beginnen Sie mit einer kurzen Notiz darüber, was passiert ist. Die übrigen Fragen sind optional.',
      'saveSuccess': 'Reflexion gespeichert.',
      'saveError':
          'Diese Reflexion konnte nicht gespeichert werden. Ihr Text ist noch vorhanden. Bitte versuchen Sie es erneut.',
      'other': 'Expositionsreflexion',
    });
    return '$_temp0';
  }

  @override
  String exposureReflectionCardSummary(String date, String whatHappened) {
    return '$date. Was passiert ist: $whatHappened.';
  }

  @override
  String implementationIntentionText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Wenn-dann-Pläne',
      'newAction': 'Neu',
      'subtitle':
          'Verbinden Sie eine Situation mit einer Reaktion, die Sie dann ausprobieren möchten.',
      'loadError':
          'Ihre Wenn-dann-Pläne sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'deleteTitle': 'Diesen Wenn-dann-Plan löschen?',
      'deleteBody':
          'Dadurch wird der Plan dauerhaft von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Wenn-dann-Plan löschen',
      'deleteSuccess': 'Wenn-dann-Plan gelöscht.',
      'deleteError':
          'Dieser Wenn-dann-Plan konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'emptyTitle': 'Einen Wenn-dann-Plan erstellen',
      'emptyBody':
          'Notieren Sie eine Situation und die Reaktion, die Sie dann ausprobieren möchten.',
      'emptyAction': 'Neuer Wenn-dann-Plan',
      'editorTitle': 'Neuer Wenn-dann-Plan',
      'triggerLabel': 'Wenn…',
      'triggerHint':
          'Die Situation, zum Beispiel: Ich bemerke den Drang, um Rückversicherung zu bitten',
      'responseLabel': 'dann werde ich…',
      'responseHint':
          'Die Reaktion, die Sie ausprobieren möchten, zum Beispiel: aufschreiben, was mir auffällt',
      'saveAction': 'Wenn-dann-Plan speichern',
      'validation':
          'Fügen Sie sowohl die Situation als auch die Reaktion hinzu, die Sie ausprobieren möchten.',
      'saveSuccess': 'Wenn-dann-Plan gespeichert.',
      'saveError':
          'Dieser Wenn-dann-Plan konnte nicht gespeichert werden. Ihr Text ist noch vorhanden. Bitte versuchen Sie es erneut.',
      'other': 'Wenn-dann-Plan',
    });
    return '$_temp0';
  }

  @override
  String implementationIntentionStatement(String trigger, String response) {
    return 'Wenn $trigger, dann werde ich $response.';
  }

  @override
  String uncertaintyTrainingText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Ungewissheit üben',
      'subtitle': 'Üben Sie, Nichtwissen Raum zu geben.',
      'loadError':
          'Die Übungszahlen sind derzeit nicht verfügbar. Sie können die Übungen trotzdem öffnen.',
      'whyLabel': 'ÜBER DIESE ÜBUNG',
      'willingnessLabel': 'Wie bereit waren Sie, das Nichtwissen auszuhalten?',
      'noteLabel': 'Notiz (optional)',
      'noteHint': 'Was ist Ihnen aufgefallen?',
      'saveAction': 'Übung festhalten',
      'saveSuccess': 'Übung festgehalten.',
      'saveError':
          'Diese Übung konnte nicht festgehalten werden. Ihre Notiz ist noch vorhanden. Bitte versuchen Sie es erneut.',
      'other': 'Ungewissheitsübung',
    });
    return '$_temp0';
  }

  @override
  String uncertaintyExerciseTitle(String exercise) {
    String _temp0 = intl.Intl.selectLogic(exercise, {
      'maybe': 'Vielleicht, vielleicht auch nicht',
      'unanswered': 'Unbeantwortet lassen',
      'resist': 'Gewissheitssuche pausieren',
      'other': 'Ungewissheitsübung',
    });
    return '$_temp0';
  }

  @override
  String uncertaintyExerciseIntro(String exercise) {
    String _temp0 = intl.Intl.selectLogic(exercise, {
      'maybe':
          'Wenn die Zwangsstörung Gewissheit verlangt, antworten Sie versuchsweise mit „vielleicht, vielleicht auch nicht“ und richten Sie Ihre Aufmerksamkeit wieder auf das, was Sie getan haben.',
      'unanswered':
          'Lassen Sie eine wiederkehrende Frage offen, statt sie zu klären.',
      'resist':
          'Bemerken Sie den Drang zu kontrollieren, zu suchen oder um Rückversicherung zu bitten, und entscheiden Sie sich für diese Übung, ihm nicht zu folgen.',
      'other': 'Eine Übung, bei der Ungewissheit präsent bleiben darf.',
    });
    return '$_temp0';
  }

  @override
  String uncertaintyExerciseWhy(String exercise) {
    String _temp0 = intl.Intl.selectLogic(exercise, {
      'maybe':
          'Diese Übung dient dazu, eine Frage ungeklärt zu lassen, ohne weitere Rückversicherung hinzuzufügen.',
      'unanswered': 'Diese Übung dient dazu, eine Frage offen zu lassen.',
      'resist':
          'Mit dieser Übung halten Sie bewusstes Üben ohne Gewissheitssuche fest.',
      'other': 'Dies ist eine Selbsthilfeübung, um Ungewissheit Raum zu geben.',
    });
    return '$_temp0';
  }

  @override
  String uncertaintyExercisePrompt(String exercise) {
    String _temp0 = intl.Intl.selectLogic(exercise, {
      'maybe':
          'Wählen Sie eine Sorge und antworten Sie mit „vielleicht, vielleicht auch nicht“. Bemerken Sie, was da ist, ohne es klären zu wollen.',
      'unanswered':
          'Wählen Sie eine Frage, die Sie sonst klären würden, und lassen Sie sie für diese Übung unbeantwortet.',
      'resist':
          'Bemerken Sie einen Drang nach Gewissheit und lassen Sie ihn für diese Übung unbeantwortet.',
      'other':
          'Wählen Sie eine kleine Möglichkeit, Ungewissheit für diese Übung ungeklärt zu lassen.',
    });
    return '$_temp0';
  }

  @override
  String uncertaintyPracticeCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Übungen',
      one: '1 Übung',
    );
    return '$_temp0';
  }

  @override
  String uncertaintyExerciseSummary(String title, String intro) {
    return '$title. $intro';
  }

  @override
  String uncertaintyExerciseSummaryWithCount(
    String title,
    String intro,
    int count,
  ) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Übungen festgehalten.',
      one: '1 Übung festgehalten.',
    );
    return '$title. $intro $_temp0';
  }

  @override
  String uncertaintyWillingness(int value) {
    return 'Bereitschaft $value von 10';
  }

  @override
  String actionPlanText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'title': 'Handlungsplaner',
      'newAction': 'Neu',
      'subtitle':
          'Halten Sie eine Situation und die Reaktion fest, die Sie ausprobieren möchten.',
      'loadError':
          'Ihre Handlungspläne sind derzeit nicht verfügbar. Bitte versuchen Sie es erneut.',
      'deleteTitle': 'Diesen Handlungsplan löschen?',
      'deleteBody':
          'Dadurch wird der Plan dauerhaft von diesem Gerät entfernt.',
      'cancel': 'Abbrechen',
      'deleteAction': 'Löschen',
      'deleteTooltip': 'Handlungsplan löschen',
      'deleteSuccess': 'Handlungsplan gelöscht.',
      'deleteError':
          'Dieser Handlungsplan konnte nicht gelöscht werden. Bitte versuchen Sie es erneut.',
      'statePlanned': 'Geplant',
      'stateCompleted': 'Als abgeschlossen markiert',
      'toggleMarkComplete': 'Handlungsplan als abgeschlossen markieren',
      'toggleMarkIncomplete': 'Handlungsplan als nicht abgeschlossen markieren',
      'toggleSuccessComplete': 'Handlungsplan als abgeschlossen markiert.',
      'toggleSuccessIncomplete':
          'Handlungsplan als nicht abgeschlossen markiert.',
      'toggleError':
          'Dieser Handlungsplan konnte nicht aktualisiert werden. Der vorherige Status wird weiterhin angezeigt. Bitte versuchen Sie es erneut.',
      'emptyTitle': 'Einen Handlungsplan erstellen',
      'emptyBody':
          'Notieren Sie eine Situation und die Reaktion, die Sie dann ausprobieren möchten.',
      'emptyAction': 'Neuer Handlungsplan',
      'editorTitle': 'Neuer Handlungsplan',
      'situationLabel': 'Wenn die Zwangsstörung auftritt',
      'situationHint':
          'Zum Beispiel: Ich bemerke den Drang, nach einem Symptom zu suchen',
      'actionLabel': 'Reaktion, die ich ausprobieren möchte',
      'actionHint':
          'Zum Beispiel: 15 Minuten warten, bevor ich entscheide, ob ich suche',
      'dateLabel': 'Datum (optional)',
      'pickDate': 'Datum auswählen',
      'clearDate': 'Datum entfernen',
      'notesLabel': 'Notizen (optional)',
      'notesHint': 'Alles, woran Sie sich erinnern möchten',
      'saveAction': 'Handlungsplan speichern',
      'validation':
          'Fügen Sie sowohl die Situation als auch die Reaktion hinzu, die Sie ausprobieren möchten.',
      'saveSuccess': 'Handlungsplan gespeichert.',
      'saveError':
          'Dieser Handlungsplan konnte nicht gespeichert werden. Ihr Text ist noch vorhanden. Bitte versuchen Sie es erneut.',
      'other': 'Handlungsplan',
    });
    return '$_temp0';
  }

  @override
  String actionPlanCardSummary(String status, String situation, String action) {
    return '$status. Situation: $situation. Geplante Reaktion: $action.';
  }

  @override
  String actionPlanDateSummary(String date) {
    return 'Geplantes Datum: $date.';
  }

  @override
  String settingsText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'proActiveMessage': 'Patterns Pro ist auf diesem Gerät aktiv.',
      'welcomeScheduled':
          'Die Willkommensseiten werden beim nächsten Öffnen von Patterns angezeigt.',
      'exportPromptTitle': 'Daten exportieren?',
      'exportPromptBody':
          'Patterns erstellt eine unverschlüsselte ZIP-Sicherung Ihrer lokalen Einträge. Speichern Sie sie an einem privaten Ort.',
      'exportBackupAction': 'ZIP-Sicherung exportieren',
      'exportDialogTitle': 'Patterns-Daten exportieren',
      'exportSucceeded': 'Daten exportiert.',
      'exportFailed':
          'Der Export ist fehlgeschlagen. Ihre Daten sind unverändert. Bitte versuchen Sie es erneut.',
      'importPromptTitle': 'Daten importieren?',
      'importPromptBody':
          'Wählen Sie eine ZIP- oder JSON-Sicherung von Patterns. Vor dem Ersetzen Ihrer aktuellen Einträge können Sie den Inhalt prüfen.',
      'chooseBackupAction': 'Sicherung auswählen',
      'importDialogTitle': 'Patterns-Sicherung auswählen',
      'backupUnreadable':
          'Patterns konnte diese Sicherungsdatei nicht lesen. Wählen Sie eine andere Datei.',
      'backupInvalid':
          'Dies ist keine gültige Patterns-Sicherung. Ihre aktuellen Daten sind unverändert.',
      'importFailed':
          'Der Import ist fehlgeschlagen. Ihre aktuellen Daten sind unverändert. Bitte versuchen Sie es erneut.',
      'importPreviewTitle': 'Aktuelle Daten ersetzen?',
      'importPreviewIntro':
          'Diese Sicherung enthält die folgenden lokalen Einträge. Beim Import werden Ihre aktuellen Einträge ersetzt.',
      'replaceAction': 'Daten ersetzen',
      'importSucceeded': 'Daten importiert.',
      'wipePromptTitle': 'Alle lokalen Daten löschen?',
      'wipePromptBody':
          'Dadurch werden lokale Tagebucheinträge, Aufzeichnungen zu Zwangsmomenten, der Verlauf von Selbsthilfeübungen, lokal gespeicherte Materialien und App-Einstellungen dauerhaft von diesem Gerät gelöscht. Dies kann nicht rückgängig gemacht werden. Ihr Patterns-Pro-Kauf bleibt mit Ihrem App-Store-Konto verknüpft, aber dieses Gerät vergisst die lokale Freischaltung. Sie können sie danach wiederherstellen.',
      'wipeAction': 'Daten löschen',
      'wipeSucceeded': 'Lokale Daten gelöscht.',
      'wipeFailed':
          'Patterns konnte das Löschen der lokalen Daten nicht abschließen. Bitte versuchen Sie es erneut.',
      'appLockDisabled': 'App-Sperre deaktiviert.',
      'deviceLockUnavailable':
          'Die Gerätesperre ist nicht verfügbar. Richten Sie einen Gerätecode oder biometrische Daten ein und versuchen Sie es erneut.',
      'appLockReason': 'Patterns entsperren, um die App-Sperre zu aktivieren.',
      'appLockEnabled': 'App-Sperre aktiviert.',
      'appLockTemporaryLockout':
          'Zu viele Versuche. Versuchen Sie es gleich noch einmal.',
      'appLockBiometricLockout':
          'Die biometrische Authentifizierung ist gesperrt. Entsperren Sie zuerst Ihr Gerät mit dem Gerätecode.',
      'appLockEnableFailed':
          'Patterns konnte die App-Sperre nicht ändern. Bitte versuchen Sie es erneut.',
      'reminderOff': 'Tägliche Erinnerung deaktiviert.',
      'notificationsUnavailable':
          'Benachrichtigungen für Patterns sind ausgeschaltet. Aktivieren Sie sie in den Geräteeinstellungen, um Erinnerungen zu erhalten.',
      'reminderOn': 'Tägliche Erinnerung aktiviert.',
      'reminderChangeFailed':
          'Patterns konnte die Erinnerung nicht ändern. Ihre vorherige Einstellung bleibt bestehen.',
      'analyticsChangeFailed':
          'Patterns konnte die anonyme Nutzungsfreigabe nicht ändern. Ihre vorherige Einstellung bleibt bestehen.',
      'privacyPolicyFailed':
          'Patterns konnte die Datenschutzrichtlinie nicht öffnen. Bitte versuchen Sie es erneut.',
      'other': 'Einstellungen',
    });
    return '$_temp0';
  }

  @override
  String settingsBackupJournalCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Tagebucheinträge',
      one: '1 Tagebucheintrag',
      zero: 'Keine Tagebucheinträge',
    );
    return '$_temp0';
  }

  @override
  String settingsBackupOcdCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Zwangsmomente',
      one: '1 Zwangsmoment',
      zero: 'Keine Zwangsmomente',
    );
    return '$_temp0';
  }

  @override
  String settingsBackupDelayCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Aufschubsitzungen',
      one: '1 Aufschubsitzung',
      zero: 'Keine Aufschubsitzungen',
    );
    return '$_temp0';
  }

  @override
  String settingsBackupErpPlanCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count ERP-Pläne',
      one: '1 ERP-Plan',
      zero: 'Keine ERP-Pläne',
    );
    return '$_temp0';
  }

  @override
  String settingsBackupErpPracticeCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count ERP-Übungen',
      one: '1 ERP-Übung',
      zero: 'Keine ERP-Übungen',
    );
    return '$_temp0';
  }

  @override
  String settingsBackupRecoveryCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count weitere Einträge aus Selbsthilfeübungen',
      one: '1 weiterer Eintrag aus Selbsthilfeübungen',
      zero: 'Keine weiteren Einträge aus Selbsthilfeübungen',
    );
    return '$_temp0';
  }

  @override
  String settingsBackupSelfCheckCount(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count Y-BOCS-Selbstchecks',
      one: '1 Y-BOCS-Selbstcheck',
      zero: 'Keine Y-BOCS-Selbstchecks',
    );
    return '$_temp0';
  }

  @override
  String settingsReminderSetFor(String time) {
    return 'Erinnerung auf $time eingestellt.';
  }

  @override
  String get appUnlockReason => 'Patterns entsperren, um fortzufahren.';

  @override
  String get appLockUnavailableDisabled =>
      'Die biometrische Authentifizierung ist nicht verfügbar. Die App-Sperre wurde deaktiviert.';

  @override
  String get appLockTemporarilyUnavailable =>
      'Die biometrische Authentifizierung ist gerade nicht verfügbar. Bitte versuchen Sie es gleich noch einmal.';

  @override
  String get appLockNeedsDeviceLock =>
      'Richten Sie in den Geräteeinstellungen eine Displaysperre ein, um Patterns zu entsperren.';

  @override
  String get appUnlockFailed =>
      'Patterns konnte nicht entsperrt werden. Bitte versuchen Sie es erneut.';

  @override
  String get privacyScreenLabel => 'Patterns-Datenschutzbildschirm';

  @override
  String get unlockingAction => 'Wird entsperrt…';

  @override
  String get unlockAction => 'Entsperren';

  @override
  String get analyticsPromptTitle => 'Patterns verbessern helfen?';

  @override
  String get analyticsPromptBody =>
      'Teilen Sie anonyme Ereignisse zur Funktionsnutzung, um Patterns zu verbessern. Tagebucheinträge, Inhalte zur Zwangsstörung, Belastungswerte, Notizen, erstellte Zusammenfassungen, Gebietsschema und Sprachauswahl werden nie einbezogen. Die Freigabe bleibt aus, bis Sie sich dafür entscheiden.';

  @override
  String get notNowAction => 'Nicht jetzt';

  @override
  String get shareAnonymousUsageAction => 'Anonyme Nutzung teilen';

  @override
  String shellText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'sectionTodayBody':
          'Wählen Sie einen hilfreichen nächsten Schritt oder sehen Sie sich einfach Ihre Aufzeichnungen an.',
      'sectionJournalBody':
          'Schreiben Sie nur auf, was Ihnen nützlich erscheint. Ihre Worte bleiben auf diesem Gerät unverändert.',
      'sectionTrackBody':
          'Halten Sie einen Zwangsgedanken oder eine Zwangshandlung und die von Ihnen gewählte Reaktion fest.',
      'sectionRecoveryBody':
          'Öffnen Sie eine Selbsthilfeübung oder üben Sie in Ihrem eigenen Tempo.',
      'sectionInsightsBody':
          'Sehen Sie sich sachliche Muster in Ihren aufgezeichneten Aktivitäten und Messwerten an.',
      'gotIt': 'Verstanden',
      'tourFinalTitle': 'Das war die Tour',
      'tourFinalBody':
          'Ein kurzer Y-BOCS-Selbstcheck kann jederzeit einen Ausgangswert festhalten. Er ist optional, keine Diagnose und keine Notfallhilfe.',
      'takeSelfCheck': 'Selbstcheck starten',
      'skip': 'Überspringen',
      'next': 'Weiter',
      'addPrompt': 'Was möchten Sie hinzufügen?',
      'addJournal': 'Tagebucheintrag',
      'addOcd': 'Zwangsmoment',
      'addErp': 'Geführte ERP-Übung',
      'addDelay': 'Drang aufschieben',
      'firstSelfCheckBody':
          'Ihr Selbstcheck ist auf diesem Gerät gespeichert. Das Ergebnis ist eine Momentaufnahme, keine Diagnose.',
      'firstExploreTitle': 'Willkommen bei Patterns',
      'firstExploreBody': 'Sehen Sie sich in Ihrem eigenen Tempo um.',
      'setReminder': 'Sanfte Erinnerung',
      'goToSpace': 'Zu meinem Bereich',
      'reminderPrompt': 'Wann soll Patterns Sie erinnern?',
      'notificationsOff':
          'Benachrichtigungen für Patterns sind ausgeschaltet. Sie können sie in den Geräteeinstellungen aktivieren.',
      'reminderSet':
          'Erinnerung eingestellt. Sie können sie in den Einstellungen ändern oder ausschalten.',
      'reminderFailed':
          'Patterns konnte die Erinnerung nicht einstellen. Es wurde keine Erinnerung aktiviert. Bitte versuchen Sie es erneut.',
      'other': 'Patterns',
    });
    return '$_temp0';
  }

  @override
  String tourProgress(int current, int total) {
    return 'Schritt $current von $total';
  }

  @override
  String completionAnnouncement(String title, String body) {
    return '$title. $body';
  }

  @override
  String copingLibraryText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'intro': 'Hilfreiche Wege, einen schweren Moment zu überstehen.',
      'duringUrges': 'Bei Zwangsimpulsen',
      'duringAnxiety': 'Bei Angst',
      'breathingTitle': 'Tiefes Atmen',
      'breathingBody':
          'Atmen Sie langsamer aus. Atmen Sie 4 Sekunden ein und 6 Sekunden aus. Ein längeres Ausatmen zeigt Ihrem Körper, dass er zur Ruhe kommen darf.',
      'groundingTitle': 'Erden (5-4-3-2-1)',
      'groundingBody':
          'Nennen Sie 5 Dinge, die Sie sehen, 4, die Sie fühlen, 3, die Sie hören, 2, die Sie riechen, und 1, das Sie schmecken. Kommen Sie so ins Hier und Jetzt zurück.',
      'urgeSurfingTitle': 'Urge-Surfing',
      'urgeSurfingBody':
          'Stellen Sie sich den Impuls als Welle vor. Beobachten Sie, wie sie von selbst ansteigt, ihren Höhepunkt erreicht und abflacht. Sie müssen nicht handeln. Er geht immer vorüber.',
      'acceptanceTitle': 'Akzeptierende Sätze',
      'acceptanceBody':
          'Versuchen Sie: „Das ist nur ein aufdringlicher Gedanke. Ich kann ihn da sein lassen, ohne darauf zu reagieren.“',
      'observationTitle': 'Achtsames Beobachten',
      'observationBody':
          'Beobachten Sie den Gedanken wie eine vorüberziehende Wolke. Bemerken Sie ihn, nennen Sie ihn „einen Gedanken“ und lassen Sie ihn weiterziehen.',
      'relaxationTitle': 'Progressive Muskelentspannung',
      'relaxationBody':
          'Spannen Sie jede Muskelgruppe etwa 5 Sekunden lang an und lassen Sie dann los, von den Füßen bis zum Gesicht. Spüren Sie den Unterschied beim Loslassen.',
      'mindfulnessTitle': 'Achtsamkeit',
      'mindfulnessBody':
          'Lassen Sie Ihre Aufmerksamkeit auf Ihrem Atem ruhen. Wenn Ihre Gedanken abschweifen, holen Sie sie sanft und ohne Bewertung zurück.',
      'compassionTitle': 'Selbstmitgefühl',
      'compassionBody':
          'Sprechen Sie mit sich selbst wie mit einem guten Freund: „Das ist schwer, und ich gebe mein Bestes.“',
      'walkTitle': 'Spazieren gehen',
      'walkBody':
          'Gehen Sie langsam spazieren und lassen Sie Ihre Aufmerksamkeit auf jedem Schritt und der Luft auf Ihrer Haut ruhen. Bewegung hilft, Angst durchziehen zu lassen.',
      'other': 'Bewältigungsstrategie',
    });
    return '$_temp0';
  }

  @override
  String dataErrorText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'newerTitle': 'Diese Daten brauchen eine neuere Version von Patterns',
      'newerBody':
          'Ihre Einträge wurden mit einer neueren Version von Patterns gespeichert. Aktualisieren Sie die App im App Store, um sie zu öffnen. Nichts wurde geändert oder gelöscht.',
      'unreadableTitle': 'Patterns konnte Ihre Daten nicht öffnen',
      'unreadableBody':
          'Ihre Einträge sind weiterhin auf diesem iPhone und wurden nicht verändert. Versuchen Sie es erneut. Wenn das weiterhin passiert, finden Sie Hilfe unter patternsocd.com.',
      'retry': 'Erneut versuchen',
      'help': 'Hilfe erhalten',
      'other': 'Patterns konnte Ihre Daten nicht öffnen',
    });
    return '$_temp0';
  }

  @override
  String get settingsStoreOpenFailed =>
      'Der Store konnte nicht geöffnet werden. Bitte versuchen Sie es erneut.';

  @override
  String settingsEmailOpenFailed(String email) {
    return 'E-Mail konnte nicht geöffnet werden. Sie können an $email schreiben.';
  }

  @override
  String get journalSaveError =>
      'Ihr Eintrag konnte nicht gespeichert werden. Bitte versuchen Sie es erneut.';

  @override
  String onboardingText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'welcomeHeadline': 'Mehr Raum für ein Leben jenseits der Zwangsstörung.',
      'welcomeBody':
          'Ein privater Ort, um ERP zu üben, mit Unsicherheit umzugehen, Ihre Muster zu verstehen und auf das hinzuarbeiten, was Ihnen wichtig ist.',
      'immediateAccess': 'Brauchen Sie sofort eine Übung?',
      'privacyLine':
          'Ihre Daten zur Zwangsstörung werden auf Ihrem Gerät gespeichert. Kein Konto nötig.',
      'continue': 'Weiter',
      'skip': 'Überspringen',
      'skipQuestions': 'Fragen überspringen',
      'multiHint': 'Wählen Sie so viele, wie Sie möchten.',
      'whyHeadline': 'Entstanden aus eigener Erfahrung mit Zwängen.',
      'whyBody1':
          'Ich lebe selbst mit einer Zwangsstörung und weiß, wie erschöpfend es sein kann, wenn sich so viel vom Tag um Gedanken, Zweifel und Zwangshandlungen dreht.',
      'whyBody2':
          'Ich habe Patterns gebaut, um den Raum zu schaffen, den ich mir selbst gewünscht habe: einen privaten Ort, um ERP zu üben, meine Erfahrungen zu verstehen und mehr Raum für das zu schaffen, was wichtig ist.',
      'whyBody3':
          'Ich hoffe, Patterns kann auch Sie auf Ihrem Weg sinnvoll begleiten.',
      'whySignature': 'Aftaab, der Mensch hinter Patterns',
      'privacyHeadline': 'Ihr Raum bleibt Ihrer.',
      'privacyNoAccount': 'Kein Konto erforderlich.',
      'privacyLocal':
          'Ihr Tagebuch, Ihre Einträge zur Zwangsstörung und Ihre Übungen werden auf diesem Gerät gespeichert.',
      'privacyAnswers':
          'Ihre Antworten auf diese Fragen werden auf diesem Gerät gespeichert und nie an uns gesendet.',
      'privacyNoSync':
          'Es gibt keine Cloud-Synchronisierung mit unseren Servern. Die eigene Sicherung Ihres Telefons (Google oder iCloud) kann Patterns enthalten, wie Ihre anderen Apps.',
      'privacyControl':
          'Sie können Ihre Daten jederzeit in den Einstellungen exportieren, ändern oder löschen.',
      'analyticsTitle': 'Patterns verbessern helfen',
      'analyticsBody':
          'Wenn Sie dies einschalten, sendet Patterns anonyme Nutzungsereignisse, etwa welche Übungen geöffnet wurden, damit wir sehen, was hilft. Ihr Tagebuch, Ihre Einträge zur Zwangsstörung und Ihre Antworten hier sind nie enthalten. Sie können es jederzeit in den Einstellungen ausschalten.',
      'safetyBody':
          'Patterns ist eine Selbsthilfe-Begleitung. Es ersetzt keine professionelle Behandlung und keine Notfallhilfe. Wenn Sie in unmittelbarer Gefahr sind, wenden Sie sich an den örtlichen Notruf.',
      'safetyAction': 'Hilfe für einen schwierigen Moment',
      'toolkitHeadline': 'Hier beginnt Ihr Weg.',
      'toolkitBody':
          'Nach dem, was Sie erzählt haben, könnten Sie hier anfangen.',
      'toolkitStandardBody': 'Hier könnten Sie anfangen.',
      'goToSpace': 'Zu meinem Bereich',
      'trackerLine': 'Zwangsmomente im Bereich Erfassen festhalten.',
      'proTag': 'Pro',
      'freeTag': 'Kostenlos',
      'exampleTag': 'Beispiel',
      'inviteTitle': 'Patterns persönlich machen',
      'inviteBody':
          'Beantworten Sie ein paar kurze Fragen, um Übungen zu finden, die zu Ihren Zielen passen.',
      'inviteAction': 'Patterns anpassen',
      'preferencesTitle': 'Ihre Angaben',
      'preferencesSubtitle': 'Ihre Antworten aus der Einführung',
      'preferencesIntro':
          'Diese Antworten bestimmen, was Patterns vorschlägt. Sie werden auf diesem Gerät gespeichert, nie an uns gesendet und ändern nie, was Sie nutzen können.',
      'notAnswered': 'Nicht beantwortet',
      'valuesRemindersTitle': 'An Wichtiges erinnern',
      'valuesRemindersBody':
          'Ab und zu auf Heute und vor einer Übung zeigen, wofür Sie mehr Raum möchten.',
      'resetTitle': 'Personalisierung zurücksetzen',
      'resetBody':
          'Ihre Antworten löschen. Ihr Tagebuch, Ihre Einträge und Käufe bleiben erhalten.',
      'resetConfirm': 'Zurücksetzen',
      'resetDone': 'Ihre Personalisierung wurde zurückgesetzt.',
      'suggestedTitle': 'Vorschläge für Sie',
      'journalLine': 'Dinge aufschreiben und über Ihre Übungen nachdenken.',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingQuestionText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'bringsYouTitle': 'Was führt Sie zu Patterns?',
      'bringsYouHint': 'Finden wir einen guten Ausgangspunkt für Sie.',
      'erpFamiliarityTitle':
          'Kennen Sie Exposition mit Reaktionsverhinderung (ERP)?',
      'erpFamiliarityHint': 'Wählen Sie, was am ehesten passt.',
      'diagnosisTitle': 'Wurde bei Ihnen eine Zwangsstörung diagnostiziert?',
      'diagnosisHint': 'Diese Frage ist freiwillig.',
      'themesTitle': 'Wo zeigt sich die Zwangsstörung bei Ihnen meist?',
      'themesHint':
          'Sie können mehreres auswählen oder die Frage überspringen.',
      'valuesTitle': 'Wofür möchten Sie mehr Raum in Ihrem Leben?',
      'valuesHint': 'Denken Sie an das, was Ihnen wichtig ist.',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingOptionText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'bringsYou_compulsions':
          'Ich möchte mit meinen Zwangshandlungen umgehen.',
      'bringsYou_understand':
          'Ich möchte meine Zwangsstörung besser verstehen.',
      'bringsYou_erp': 'Ich möchte ERP üben.',
      'bringsYou_uncertainty':
          'Ich möchte besser mit Unsicherheit leben können.',
      'bringsYou_track':
          'Ich möchte meine Gedanken und Erfahrungen festhalten.',
      'bringsYou_exploring': 'Ich schaue mich nur um.',
      'erpFamiliarity_practise': 'Ja, ich übe sie bereits.',
      'erpFamiliarity_heard': 'Ich habe davon gehört, aber noch kaum geübt.',
      'erpFamiliarity_new': 'Nein, das ist ganz neu für mich.',
      'erpFamiliarity_unsure': 'Ich bin mir nicht sicher.',
      'diagnosis_diagnosed': 'Ja, fachlich diagnostiziert.',
      'diagnosis_suspect': 'Nein, aber ich vermute eine Zwangsstörung.',
      'diagnosis_unsure': 'Ich bin mir nicht sicher.',
      'diagnosis_private': 'Möchte ich nicht sagen.',
      'themes_contamination': 'Angst vor Verschmutzung',
      'themes_checking': 'Kontrollieren',
      'themes_intrusive': 'Aufdringliche Gedanken',
      'themes_rumination': 'Grübeln und gedankliche Zwänge',
      'themes_relationship': 'Zwänge rund um Beziehungen',
      'themes_harm': 'Ängste, jemandem zu schaden',
      'themes_symmetry': 'Perfektionismus und Symmetrie',
      'themes_moral': 'Moralische oder religiöse Zwänge',
      'themes_other': 'Andere Erfahrungen',
      'themes_unsure': 'Ich bin mir nicht sicher',
      'themes_private': 'Möchte ich nicht sagen',
      'values_people': 'Zeit mit Menschen, die ich liebe',
      'values_hobbies': 'Meine Hobbys genießen',
      'values_present': 'Mehr im Moment sein',
      'values_newExperiences': 'Neues erleben',
      'values_work': 'Mich auf Arbeit oder Studium konzentrieren',
      'values_littleThings': 'Die kleinen Dinge genießen',
      'values_other': 'Etwas anderes',
      'values_skip': 'Das überspringe ich lieber',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingResponseText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'brings_compulsionsTitle': 'Abstand zwischen Drang und Reaktion',
      'brings_compulsionsBody':
          'Patterns bietet Übungen, um Abstand zwischen einem Drang und Ihrer Reaktion zu schaffen. Zwangshandlung aufschieben ist kostenlos, Reaktionsverhinderung gibt es mit Pro.',
      'brings_understandTitle': 'Verstehen kann ein guter Anfang sein',
      'brings_understandBody':
          'Im Bereich Erfassen bemerken Sie Muster, während sie passieren, und der Y-BOCS-Selbstcheck verfolgt die Stärke der Symptome über die Zeit. Der Selbstcheck ist keine Diagnose.',
      'brings_erpTitle': 'Üben, Schritt für Schritt',
      'brings_erpBody':
          'Die geführte ERP-Übung begleitet Sie von Anfang bis Ende. Mit Pro können Sie außerdem Ihre Expositionen ordnen und festhalten, was Sie bemerkt haben.',
      'brings_uncertaintyTitle': 'Dem Vielleicht Raum geben',
      'brings_uncertaintyBody':
          'Patterns gibt Ihnen Raum, Unsicherheit zu bemerken und darüber nachzudenken. Mit Pro können Sie außerdem gezielt Unsicherheit üben.',
      'brings_trackTitle': 'Ein Ort für das, was Sie bemerken',
      'brings_trackBody':
          'Sie können Ihre Erfahrungen im Tagebuch und im Bereich Erfassen festhalten. Strukturierte Reflexion gibt es mit Pro.',
      'brings_exploringTitle': 'Lassen Sie sich Zeit',
      'brings_exploringBody':
          'Es gibt keinen bestimmten Weg, Patterns zu nutzen. Wir stellen Ihnen unterwegs einige Übungen vor.',
      'erp_practiseTitle': 'Bauen wir auf Ihrem Wissen auf',
      'erp_practiseBody':
          'Die geführte ERP-Übung ist bereit, wann immer Sie es sind. Pro ergänzt Übungen, um Ihre Expositionshierarchie zu ordnen, Reaktionsverhinderung zu üben und Ihre Aktivität anzusehen.',
      'erp_heardTitle': 'Ein sanfter Einstieg',
      'erp_heardBody':
          'Sie können mit der geführten ERP-Übung und der kurzen Einführung jeder Übung beginnen und später strukturierter üben, wenn Ihnen alles vertrauter ist.',
      'erp_newTitle': 'Worum es bei ERP geht',
      'erp_newBody':
          'Bei ERP stellt man sich Ängsten schrittweise und übt, die Zwangshandlung nicht auszuführen. Die geführte ERP-Übung hilft Ihnen, diesen Ansatz in kurzen Übungen kennenzulernen.',
      'erp_unsureTitle': 'Erst einmal umsehen',
      'erp_unsureBody':
          'Jede Übung beginnt mit einer kurzen Einführung, und die geführte ERP-Übung enthält fertige Übungen. Sie können sich umsehen, bevor Sie entscheiden, was Sie ausprobieren möchten.',
      'diagnosis_diagnosedTitle': 'Ihre Erfahrung gehört Ihnen',
      'diagnosis_diagnosedBody':
          'Jede Erfahrung mit einer Zwangsstörung ist anders. Patterns gibt Ihnen Raum, Ihre Erfahrungen festzuhalten und Ihr Üben in Ihrem Tempo zu unterstützen.',
      'diagnosis_suspectTitle': 'Erkunden, was Sie bemerken',
      'diagnosis_suspectBody':
          'Patterns enthält einen Y-BOCS-Selbstcheck, mit dem Sie die Stärke der Symptome erkunden und verfolgen können. Er ist keine Diagnose. Eine qualifizierte Fachperson kann klären, ob eine Zwangsstörung vorliegt.',
      'diagnosis_unsureTitle': 'Ohne Diagnose anfangen',
      'diagnosis_unsureBody':
          'Sie können Patterns ohne Diagnose nutzen. Die Übungen sind da, wann immer Sie mehr über Ihre Erfahrungen erfahren möchten.',
      'diagnosis_privateTitle': 'Sie entscheiden, was Sie teilen',
      'diagnosis_privateBody':
          'Was Sie teilen, entscheiden Sie. Alles in Patterns funktioniert auch ohne diese Antwort.',
      'themes_someTitle':
          'Eine Zwangsstörung kann sich auf viele Arten zeigen.',
      'themes_someBody':
          'Patterns ist für ganz unterschiedliche Erfahrungen gemacht, auch für solche, die schwer in Worte zu fassen sind.',
      'themes_unsureTitle': 'Noch dabei, es herauszufinden',
      'themes_unsureBody':
          'Eine Zwangsstörung lässt sich oft schwer festmachen. Wenn Sie mit der Zeit im Tagebuch oder im Bereich Erfassen festhalten, was auftaucht, können Sie es leichter in eigene Worte fassen.',
      'themes_privateTitle': 'Das behalten Sie für sich',
      'themes_privateBody':
          'Sie müssen hier nichts benennen. Patterns funktioniert so oder so gleich.',
      'values_chosenTitle': 'Sie sind mehr als Ihre Zwangsstörung.',
      'values_chosenBody':
          'Was Ihnen wichtig ist, zählt. Während Sie Patterns nutzen, können wir Sie behutsam daran erinnern, wofür Sie mehr Raum möchten. Sie können das in den Einstellungen ausschalten.',
      'values_skippedTitle': 'Wann immer Sie möchten',
      'values_skippedBody':
          'Sie können später in den Einstellungen ergänzen, was Ihnen wichtig ist, oder es offen lassen. Patterns funktioniert so oder so gleich.',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingValueShort(String value) {
    String _temp0 = intl.Intl.selectLogic(value, {
      'people': 'Zeit mit Menschen, die Sie lieben',
      'hobbies': 'Ihre Hobbys',
      'present': 'mehr Gegenwart',
      'newExperiences': 'neue Erfahrungen',
      'work': 'Ihre Arbeit oder Ihr Studium',
      'littleThings': 'die kleinen Dinge',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingValuesLine(String value) {
    return 'Sie schaffen Raum für $value.';
  }

  @override
  String onboardingToolName(String tool) {
    String _temp0 = intl.Intl.selectLogic(tool, {
      'journal': 'Tagebuch',
      'ocdTracker': 'Zwangsmomente erfassen',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingPaywallText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'standardHeadline': 'Entdecken Sie alles, was Patterns bietet.',
      'standardBody':
          'Patterns Pro schaltet mit einem Kauf alle Übungen frei. Die kostenlosen Übungen bleiben kostenlos, mit oder ohne Pro.',
      'oneTime': 'Einmaliger Kauf. Dauerhafter Zugang. Kein Abo.',
      'everything': 'Alles in Pro',
      'restore': 'Kauf wiederherstellen',
      'notNow': 'Nicht jetzt',
      'loading': 'Preis wird geladen …',
      'unavailable':
          'Käufe sind gerade nicht verfügbar. Sie können Pro später in den Einstellungen freischalten.',
      'pending':
          'Ihr Kauf wartet auf Bestätigung. Pro wird freigeschaltet, sobald er abgeschlossen ist.',
      'failed':
          'Der Kauf hat nicht geklappt. Ihnen wurde nichts berechnet. Bitte versuchen Sie es erneut.',
      'freeStaysFree':
          'Die kostenlosen Werkzeuge bleiben kostenlos, mit oder ohne Pro.',
      'other': '',
    });
    return '$_temp0';
  }

  @override
  String onboardingStepProgress(int current, int total) {
    return 'Schritt $current von $total';
  }

  @override
  String onboardingPreviewLabel(String tool) {
    return 'Beispiel: $tool';
  }

  @override
  String onboardingPaywallBuy(String price) {
    return 'Pro für $price freischalten';
  }

  @override
  String onboardingPreviewText(String key) {
    String _temp0 = intl.Intl.selectLogic(key, {
      'delayTask': 'Warten, bevor ich das Schloss noch einmal prüfe',
      'delayTimer': '5 Minuten warten',
      'delayNote': 'Bemerken Sie den Drang. Sie müssen ihm noch nicht folgen.',
      'erpPlan': 'Die E-Mail gesendet lassen',
      'erpStep1': 'Den Drang bemerken, sie noch einmal zu lesen',
      'erpStep2': 'Zwei Minuten warten, ohne nachzusehen',
      'erpStep3': 'Einschätzen, wie stark der Drang ist',
      'hierarchyTitle': 'Gemeinsam genutzte Flächen berühren',
      'hierarchyStep1': 'Eine Türklinke berühren',
      'hierarchyStep2': 'Einen öffentlichen Wasserhahn benutzen',
      'hierarchyStep3': 'Einen Snack essen, ohne noch einmal zu waschen',
      'preventionUrge': 'Drang, nach Rückversicherung zu fragen',
      'preventionInstead':
          'Stattdessen: bemerkt und mit dem Abendessen weitergemacht',
      'preventionChip': 'Reaktion ausgehalten',
      'uncertaintyPrompt': 'Vielleicht ist der Herd aus, vielleicht nicht.',
      'uncertaintyAction': 'Das Vielleicht stehen lassen',
      'reflectionExpected': 'Was ich erwartet habe',
      'reflectionExpectedText': 'Ich wäre den ganzen Abend angespannt.',
      'reflectionHappened': 'Was passiert ist',
      'reflectionHappenedText':
          'Es wurde stärker und ließ nach etwa zwanzig Minuten nach.',
      'programWeek': 'Woche 1',
      'programTitle': 'Einstieg in ERP',
      'programItem1': 'Verstehen, wie der Kreislauf funktioniert',
      'programItem2': 'Die erste Hierarchie aufbauen',
      'programItem3': 'Eine kurze Übung ausprobieren',
      'activityDays': 'Übungstage',
      'activitySessions': 'Einheiten',
      'activityWeek': 'Diese Woche',
      'other': '',
    });
    return '$_temp0';
  }
}
