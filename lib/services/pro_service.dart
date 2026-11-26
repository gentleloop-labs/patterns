import 'dart:async';
import 'dart:convert';
import 'dart:io' show Platform;

import 'package:flutter/foundation.dart' show kIsWeb, visibleForTesting;
import 'package:flutter/services.dart' show MethodChannel;
import 'package:flutter/widgets.dart';
import 'package:in_app_purchase/in_app_purchase.dart';
import 'package:url_launcher/url_launcher.dart';

import '../app_preferences.dart';

/// One-time "Patterns Pro" unlock.
///
/// Wraps `InAppPurchase` for a single non-consumable product. Unlike the tip
/// jar, a Pro purchase grants a lasting entitlement, so the result is persisted
/// to [appPreferences] under [proUnlockedKey] and restored on a new device
/// via [restore]. The plugin's `purchaseStream` is subscribed at app start so a
/// purchase or restore from a previous session is honoured on next launch.
class ProService {
  static const String productIdPro = 'com.maskedsyntax.patterns.pro';

  static const Set<String> _productIds = {productIdPro};

  static final InAppPurchase _iap = InAppPurchase.instance;
  static const MethodChannel _offerCodeChannel = MethodChannel(
    'patterns/offer_codes',
  );
  static StreamSubscription<List<PurchaseDetails>>? _subscription;
  static final StreamController<ProEvent> _events =
      StreamController<ProEvent>.broadcast();
  static ProductDetails? _cachedProduct;
  static final _ProLifecycleObserver _lifecycleObserver =
      _ProLifecycleObserver();
  static DateTime? _lastReconciliation;

  static Stream<ProEvent> get events => _events.stream;

  /// The last product successfully loaded this session, if any. Used by the
  /// paywall as a fallback so a transient store failure still shows a usable
  /// (purchasable) price instead of an error. Null until the first success.
  static ProductDetails? get cachedProduct => _cachedProduct;

  /// Whether Pro has been unlocked on this device. Reads the persisted flag so
  /// gating works synchronously and offline. Defaults to false when prefs
  /// have not been initialised yet.
  static bool get isUnlocked =>
      appPreferences?.getBool(proUnlockedKey) ?? false;

  static bool get isPlatformSupported {
    if (kIsWeb) return false;
    return Platform.isIOS || Platform.isAndroid || Platform.isMacOS;
  }

  /// Call once at app start. Subscribes to the purchase stream so any pending
  /// purchase or restore from a previous session is completed and persisted.
  static void init() {
    if (!isPlatformSupported) return;
    _subscription ??= _iap.purchaseStream.listen(
      _onPurchaseUpdates,
      onError: (error) => _events.add(ProError('$error')),
    );
    WidgetsBinding.instance.addObserver(_lifecycleObserver);
    unawaited(reconcileEntitlements());
  }

  /// Asks the store to replay owned non-consumables. A missing response never
  /// clears the offline cache: the store may simply be unreachable. Unlocks
  /// are only granted from a store-signed purchase update with verification
  /// payload present.
  static Future<void> reconcileEntitlements({bool force = false}) async {
    if (!isPlatformSupported) return;
    final now = DateTime.now();
    if (!force &&
        _lastReconciliation != null &&
        now.difference(_lastReconciliation!) < const Duration(minutes: 15)) {
      return;
    }
    _lastReconciliation = now;
    try {
      if (await _iap.isAvailable()) await _iap.restorePurchases();
    } catch (_) {
      // Reconciliation is best-effort and must never block offline use.
    }
  }

  /// Whether the store is reachable. False on unsupported platforms, in
  /// restricted environments, or when StoreKit/Billing is unavailable.
  static Future<bool> isAvailable() async {
    if (!isPlatformSupported) return false;
    try {
      return await _iap.isAvailable();
    } catch (_) {
      return false;
    }
  }

  /// Fetch the Pro product with its localized price. Cached after first
  /// successful load; pass `forceReload: true` to refetch.
  static Future<ProductDetails?> loadProduct({bool forceReload = false}) async {
    if (!isPlatformSupported) return null;
    final cached = _cachedProduct;
    if (cached != null && !forceReload) return cached;

    final response = await _iap.queryProductDetails(_productIds);
    if (response.error != null) {
      throw ProException(response.error!.message);
    }
    if (response.productDetails.isEmpty) return null;
    final product = response.productDetails.first;
    _cachedProduct = product;
    return product;
  }

  /// Launches the native purchase sheet for the Pro unlock. Outcome is
  /// delivered on the [events] stream.
  static Future<bool> buyPro(ProductDetails product) async {
    if (!isPlatformSupported) return false;
    init();
    final param = PurchaseParam(productDetails: product);
    return _iap.buyNonConsumable(purchaseParam: param);
  }

  /// Re-applies a previous Pro purchase on this account/device. Required for
  /// non-consumables by App Store review. Results arrive on [events] as the
  /// restored purchases flow through the stream.
  static Future<void> restore() async {
    if (!isPlatformSupported) return;
    init();
    await _iap.restorePurchases();
  }

  /// Offer codes need the native App Store sheet or the Play Store redeem page.
  static bool get canRedeemCodes {
    if (kIsWeb) return false;
    return Platform.isIOS || Platform.isAndroid;
  }

