import Foundation
import Observation
import PatternsCore
import Security
import StoreKit

/// `ProService` on StoreKit 2.
///
/// StoreKit's signed, device-bound entitlements decide Pro. They are read
/// from the device, so they work offline. Purchases made by the Flutter build
/// are ordinary App Store transactions, so StoreKit 2 sees them too.
///
/// The unlock is also cached in the Keychain as "this device only", which
/// iOS leaves out of every backup, so it cannot be planted by editing a
/// backup. The cache is written only from a store-signed transaction and
/// carries Pro through moments when StoreKit reports nothing (not yet
/// synced, or a transient failure). It is cleared only when the store
/// explicitly revokes the purchase (a refund) and no other valid Pro
/// entitlement remains.
///
/// `flutter.proUnlocked` in UserDefaults is still written for compatibility
/// but is no longer trusted: it is included in backups and can be edited.
/// It is only shown until the first StoreKit check finishes at launch, so
/// paying users upgrading from an older version never see Pro flicker off.
/// Debug builds launched with `-flutter.proUnlocked` (the UI tests) still
/// honour it.
@MainActor
@Observable
final class PurchaseStore {
    static let proProductID = "com.maskedsyntax.patterns.pro"

    private(set) var proUnlocked: Bool
    /// Bumped whenever a Pro unlock arrives outside a purchase the app
    /// started, such as a redeemed offer code. Settings watches it to
    /// confirm a redemption.
    private(set) var backgroundUnlockCount = 0
    /// True when this iPhone once showed Pro (the legacy flag) but the App
    /// Store has no purchase for the signed-in Apple Account, as when Pro
    /// was bought with another Apple Account. Settings then points to
    /// Restore purchases.
    private(set) var showsRestoreHint = false
    /// True only in builds compiled with TESTER_TOOLS (Debug, and TestFlight
    /// builds archived with it) that also run in TestFlight or Xcode. Builds
    /// for App Review leave the flag out, so reviewers never see the tools.
    private(set) var testerToolsAvailable = false

    private let prefs: FlutterPreferences
    private let keychain: ProUnlockKeychain
    private let trustsLegacyFlag: Bool
    private var updatesTask: Task<Void, Never>?
    private var launchCheck: Task<Void, Never>?
    private var lastReconciliation: Date?

    init(
        prefs: FlutterPreferences,
        keychain: ProUnlockKeychain = SystemProUnlockKeychain(),
        trustsLegacyFlag: Bool = PurchaseStore.launchedWithLegacyFlag
    ) {
        self.prefs = prefs
        self.keychain = keychain
        self.trustsLegacyFlag = trustsLegacyFlag
        proUnlocked = Self.initialUnlock(keychain: keychain.read(), legacy: prefs.bool(PreferenceKey.proUnlocked) ?? false)
    }

    /// Debug builds only: the UI tests unlock Pro with the
    /// `-flutter.proUnlocked` launch argument. Release builds never trust the
    /// UserDefaults flag.
    static var launchedWithLegacyFlag: Bool {
        #if DEBUG
        ProcessInfo.processInfo.arguments.contains("-flutter.proUnlocked")
        #else
        false
        #endif
    }

    /// What to show before StoreKit has been checked: the Keychain cache, or
    /// the legacy flag when the Keychain has not been written yet (the first
    /// launch after updating) or cannot be read. `reconcile` settles it.
    private static func initialUnlock(keychain: ProUnlockKeychainRead, legacy: Bool) -> Bool {
        switch keychain {
        case .unlocked: true
        case .absent, .unreadable: legacy
        }
    }

    /// Re-reads the cache after a wipe cleared the preferences. The Keychain
    /// cache is kept: a purchase is not personal data.
    func reloadCachedUnlock() {
        proUnlocked = Self.initialUnlock(keychain: keychain.read(), legacy: prefs.bool(PreferenceKey.proUnlocked) ?? false)
    }

    /// Call once at launch: finishes transactions left over from earlier
    /// sessions (including ones the Flutter build never completed), listens
    /// for new ones, and checks the current entitlements.
    ///
    /// Returns the launch check (leftover transactions, then the entitlement
    /// reconciliation) so tests can wait for it before acting.
    @discardableResult
    func start() -> Task<Void, Never> {
        if let launchCheck { return launchCheck }
        updatesTask = Task { [weak self] in
            for await update in Transaction.updates {
                await self?.handle(update)
            }
        }
        Task { [weak self] in
            let available = await Self.isTestBuild()
            self?.testerToolsAvailable = available
        }
        let check = Task { [weak self] in
            for await unfinished in Transaction.unfinished {
                await self?.handle(unfinished)
            }
            await self?.reconcile(force: true)
        }
        launchCheck = check
        return check
    }

