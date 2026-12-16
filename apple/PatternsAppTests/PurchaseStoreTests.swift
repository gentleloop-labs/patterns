import PatternsCore
import StoreKit
import StoreKitTest
import XCTest
@testable import Patterns

/// Runs `PurchaseStore` against the local `Patterns.storekit` configuration.
@MainActor
final class PurchaseStoreTests: XCTestCase {
    private var session: SKTestSession!
    private var defaults: UserDefaults!
    private var suiteName: String!

    override func setUp() async throws {
        session = try SKTestSession(configurationFileNamed: "Patterns")
        session.resetToDefaultState()
        session.clearTransactions()
        session.disableDialogs = true
        suiteName = "PurchaseStoreTests.\(UUID().uuidString)"
        defaults = UserDefaults(suiteName: suiteName)
    }

    override func tearDown() async throws {
        // Stores from this test must not keep handling (and finishing)
        // transactions while the next test runs.
        for store in stores { store.stop() }
        stores = []
        // Refund before clearing: clearing reaches StoreKit's entitlement
        // list late, but a refunded purchase never counts, so whatever is
        // still listed cannot unlock Pro in the next test.
        for transaction in session.allTransactions() where transaction.cancelDate == nil {
            try? session.refundTransaction(identifier: transaction.identifier)
        }
        session.clearTransactions()
        defaults.removePersistentDomain(forName: suiteName)
    }

    private var keychain: FakeProUnlockKeychain!
    private var stores: [PurchaseStore] = []

    /// `cached` is the legacy UserDefaults flag; `keychain` the device-only
    /// cache. Each test gets its own in-memory Keychain.
    private func makeStore(
        cached: Bool? = nil,
        keychain state: ProUnlockKeychainRead = .absent,
        trustsLegacyFlag: Bool = false
    ) -> (PurchaseStore, FlutterPreferences) {
        let prefs = FlutterPreferences(defaults: defaults)
        if let cached { prefs.set(cached, for: PreferenceKey.proUnlocked) }
        keychain = FakeProUnlockKeychain(state)
        let store = PurchaseStore(prefs: prefs, keychain: keychain, trustsLegacyFlag: trustsLegacyFlag)
        stores.append(store)
        return (store, prefs)
    }

    /// `SKTestSession` can only simulate purchases when StoreKit testing is
    /// reachable; from `xcodebuild` on some simulator runtimes every session
    /// call fails with SKInternalErrorDomain 3. Tests that need it skip
    /// rather than hang on a real store sheet. Run them from Xcode.
    private func requireTestSession() async throws {
        // Loading the product proves the session works without creating a
        // purchase that would then have to be cleared.
        do {
            let products = try await Product.products(for: [PurchaseStore.proProductID])
            if products.isEmpty { throw XCTSkip("StoreKit test session returned no products here") }
        } catch let skip as XCTSkip {
            throw skip
        } catch {
            throw XCTSkip("StoreKit test session unavailable here: \(error)")
        }
        // Every test starts with no valid Pro purchase. Earlier tests refund
        // theirs on the way out; wait until StoreKit reflects that.
        let deadline = ContinuousClock.now + .seconds(10)
        while await hasEntitlement(), ContinuousClock.now < deadline {
            try? await Task.sleep(for: .milliseconds(100))
        }
        let leftover = await hasEntitlement()
        XCTAssertFalse(leftover, "StoreKit still lists a cleared purchase")
    }

    private func waitUntil(_ condition: @MainActor () -> Bool, timeout: Duration = .seconds(10)) async {
        let deadline = ContinuousClock.now + timeout
        while !condition(), ContinuousClock.now < deadline {
            try? await Task.sleep(for: .milliseconds(100))
        }
    }

    func testLoadsProduct() async throws {
        try await requireTestSession()
        let (store, _) = makeStore()
        let pro = try await store.loadProProduct()
        XCTAssertEqual(pro.id, PurchaseStore.proProductID)
    }

    /// The Keychain cache is honoured with no store entitlement at all, as
    /// when StoreKit has not synced.
    func testKeychainUnlockSurvivesMissingEntitlement() async {
        let (store, _) = makeStore(keychain: .unlocked)
        XCTAssertTrue(store.proUnlocked)
        await store.reconcile(force: true)
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(keychain.state, .unlocked)
    }

    /// An edited UserDefaults flag (planted through a backup) is shown only
    /// until StoreKit is checked, then withdrawn without touching anything.
    func testEditedLegacyFlagDoesNotUnlock() async {
        let (store, prefs) = makeStore(cached: true)
        XCTAssertTrue(store.proUnlocked, "shown until the first check, so upgrades never flicker")
        await store.reconcile(force: true)
        XCTAssertFalse(store.proUnlocked)
        XCTAssertEqual(keychain.state, .absent)
        XCTAssertEqual(prefs.bool(PreferenceKey.proUnlocked), true, "the legacy flag itself is left alone")
        XCTAssertTrue(store.showsRestoreHint, "a buyer on another Apple Account is pointed to Restore")
    }

