import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:local_auth/local_auth.dart'
    show LocalAuthException, LocalAuthExceptionCode;
import 'package:shared_preferences/shared_preferences.dart';

import 'package:patterns/l10n/app_localizations.dart';
import 'package:patterns/mobile/biometric_auth.dart';
import 'package:patterns/mobile/main_shell.dart';
import 'package:patterns/mobile/preferences.dart';

void main() {
  testWidgets('enabling app lock does not loop biometric prompts', (
    tester,
  ) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();

    final fake = _PromptingFakeAuthenticator();

    await tester.pumpWidget(
      ProviderScope(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
        child: _testApp(),
      ),
    );

    // initState's post-frame callback kicks off the first auth, and the
    // fake then drives the natural lifecycle of a biometric prompt:
    // `paused` while the system UI is up, then `resumed` once it closes.
    // Pump enough times to let any loop unwind itself before we assert.
    for (var i = 0; i < 6; i++) {
      await tester.pump(const Duration(milliseconds: 16));
    }

    expect(
      fake.authCount,
      1,
      reason: 'the post-prompt resumed event must not re-trigger auth',
    );
  });

  testWidgets('cancelling the biometric prompt does not loop', (tester) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();

    final fake = _PromptingFakeAuthenticator(
      throws: const LocalAuthException(
        code: LocalAuthExceptionCode.userCanceled,
      ),
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
        child: _testApp(),
      ),
    );

    for (var i = 0; i < 6; i++) {
      await tester.pump(const Duration(milliseconds: 16));
    }

    expect(
      fake.authCount,
      1,
      reason:
          'a cancelled prompt must surface the Unlock button, not auto-re-prompt',
    );
    // Cancellation is a no-fault outcome — no error message should be shown.
    expect(find.textContaining('Try again'), findsNothing);
  });

  testWidgets('lockout surfaces an explanation on the cover', (tester) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();

    final fake = _PromptingFakeAuthenticator(
      throws: const LocalAuthException(
        code: LocalAuthExceptionCode.temporaryLockout,
      ),
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
        child: _testApp(),
      ),
    );

    for (var i = 0; i < 6; i++) {
      await tester.pump(const Duration(milliseconds: 16));
    }

    expect(fake.authCount, 1);
    expect(find.textContaining('Try again in a moment'), findsOneWidget);
  });

  // App Lock must fail closed: no unavailable state may turn the lock off
  // or reveal content. The cover stays up with guidance and a retry.
  const unavailable = <LocalAuthExceptionCode, String>{
    LocalAuthExceptionCode.biometricHardwareTemporarilyUnavailable:
        'Biometric authentication is unavailable right now. Try again in a moment.',
    LocalAuthExceptionCode.noBiometricsEnrolled:
        'Set up a screen lock in your device settings to unlock Patterns.',
    LocalAuthExceptionCode.noCredentialsSet:
        'Set up a screen lock in your device settings to unlock Patterns.',
    LocalAuthExceptionCode.noBiometricHardware:
        'Set up a screen lock in your device settings to unlock Patterns.',
  };
  for (final entry in unavailable.entries) {
    testWidgets('${entry.key.name} keeps app lock on and content covered', (
      tester,
    ) async {
      SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
      await initMobilePreferences();
      final fake = _PromptingFakeAuthenticator(
        throws: LocalAuthException(code: entry.key),
      );
      final container = ProviderContainer(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
      );
      addTearDown(container.dispose);

      await tester.pumpWidget(
        UncontrolledProviderScope(
          container: container,
          child: _testApp(child: const Text('Private journal content')),
        ),
      );
      for (var i = 0; i < 6; i++) {
        await tester.pump(const Duration(milliseconds: 16));
      }

      expect(container.read(appLockEnabledProvider), isTrue);
      expect(mobilePreferences?.getBool(appLockPreferenceKey), isTrue);
      expect(find.text(entry.value), findsOneWidget);
      // Styled by the theme, not Flutter's unstyled fallback (underlined).
      final message = tester.widget<RichText>(
        find.descendant(
          of: find.text(entry.value),
          matching: find.byType(RichText),
        ),
      );
      expect(message.text.style?.decoration, isNot(TextDecoration.underline));
      expect(message.text.style?.fontSize, lessThan(20));
      expect(find.text('Unlock'), findsOneWidget);
      expect(find.text('Private journal content').hitTestable(), findsNothing);
    });
  }

  testWidgets('an unsupported device keeps app lock on and content covered', (
    tester,
  ) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();
    final container = ProviderContainer(
      overrides: [
        biometricAuthenticatorProvider.overrideWithValue(
          _UnsupportedFakeAuthenticator(),
        ),
      ],
    );
    addTearDown(container.dispose);

    await tester.pumpWidget(
      UncontrolledProviderScope(
        container: container,
        child: _testApp(child: const Text('Private journal content')),
      ),
    );
    for (var i = 0; i < 6; i++) {
      await tester.pump(const Duration(milliseconds: 16));
    }

    expect(container.read(appLockEnabledProvider), isTrue);
    expect(
      find.text(
        'Set up a screen lock in your device settings to unlock Patterns.',
      ),
      findsOneWidget,
    );
    expect(find.text('Private journal content').hitTestable(), findsNothing);
  });

  testWidgets('app-switcher peek (inactive) does not trigger auth', (
    tester,
  ) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();

    final fake = _CountingFakeAuthenticator();

    await tester.pumpWidget(
      ProviderScope(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
        child: _testApp(),
      ),
    );

    // Let the initial auth complete (and short-circuit since the fake
    // returns true immediately without dispatching lifecycle events).
    await tester.pumpAndSettle();
    expect(fake.authCount, 1);

    // Simulate the iOS app-switcher peek: inactive → resumed, with no
    // paused in between. This should not trigger another auth.
    WidgetsBinding.instance.handleAppLifecycleStateChanged(
      AppLifecycleState.inactive,
    );
    await tester.pump();
    WidgetsBinding.instance.handleAppLifecycleStateChanged(
      AppLifecycleState.resumed,
    );
    await tester.pumpAndSettle();

    expect(
      fake.authCount,
      1,
      reason: 'a transient inactive → resumed peek must not re-auth',
    );
  });

  testWidgets('real backgrounding (paused → resumed) triggers re-auth', (
    tester,
  ) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();

    final fake = _CountingFakeAuthenticator();

    await tester.pumpWidget(
      ProviderScope(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
        child: _testApp(),
      ),
    );

    await tester.pumpAndSettle();
    expect(fake.authCount, 1);

    // Real backgrounding: the OS sends paused (not just inactive).
    WidgetsBinding.instance.handleAppLifecycleStateChanged(
      AppLifecycleState.paused,
    );
    await tester.pump();
    WidgetsBinding.instance.handleAppLifecycleStateChanged(
      AppLifecycleState.resumed,
    );
    await tester.pumpAndSettle();

    expect(
      fake.authCount,
      2,
      reason: 'returning from a true backgrounding must re-auth exactly once',
    );
  });

  testWidgets('a false biometric result keeps the localized privacy cover', (
    tester,
  ) async {
    SharedPreferences.setMockInitialValues({appLockPreferenceKey: true});
    await initMobilePreferences();
    final fake = _RejectingFakeAuthenticator();

    await tester.pumpWidget(
      ProviderScope(
        overrides: [biometricAuthenticatorProvider.overrideWithValue(fake)],
        child: _testApp(
          locale: const Locale('ja'),
          child: Semantics(
            label: 'private journal content',
            child: const Text('Private journal content'),
          ),
        ),
      ),
    );
    for (var i = 0; i < 4; i++) {
      await tester.pump(const Duration(milliseconds: 16));
    }

    expect(fake.reason, '続けるにはPatternsのロックを解除してください。');
    expect(find.text('ロックを解除'), findsOneWidget);
    expect(find.bySemanticsLabel('Patternsのプライバシー画面'), findsOneWidget);
    expect(find.bySemanticsLabel('private journal content'), findsNothing);
  });
}

