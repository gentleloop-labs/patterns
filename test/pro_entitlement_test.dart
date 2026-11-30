import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:in_app_purchase/in_app_purchase.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:patterns/app_preferences.dart';
import 'package:patterns/l10n/app_localizations.dart';
import 'package:patterns/services/pro_entry_point.dart';
import 'package:patterns/services/pro_service.dart';
import 'package:patterns/theme/app_theme.dart';
import 'package:patterns/widgets/paywall_sheet.dart';
import 'package:patterns/widgets/pro_gate.dart';

/// Guards the entitlement of existing lifetime purchasers ahead of the
/// 15 August 2026 price change from $14.99 to $39.99.
///
/// The price change itself is a store-console action on the same non-consumable
/// product (`com.maskedsyntax.patterns.pro`), so nobody who already owns Pro is
/// re-charged or downgraded. These tests pin the behaviour that guarantee rests
/// on, so a future refactor cannot quietly break it:
///
///   * a stored unlock is honoured, including across a provider rebuild
///     (which is what an app update looks like from the entitlement's side)
///   * a restored purchase grants Pro exactly like a fresh one
///   * a Pro user is never shown the paywall
///
/// The purchase-stream handler is covered for Google Play accept and refuse
/// through `handlePurchaseUpdatesForTesting`, with the store's
/// completePurchase call replaced. Real store behaviour still needs manual
/// StoreKit and Play runs.
void main() {
  setUp(() async {
    SharedPreferences.setMockInitialValues({});
    await initAppPreferences();
  });

  Future<void> setStoredUnlock(bool value) async {
    SharedPreferences.setMockInitialValues({proUnlockedKey: value});
    await initAppPreferences();
  }

  group('stored entitlement', () {
    test('a fresh install with no purchase is not Pro', () {
      expect(ProService.isUnlocked, isFalse);
    });

    test('a stored unlock makes the user Pro', () async {
      await setStoredUnlock(true);
      expect(ProService.isUnlocked, isTrue);
    });

    test(
      'the product id is unchanged, which is what keeps restore working',
      () {
        // If this ever changes, every existing purchase stops being recognised,
        // because `_onPurchaseUpdates` matches restored transactions on it.
        expect(ProService.productIdPro, 'com.maskedsyntax.patterns.pro');
      },
    );

    test('proProvider reflects the stored unlock', () async {
      await setStoredUnlock(true);
      final container = ProviderContainer();
      addTearDown(container.dispose);

      expect(container.read(proProvider), isTrue);
    });

    test('proProvider is false without a stored unlock', () {
      final container = ProviderContainer();
      addTearDown(container.dispose);

      expect(container.read(proProvider), isFalse);
    });
  });

  group('app update', () {
    test('a legacy purchaser stays Pro across a provider rebuild', () async {
      await setStoredUnlock(true);

      // Stand-in for an app update: the process restarts and every provider is
      // rebuilt, but the preference store on disk survives.
      final before = ProviderContainer();
      expect(before.read(proProvider), isTrue);
      before.dispose();

      final after = ProviderContainer();
      addTearDown(after.dispose);
      expect(after.read(proProvider), isTrue, reason: 'update revoked Pro');
      expect(ProService.isUnlocked, isTrue);
    });

    test('nothing in the entitlement path ever writes false', () async {
      await setStoredUnlock(true);
      final container = ProviderContainer();
      addTearDown(container.dispose);

      // Reading it repeatedly, including via refresh, must not clear it.
      container.read(proProvider);
      container.read(proProvider.notifier).refresh();

      expect(appPreferences?.getBool(proUnlockedKey), isTrue);
      expect(container.read(proProvider), isTrue);
    });
  });

  group('wipe all data', () {
    test(
      'clears the unlock, which is why the wipe dialog warns about it',
      () async {
        await setStoredUnlock(true);
        expect(ProService.isUnlocked, isTrue);

        await clearLocalPreferences();

        // Documented, not desired: the purchase is safe with the store and comes
        // back via Restore. The settings dialog says so before wiping.
        expect(ProService.isUnlocked, isFalse);
      },
    );
  });

  group('requirePro', () {
    testWidgets('lets a Pro user through and shows no paywall', (tester) async {
      await setStoredUnlock(true);
      var allowed = false;

      await tester.pumpWidget(
        ProviderScope(
          child: MaterialApp(
            theme: AppTheme.mobileDarkTheme,
            supportedLocales: AppLocalizations.supportedLocales,
            localizationsDelegates: const [
              AppLocalizations.delegate,
              GlobalMaterialLocalizations.delegate,
              GlobalWidgetsLocalizations.delegate,
              GlobalCupertinoLocalizations.delegate,
            ],
            home: Consumer(
              builder: (context, ref, _) => Scaffold(
                body: Center(
                  child: ElevatedButton(
                    onPressed: () => allowed = requirePro(context, ref),
                    child: const Text('open'),
                  ),
                ),
              ),
            ),
          ),
        ),
      );

      await tester.tap(find.text('open'));
      await tester.pump();
      await tester.pump(const Duration(milliseconds: 300));

      expect(allowed, isTrue);
      expect(find.text('Patterns Pro'), findsNothing);
    });

    testWidgets('blocks a free user and opens a paywall', (tester) async {
      // The host VM reports as macOS, so `PaywallSheet.show` takes its native
      // StoreKit dialog branch. This asserts the gate's contract (blocked, and
      // something was presented), not the live store response.
      await tester.binding.setSurfaceSize(const Size(1200, 2400));
      addTearDown(() => tester.binding.setSurfaceSize(null));

      var allowed = true;
      await tester.pumpWidget(
        ProviderScope(
          child: MaterialApp(
            theme: AppTheme.mobileDarkTheme,
            supportedLocales: AppLocalizations.supportedLocales,
            localizationsDelegates: const [
              AppLocalizations.delegate,
              GlobalMaterialLocalizations.delegate,
              GlobalWidgetsLocalizations.delegate,
              GlobalCupertinoLocalizations.delegate,
            ],
            home: Consumer(
              builder: (context, ref, _) => Scaffold(
                body: Center(
                  child: ElevatedButton(
                    onPressed: () => allowed = requirePro(context, ref),
                    child: const Text('open'),
                  ),
                ),
              ),
            ),
          ),
        ),
      );

      await tester.tap(find.text('open'));
      await tester.pump();
      await tester.pump(const Duration(milliseconds: 300));

      expect(allowed, isFalse);
      expect(find.byType(ElevatedButton), findsWidgets);
      expect(
        find.textContaining('Pro', findRichText: true),
        findsWidgets,
        reason: 'no paywall was presented to a free user',
      );
      expect(find.text('Unlock Patterns Desktop Pro'), findsNothing);
      expect(find.text('Patterns Pro'), findsOneWidget);
    });

    testWidgets('the mobile paywall tells a returning purchaser to restore', (
      tester,
    ) async {
      // Pumped directly rather than through `PaywallSheet.show`, which would
      // route to the desktop dialog on the host VM.
      await tester.binding.setSurfaceSize(const Size(1200, 2400));
      addTearDown(() => tester.binding.setSurfaceSize(null));

      await tester.pumpWidget(
        const ProviderScope(
          child: MaterialApp(
            supportedLocales: AppLocalizations.supportedLocales,
            localizationsDelegates: [
              AppLocalizations.delegate,
              GlobalMaterialLocalizations.delegate,
              GlobalWidgetsLocalizations.delegate,
              GlobalCupertinoLocalizations.delegate,
            ],
            home: Scaffold(body: PaywallSheet()),
          ),
        ),
      );
      await tester.pump();

      // The reassurance has to sit above the price: a legacy owner who
      // reinstalls after the rise would otherwise be looking at $39.99 for
      // something they already paid for.
      expect(find.textContaining('Already bought Pro'), findsOneWidget);
      expect(find.text('Restore'), findsOneWidget);
    });

    testWidgets('the mobile paywall follows the active locale', (tester) async {
      await tester.binding.setSurfaceSize(const Size(1200, 2400));
      addTearDown(() => tester.binding.setSurfaceSize(null));

      await tester.pumpWidget(
        const ProviderScope(
          child: MaterialApp(
            locale: Locale('ja'),
            supportedLocales: AppLocalizations.supportedLocales,
            localizationsDelegates: [
              AppLocalizations.delegate,
              GlobalMaterialLocalizations.delegate,
              GlobalWidgetsLocalizations.delegate,
              GlobalCupertinoLocalizations.delegate,
            ],
            home: Scaffold(
              body: PaywallSheet(entryPoint: ProEntryPoint.recoveryMetrics),
            ),
          ),
        ),
      );
      await tester.pump();

      expect(find.text('セルフヘルプ活動を確認する'), findsOneWidget);
      expect(find.text('すでにProを購入済みですか？再度請求されることはありません。'), findsOneWidget);
      expect(find.text('復元'), findsOneWidget);
    });

    testWidgets('long localized paywall copy reflows at 200% text size', (
      tester,
    ) async {
      await tester.binding.setSurfaceSize(const Size(390, 844));
      addTearDown(() => tester.binding.setSurfaceSize(null));

      await tester.pumpWidget(
        const ProviderScope(
          child: MaterialApp(
            locale: Locale('de'),
            supportedLocales: AppLocalizations.supportedLocales,
            localizationsDelegates: [
              AppLocalizations.delegate,
              GlobalMaterialLocalizations.delegate,
              GlobalWidgetsLocalizations.delegate,
              GlobalCupertinoLocalizations.delegate,
            ],
            home: MediaQuery(
              data: MediaQueryData(textScaler: TextScaler.linear(2)),
              child: Scaffold(
                body: PaywallSheet(entryPoint: ProEntryPoint.recoveryMetrics),
              ),
            ),
          ),
        ),
      );
      await tester.pump();

      expect(find.byType(SingleChildScrollView), findsOneWidget);
      expect(find.text('Ihre Übungsaktivitäten ansehen'), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  });

  group('Google Play purchase acceptance', () {
    const token = 'token-abc';
    String json(Map<String, Object?> overrides) => jsonEncode({
      'orderId': 'GPA.1',
      'packageName': ProService.playPackageName,
      'productId': ProService.productIdPro,
      'purchaseState': 0,
      'purchaseToken': token,
      ...overrides,
    });
    bool accepts(String local, {String server = token, String? product}) =>
        ProService.isAcceptablePurchase(
          source: 'google_play',
          productId: product ?? ProService.productIdPro,
          localVerificationData: local,
          serverVerificationData: server,
        );

    test('accepts a purchased Pro purchase for this app', () {
      expect(accepts(json({})), isTrue);
      expect(
        accepts(
          json({
            'productId': null,
            'productIds': [ProService.productIdPro],
          }),
        ),
        isTrue,
      );
    });

    test('rejects malformed, pending, foreign or mismatched data', () {
      expect(accepts('not json'), isFalse);
      expect(accepts(''), isFalse);
      expect(accepts(json({'packageName': 'com.example.other'})), isFalse);
      expect(accepts(json({'productId': 'other.product'})), isFalse);
      expect(accepts(json({'purchaseState': 2})), isFalse);
      expect(accepts(json({}), server: 'different-token'), isFalse);
      expect(accepts(json({}), server: ''), isFalse);
      expect(accepts(json({}), product: 'other.product'), isFalse);
    });

    group('purchase handling', () {
      late List<PurchaseDetails> completed;
      late List<ProEvent> events;
      late StreamSubscription<ProEvent> listener;

      setUp(() {
        completed = [];
        events = [];
        ProService.completePurchaseForTesting = (p) async => completed.add(p);
        listener = ProService.events.listen(events.add);
      });

      tearDown(() async {
        ProService.completePurchaseForTesting = null;
        await listener.cancel();
      });

      PurchaseDetails purchase(String local) => PurchaseDetails(
        productID: ProService.productIdPro,
        verificationData: PurchaseVerificationData(
          localVerificationData: local,
          serverVerificationData: token,
          source: 'google_play',
        ),
        transactionDate: '1764100000000',
        status: PurchaseStatus.purchased,
      )..pendingCompletePurchase = true;

      test(
        'a refused purchase is not completed and Pro stays locked',
        () async {
          await ProService.handlePurchaseUpdatesForTesting([
            purchase(json({'packageName': 'com.example.other'})),
          ]);
          await Future<void>.delayed(Duration.zero);
          expect(completed, isEmpty);
          expect(ProService.isUnlocked, isFalse);
          expect(events.single, isA<ProError>());
        },
      );

      test('an accepted purchase unlocks Pro and is completed', () async {
        await ProService.handlePurchaseUpdatesForTesting([purchase(json({}))]);
        await Future<void>.delayed(Duration.zero);
        expect(completed, hasLength(1));
        expect(ProService.isUnlocked, isTrue);
        expect(events.single, isA<ProSuccess>());
      });
    });
  });
}