  /// Opens the store's code redemption UI. A redeemed Pro offer code arrives
  /// as an ordinary store-signed purchase on [events]: on iOS through StoreKit
  /// transaction updates, on Android through the purchase query that runs when
  /// the app resumes from the Play Store.
  static Future<bool> presentCodeRedemption() async {
    if (!canRedeemCodes) return false;
    init();
    _lastReconciliation = null;
    if (Platform.isIOS) {
      await _offerCodeChannel.invokeMethod<void>('presentRedeemSheet');
      return true;
    }
    return launchUrl(
      Uri.parse('https://play.google.com/redeem'),
      mode: LaunchMode.externalApplication,
    );
  }

  static Future<void> _onPurchaseUpdates(
    List<PurchaseDetails> purchases,
  ) async {
    for (final purchase in purchases) {
      if (purchase.productID != productIdPro) continue;

      switch (purchase.status) {
        case PurchaseStatus.pending:
          _events.add(const ProPending());
          break;
        case PurchaseStatus.purchased:
        case PurchaseStatus.restored:
          if (!_hasVerificationData(purchase)) {
            // Never complete (acknowledge) a purchase we refuse. Google Play
            // treats an acknowledged purchase as final, so completing here
            // would charge the user with no Pro. Left open, the store keeps
            // redelivering it (a fixed build can still unlock it) and Play
            // refunds it automatically if nothing acknowledges it in 3 days.
            _events.add(
              const ProError('The store could not verify this purchase.'),
            );
            continue;
          }
          await appPreferences?.setBool(proUnlockedKey, true);
          if (purchase.pendingCompletePurchase) {
            await _complete(purchase);
          }
          _events.add(
            ProSuccess(restored: purchase.status == PurchaseStatus.restored),
          );
        case PurchaseStatus.error:
          if (purchase.pendingCompletePurchase) {
            await _complete(purchase);
          }
          _events.add(ProError(purchase.error?.message ?? 'Purchase failed'));
        case PurchaseStatus.canceled:
          if (purchase.pendingCompletePurchase) {
            await _complete(purchase);
          }
          _events.add(const ProCanceled());
      }
    }
  }

  /// Replaces the store's completePurchase call in tests.
  @visibleForTesting
  static Future<void> Function(PurchaseDetails purchase)?
  completePurchaseForTesting;

  static Future<void> _complete(PurchaseDetails purchase) =>
      (completePurchaseForTesting ?? _iap.completePurchase)(purchase);

  /// Runs the purchase-stream handler directly, for tests.
  @visibleForTesting
  static Future<void> handlePurchaseUpdatesForTesting(
    List<PurchaseDetails> purchases,
  ) => _onPurchaseUpdates(purchases);

  static bool _hasVerificationData(PurchaseDetails purchase) =>
      isAcceptablePurchase(
        source: purchase.verificationData.source,
        productId: purchase.productID,
        localVerificationData: purchase.verificationData.localVerificationData,
        serverVerificationData:
            purchase.verificationData.serverVerificationData,
      );

  /// Google Play package name the Pro purchase must belong to.
  static const String playPackageName = 'com.maskedsyntax.patterns';

  /// Local sanity checks on a store purchase before unlocking Pro.
  ///
  /// For Google Play the local verification data is the purchase JSON from
  /// Play Billing: it must name this app's package and the Pro product and be
  /// in the purchased state (0). This rejects malformed, pending or
  /// cross-app purchase data. It is not signature verification; that needs a
  /// server and is tracked separately. Other stores keep the existing
  /// non-empty check.
  @visibleForTesting
  static bool isAcceptablePurchase({
    required String source,
    required String productId,
    required String localVerificationData,
    required String serverVerificationData,
  }) {
    if (productId != productIdPro) return false;
    if (source == 'google_play') {
      if (serverVerificationData.trim().isEmpty) return false;
      try {
        final decoded = jsonDecode(localVerificationData);
        if (decoded is! Map) return false;
        final products = decoded['productIds'];
        final namesPro =
            decoded['productId'] == productIdPro ||
            (products is List && products.contains(productIdPro));
        return decoded['packageName'] == playPackageName &&
            namesPro &&
            (decoded['purchaseState'] ?? 0) == 0 &&
            decoded['purchaseToken'] == serverVerificationData;
      } catch (_) {
        return false;
      }
    }
    return localVerificationData.trim().isNotEmpty ||
        serverVerificationData.trim().isNotEmpty;
  }
}

sealed class ProEvent {
  const ProEvent();
}

class ProSuccess extends ProEvent {
  /// True when the entitlement came from a restore rather than a fresh buy.
  final bool restored;
  const ProSuccess({this.restored = false});
}

class ProError extends ProEvent {
  final String message;
  const ProError(this.message);
}

class ProCanceled extends ProEvent {
  const ProCanceled();
}

class ProPending extends ProEvent {
  const ProPending();
}

class ProException implements Exception {
  final String message;
  ProException(this.message);

  @override
  String toString() => 'ProException: $message';
}

class _ProLifecycleObserver with WidgetsBindingObserver {
  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      unawaited(ProService.reconcileEntitlements());
    }
  }
}