    /// TestFlight installs run in the sandbox and Xcode installs in the Xcode
    /// environment; an App Store install is production. Only a verified app
    /// transaction counts, and anything unknown is treated as the App Store.
    private static func isTestBuild() async -> Bool {
        #if !TESTER_TOOLS
        return false
        #elseif DEBUG
        return true
        #else
        guard case let .verified(app)? = try? await AppTransaction.shared else { return false }
        return app.environment == .sandbox || app.environment == .xcode
        #endif
    }

    /// Tester tools only: forgets the Pro unlock this device has cached, so a
    /// test account whose purchases were cleared can buy again. If the
    /// signed-in account still owns Pro, the next launch unlocks it again.
    #if TESTER_TOOLS
    func forgetProOnThisDevice() {
        guard testerToolsAvailable else { return }
        keychain.remove()
        prefs.set(false, for: PreferenceKey.proUnlocked)
        proUnlocked = false
    }
    #endif

    /// Stops listening for transactions. The app never calls it (the store
    /// lives as long as the app); tests do, so stores from earlier tests do
    /// not keep finishing transactions in later ones.
    func stop() {
        updatesTask?.cancel()
        launchCheck?.cancel()
        updatesTask = nil
        launchCheck = nil
    }

    /// Grants Pro if the device holds a valid store-signed entitlement, and
    /// clears it if the store has explicitly revoked the purchase (a refund
    /// made while the app was not running, which `Transaction.updates` does
    /// not reliably replay). Reads StoreKit's local copy, so it needs no
    /// network and never prompts.
    ///
    /// When StoreKit reports nothing either way, the Keychain cache decides:
    /// a cached unlock is kept (the store may simply not have synced), and an
    /// unreadable Keychain changes nothing. Only with no cache at all is a
    /// legacy-flag-only unlock withdrawn. Throttled to every 15 minutes, as
    /// in Flutter.
    func reconcile(force: Bool = false) async {
        let now = Date()
        if !force, let last = lastReconciliation, now.timeIntervalSince(last) < 15 * 60 { return }
        lastReconciliation = now
        // A refunded purchase never counts, even while StoreKit still lists
        // it among current entitlements (that list can lag the refund).
        let refunded = await refundedProPurchase()
        if await hasProEntitlement(excluding: refunded) {
            setUnlocked(true)
        } else if refunded != nil {
            setUnlocked(false)
        } else if case .absent = keychain.read(), !trustsLegacyFlag, proUnlocked {
            // Only the editable UserDefaults flag said Pro.
            proUnlocked = false
            showsRestoreHint = true
        }
    }

    // MARK: Pro

    enum LoadError: Error {
        case purchasesUnavailable, productUnavailable, failed
    }

    enum PurchaseOutcome {
        case unlocked, cancelled, pending, failed
    }

    enum RestoreOutcome {
        case restored, notFound, cancelled, failed
    }

    /// Loads the Pro product, retrying three times with a short backoff to
    /// ride out transient store failures, as the Flutter paywall does.
    func loadProProduct() async throws(LoadError) -> Product {
        guard AppStore.canMakePayments else { throw .purchasesUnavailable }
        let products = try await loadWithRetry([Self.proProductID])
        guard let product = products.first else { throw .productUnavailable }
        return product
    }

    /// Applies the result of `PurchaseAction` for the Pro product.
    func completeProPurchase(_ result: Product.PurchaseResult) async -> PurchaseOutcome {
        switch result {
        case let .success(.verified(transaction)):
            setUnlocked(true)
            await transaction.finish()
            return .unlocked
        case let .success(.unverified(transaction, _)):
            // Flutter refuses purchases without verification data.
            await transaction.finish()
            return .failed
        case .userCancelled:
            return .cancelled
        case .pending:
            return .pending
        @unknown default:
            return .failed
        }
    }

    /// Restore purchases. Asks the App Store to sync (which may prompt the
    /// user to sign in), then checks the entitlements. Flutter gave a
    /// restore 12 seconds before saying nothing was found; a sync that hangs
    /// gets the same deadline.
    func restore() async -> RestoreOutcome {
        let sync = await syncWithDeadline(seconds: 12)
        lastReconciliation = Date()
        if await hasProEntitlement() {
            setUnlocked(true)
            return .restored
        }
        switch sync {
        case .finished, .timedOut: return .notFound
        case .cancelled: return .cancelled
        case .failed: return .failed
        }
    }

    // MARK: Private

    private func handle(_ result: VerificationResult<Transaction>) async {
        switch result {
        case let .verified(transaction):
            if transaction.productID == Self.proProductID {
                if transaction.revocationDate != nil {
                    // A refund. Keep Pro only if another valid entitlement
                    // exists. The refunded purchase itself is left out: StoreKit
                    // can still list it among current entitlements for a moment
                    // after delivering the refund, which kept Pro on.
                    if await !hasProEntitlement(excluding: transaction.originalID) { setUnlocked(false) }
                } else {
                    let wasUnlocked = proUnlocked
                    setUnlocked(true)
                    if !wasUnlocked { backgroundUnlockCount += 1 }
                }
            }
            await transaction.finish()
        case let .unverified(transaction, _):
            // Never grant from an unverified transaction.
            await transaction.finish()
        }
    }