    /// An unreadable Keychain (before the first unlock after a restart) is
    /// unknown, never "not Pro": nothing changes.
    func testUnreadableKeychainChangesNothing() async {
        let (store, _) = makeStore(cached: true, keychain: .unreadable)
        XCTAssertTrue(store.proUnlocked)
        await store.reconcile(force: true)
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(keychain.writes, 0)
    }

    /// Debug UI tests unlock Pro with `-flutter.proUnlocked`.
    func testLegacyFlagTrustedWhenLaunchedForUITests() async {
        let (store, _) = makeStore(cached: true, trustsLegacyFlag: true)
        await store.reconcile(force: true)
        XCTAssertTrue(store.proUnlocked)
    }

    /// "Wipe all data" clears the preferences but keeps the purchase.
    func testWipeKeepsKeychainUnlock() async {
        let (store, prefs) = makeStore(cached: true, keychain: .unlocked)
        prefs.clear()
        store.reloadCachedUnlock()
        XCTAssertTrue(store.proUnlocked)
    }

    /// Nothing cached anywhere: not Pro.
    func testNoCacheMeansFree() async {
        let (store, _) = makeStore()
        XCTAssertFalse(store.proUnlocked)
        await store.reconcile(force: true)
        XCTAssertFalse(store.proUnlocked)
        XCTAssertFalse(store.showsRestoreHint, "never shown to people who never had Pro")
    }

    /// The real Keychain item round-trips, under a test-only service name.
    func testSystemKeychainRoundTrip() {
        let item = SystemProUnlockKeychain(service: "PurchaseStoreTests.\(UUID().uuidString)")
        XCTAssertEqual(item.read(), .absent)
        item.storeUnlocked()
        XCTAssertEqual(item.read(), .unlocked)
        item.storeUnlocked()
        XCTAssertEqual(item.read(), .unlocked)
        item.remove()
        XCTAssertEqual(item.read(), .absent)
    }

    /// A purchase made outside the app (the Flutter build, another device,
    /// an offer code) unlocks Pro, and a refund takes it away again.
    func testOutsidePurchaseUnlocksAndRefundRevokes() async throws {
        try await requireTestSession()
        let (store, prefs) = makeStore()
        // Let the launch check finish first, so the purchase below arrives
        // as an update (an outside unlock), not through that check.
        await store.start().value
        XCTAssertFalse(store.proUnlocked)

        try await session.buyProduct(identifier: PurchaseStore.proProductID)
        await waitUntil { store.proUnlocked }
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(prefs.bool(PreferenceKey.proUnlocked), true)
        XCTAssertEqual(keychain.state, .unlocked)
        XCTAssertEqual(store.backgroundUnlockCount, 1)

        let transaction = try XCTUnwrap(session.allTransactions().first { $0.productIdentifier == PurchaseStore.proProductID })
        try session.refundTransaction(identifier: transaction.identifier)
        await waitUntil({ !store.proUnlocked }, timeout: .seconds(30))
        if store.proUnlocked { try await requireRefundDelivered(transaction.identifier, wait: .zero) }
        XCTAssertFalse(store.proUnlocked)
        XCTAssertEqual(prefs.bool(PreferenceKey.proUnlocked), false)
        XCTAssertEqual(keychain.state, .absent)
    }

    /// A refund made while the app was closed is found at the next launch:
    /// the cached unlock is cleared even though no update is delivered to a
    /// running listener.
    func testRefundWhileClosedRevokesAtLaunch() async throws {
        try await requireTestSession()
        try await session.buyProduct(identifier: PurchaseStore.proProductID)
        let transaction = try XCTUnwrap(session.allTransactions().first { $0.productIdentifier == PurchaseStore.proProductID })
        try session.refundTransaction(identifier: transaction.identifier)
        // The test session applies the refund asynchronously; on a real
        // device it is already in StoreKit's local copy by the next launch.
        try await requireRefundDelivered(transaction.identifier)

        let (store, prefs) = makeStore(cached: true, keychain: .unlocked)
        XCTAssertTrue(store.proUnlocked)
        await store.reconcile(force: true)
        let state = store.proUnlocked ? await storeKitState(refunded: transaction.identifier) : ""
        XCTAssertFalse(store.proUnlocked, state)
        XCTAssertEqual(prefs.bool(PreferenceKey.proUnlocked), false)
        XCTAssertEqual(keychain.state, .absent)
    }