Widget _testApp({
  Locale locale = const Locale('en'),
  Widget child = const SizedBox.shrink(),
}) {
  return MaterialApp(
    locale: locale,
    supportedLocales: AppLocalizations.supportedLocales,
    localizationsDelegates: const [
      AppLocalizations.delegate,
      GlobalMaterialLocalizations.delegate,
      GlobalWidgetsLocalizations.delegate,
      GlobalCupertinoLocalizations.delegate,
    ],
    home: MobileAppFrame(child: child),
  );
}

class _UnsupportedFakeAuthenticator implements BiometricAuthenticator {
  @override
  Future<bool> isDeviceSupported() async => false;

  @override
  Future<bool> authenticate({required String reason}) async =>
      throw StateError('must not prompt on an unsupported device');
}

class _RejectingFakeAuthenticator implements BiometricAuthenticator {
  String? reason;

  @override
  Future<bool> isDeviceSupported() async => true;

  @override
  Future<bool> authenticate({required String reason}) async {
    this.reason = reason;
    return false;
  }
}

/// Fake authenticator that mimics the OS dispatching `paused` while the
/// biometric sheet is visible and `resumed` after it closes. The resumed
/// event is scheduled via [Timer] so it lands on the event loop *after*
/// the authenticate Future resolves — that's the timing that produced the
/// production loop, because the resumed handler ran with `_authInProgress`
/// already cleared.
/// Simple counter — doesn't simulate prompt lifecycle. Used for tests that
/// drive lifecycle events directly from the test body.
class _CountingFakeAuthenticator implements BiometricAuthenticator {
  int authCount = 0;

  @override
  Future<bool> isDeviceSupported() async => true;

  @override
  Future<bool> authenticate({required String reason}) async {
    authCount++;
    return true;
  }
}

class _PromptingFakeAuthenticator implements BiometricAuthenticator {
  /// If [throws] is non-null, [authenticate] will throw it instead of
  /// returning success. Mirrors the real plugin: success returns true,
  /// everything else surfaces as [LocalAuthException].
  _PromptingFakeAuthenticator({this.throws});

  final LocalAuthException? throws;
  int authCount = 0;
  static const _safetyCap = 8;

  @override
  Future<bool> isDeviceSupported() async => true;

  @override
  Future<bool> authenticate({required String reason}) async {
    authCount++;
    if (authCount > _safetyCap) {
      throw StateError(
        'authenticate() called $authCount times — infinite loop suspected',
      );
    }
    WidgetsBinding.instance.handleAppLifecycleStateChanged(
      AppLifecycleState.paused,
    );
    Timer(Duration.zero, () {
      WidgetsBinding.instance.handleAppLifecycleStateChanged(
        AppLifecycleState.resumed,
      );
    });
    if (throws != null) throw throws!;
    return true;
  }
}