    /// Whether a valid, unrefunded Pro entitlement exists, other than the
    /// purchase `excluded` (an original transaction id) when given.
    private func hasProEntitlement(excluding excluded: UInt64? = nil) async -> Bool {
        for await result in Transaction.currentEntitlements {
            if case let .verified(transaction) = result,
               transaction.productID == Self.proProductID,
               transaction.revocationDate == nil,
               transaction.originalID != excluded {
                return true
            }
        }
        return false
    }

    /// The original transaction id of the Pro purchase, when the latest
    /// store-signed Pro transaction carries a revocation date (a refund).
    /// No transaction, or an unverified one, is not proof of a refund.
    private func refundedProPurchase() async -> UInt64? {
        guard case let .verified(transaction)? = await Transaction.latest(for: Self.proProductID),
              transaction.revocationDate != nil else {
            return nil
        }
        return transaction.originalID
    }

    /// Persists every store-backed decision, even when the visible state is
    /// unchanged, so an unlock shown from the legacy flag is written to the
    /// Keychain once StoreKit confirms it.
    private func setUnlocked(_ unlocked: Bool) {
        if unlocked {
            keychain.storeUnlocked()
            showsRestoreHint = false
        } else {
            keychain.remove()
        }
        prefs.set(unlocked, for: PreferenceKey.proUnlocked)
        if unlocked != proUnlocked { proUnlocked = unlocked }
    }

    private func loadWithRetry(_ ids: [String]) async throws(LoadError) -> [Product] {
        let maxAttempts = 3
        for attempt in 1...maxAttempts {
            do {
                let products = try await Product.products(for: ids)
                if !products.isEmpty || attempt == maxAttempts { return products }
            } catch {
                if attempt == maxAttempts { throw .failed }
            }
            try? await Task.sleep(for: .milliseconds(400 * attempt))
        }
        return []
    }

    private enum SyncResult {
        case finished, timedOut, cancelled, failed
    }

    /// `AppStore.sync()` raced against a deadline. The losing task is left
    /// to finish on its own, since StoreKit's sync does not support
    /// cancellation.
    private func syncWithDeadline(seconds: Int) async -> SyncResult {
        let gate = ResumeOnce()
        return await withCheckedContinuation { continuation in
            Task { @MainActor in
                let result: SyncResult
                do {
                    try await AppStore.sync()
                    result = .finished
                } catch StoreKitError.userCancelled {
                    result = .cancelled
                } catch {
                    result = .failed
                }
                if gate.claim() { continuation.resume(returning: result) }
            }
            Task { @MainActor in
                try? await Task.sleep(for: .seconds(seconds))
                if gate.claim() { continuation.resume(returning: .timedOut) }
            }
        }
    }
}

@MainActor
private final class ResumeOnce {
    private var claimed = false

    func claim() -> Bool {
        if claimed { return false }
        claimed = true
        return true
    }
}

// MARK: Keychain cache

enum ProUnlockKeychainRead: Equatable {
    case unlocked, absent, unreadable
}

/// The device-only Pro cache. A protocol so tests can stand in for it.
protocol ProUnlockKeychain: Sendable {
    func read() -> ProUnlockKeychainRead
    func storeUnlocked()
    func remove()
}

/// A generic-password item readable after the first unlock since boot, never
/// synced to iCloud and never included in backups (`ThisDeviceOnly`).
struct SystemProUnlockKeychain: ProUnlockKeychain {
    var service = "com.maskedsyntax.patterns.pro"
    var account = "proUnlocked"

    private var query: [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
        ]
    }

    func read() -> ProUnlockKeychainRead {
        var request = query
        request[kSecReturnData as String] = true
        request[kSecMatchLimit as String] = kSecMatchLimitOne
        var result: AnyObject?
        switch SecItemCopyMatching(request as CFDictionary, &result) {
        case errSecSuccess:
            return (result as? Data) == Data([1]) ? .unlocked : .absent
        case errSecItemNotFound:
            return .absent
        default:
            // Locked before the first unlock, or another failure: unknown,
            // never "not Pro".
            return .unreadable
        }
    }

    func storeUnlocked() {
        let value = Data([1])
        let attributes: [String: Any] = [
            kSecValueData as String: value,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        ]
        let status = SecItemUpdate(query as CFDictionary, attributes as CFDictionary)
        if status == errSecItemNotFound {
            var item = query
            item.merge(attributes) { _, new in new }
            SecItemAdd(item as CFDictionary, nil)
        }
    }

    func remove() {
        SecItemDelete(query as CFDictionary)
    }
}