    /// An existing entitlement found at launch unlocks Pro, as after a
    /// reinstall or a wipe.
    func testLaunchReconciliationGrantsExistingEntitlement() async throws {
        try await requireTestSession()
        try await session.buyProduct(identifier: PurchaseStore.proProductID)
        let (store, _) = makeStore()
        store.start()
        await waitUntil { store.proUnlocked }
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(keychain.state, .unlocked)
    }

    /// Upgrading from an older version: the legacy flag shows Pro at once,
    /// and the store entitlement moves it into the Keychain.
    func testUpgradeMovesLegacyUnlockIntoKeychain() async throws {
        try await requireTestSession()
        try await session.buyProduct(identifier: PurchaseStore.proProductID)
        let (store, _) = makeStore(cached: true)
        XCTAssertTrue(store.proUnlocked)
        let deadline = ContinuousClock.now + .seconds(10)
        while await !hasEntitlement(), ContinuousClock.now < deadline {
            try? await Task.sleep(for: .milliseconds(100))
        }
        await store.reconcile(force: true)
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(keychain.state, .unlocked)
    }

    /// Waits for StoreKit to report the refund of test transaction `id`.
    /// Test mode occasionally never delivers it (the session marks the
    /// purchase cancelled while StoreKit still reports it valid, seen about
    /// once in 60 runs). The app cannot act on a refund it never receives,
    /// so the test is skipped then rather than failed: it could not judge
    /// the app.
    private func requireRefundDelivered(_ id: UInt, wait: Duration = .seconds(30)) async throws {
        let deadline = ContinuousClock.now + wait
        while true {
            if case let .verified(latest)? = await Transaction.latest(for: PurchaseStore.proProductID),
               latest.revocationDate != nil {
                return
            }
            if ContinuousClock.now >= deadline { break }
            try? await Task.sleep(for: .milliseconds(100))
        }
        throw XCTSkip("StoreKit test mode did not deliver the refund: \(await storeKitState(refunded: id))")
    }

    /// What StoreKit lists, for failure messages: the refunded test
    /// transaction, the latest Pro transaction and every current entitlement.
    private func storeKitState(refunded: UInt) async -> String {
        var lines = ["refunded test transaction \(refunded)"]
        if case let .verified(t)? = await Transaction.latest(for: PurchaseStore.proProductID) {
            lines.append("latest \(t.id) original \(t.originalID) revoked \(t.revocationDate != nil)")
        } else {
            lines.append("latest: none or unverified")
        }
        for await result in Transaction.currentEntitlements {
            if case let .verified(t) = result {
                lines.append("entitlement \(t.id) original \(t.originalID) revoked \(t.revocationDate != nil)")
            }
        }
        lines.append("session: " + session.allTransactions().map { "\($0.identifier) cancelled \($0.cancelDate != nil)" }.joined(separator: ", "))
        return lines.joined(separator: "; ")
    }

    private func hasEntitlement() async -> Bool {
        for await result in Transaction.currentEntitlements {
            if case let .verified(t) = result, t.productID == PurchaseStore.proProductID, t.revocationDate == nil { return true }
        }
        return false
    }

    func testRestoreFindsPurchase() async throws {
        try await requireTestSession()
        try await session.buyProduct(identifier: PurchaseStore.proProductID)
        let (store, _) = makeStore()
        let outcome = await store.restore()
        XCTAssertEqual(outcome, .restored)
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(keychain.state, .unlocked)
    }

    func testRestoreWithNothingToRestore() async throws {
        try await requireTestSession()
        let (store, _) = makeStore()
        let outcome = await store.restore()
        XCTAssertTrue(outcome == .notFound || outcome == .failed, "\(outcome)")
        XCTAssertFalse(store.proUnlocked)
    }

    func testPurchaseThroughTheAppUnlocks() async throws {
        try await requireTestSession()
        let (store, prefs) = makeStore()
        let product = try await store.loadProProduct()
        let result = try await product.purchase()
        let outcome = await store.completeProPurchase(result)
        XCTAssertEqual(outcome, .unlocked)
        XCTAssertTrue(store.proUnlocked)
        XCTAssertEqual(prefs.bool(PreferenceKey.proUnlocked), true)
        XCTAssertEqual(keychain.state, .unlocked)
    }
}

/// In-memory stand-in for the device-only Keychain cache.
final class FakeProUnlockKeychain: ProUnlockKeychain, @unchecked Sendable {
    private(set) var state: ProUnlockKeychainRead
    private(set) var writes = 0

    init(_ state: ProUnlockKeychainRead) { self.state = state }

    func read() -> ProUnlockKeychainRead { state }
    func storeUnlocked() { if state != .unreadable { state = .unlocked }; writes += 1 }
    func remove() { if state != .unreadable { state = .absent }; writes += 1 }
}
