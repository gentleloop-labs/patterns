import PatternsCore
import StoreKit
import SwiftUI

/// The onboarding-only Pro step (Android's `OnboardingPaywallPage`). It is the
/// same for everyone and never sees the onboarding answers. "Not now" is as
/// easy to reach as the purchase, and there is no urgency of any kind. The
/// regular paywall elsewhere in the app is unchanged.
struct OnboardingPaywallPage: View {
    let onDone: () -> Void

    @Environment(AppModel.self) private var model
    @Environment(\.purchase) private var purchase
    @State private var product: Product?
    @State private var busy = false
    @State private var message: String?

    private let content = OnboardingPaywallContent.self

    var body: some View {
        let s = model.strings
        OnboardingPage {
            MascotView(.neutral, height: 80)
                .padding(.leading, -MascotPose.neutral.sideInset(height: 80))
                .padding(.top, 20)
            PageTitle(text: s.onboardingPaywallText(key: content.headlineKey)).padding(.top, 16)
            PageBody(text: s.onboardingPaywallText(key: content.bodyKey)).padding(.top, 10)
            VStack(spacing: 10) {
                ForEach(content.highlighted, id: \.self) { tool in
                    PaywallToolRow(tool: tool)
                }
            }
            .padding(.top, 20)
            if let preview = content.highlighted.lazy.compactMap(ToolPreview.of).first {
                ToolPreviewCard(preview: preview).padding(.top, 14)
            }
            Text(s.onboardingPaywallText(key: "everything"))
                .font(.headline)
                .foregroundStyle(AppColors.textPrimary)
                .accessibilityAddTraits(.isHeader)
                .padding(.top, 20)
            VStack(alignment: .leading, spacing: 6) {
                ForEach(content.allTools, id: \.self) { tool in
                    Label {
                        Text(tool.name(s)).font(.subheadline).foregroundStyle(AppColors.textPrimary)
                    } icon: {
                        Image(systemName: "checkmark").font(.footnote.weight(.bold)).foregroundStyle(AppColors.accent)
                    }
                }
            }
            .padding(.top, 8)
            Text(s.onboardingPaywallText(key: "oneTime"))
                .font(.subheadline)
                .foregroundStyle(AppColors.textSecondary)
                .padding(.top, 16)
            if let message {
                Text(message)
                    .font(.subheadline)
                    .foregroundStyle(AppColors.textPrimary)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, 12)
                    .accessibilityAddTraits(.updatesFrequently)
            }
        } actions: {
            Button { Task { await buy() } } label: {
                Group {
                    if busy {
                        ProgressView().tint(AppColors.onAccent)
                    } else {
                        Text(product.map { s.onboardingPaywallBuy(price: $0.displayPrice) }
                             ?? s.onboardingPaywallText(key: "loading"))
                    }
                }
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(.accentProminent)
            .controlSize(.large)
            .disabled(product == nil || busy)
            SecondaryAction(title: s.onboardingPaywallText(key: "notNow"), action: onDone)
            SecondaryAction(title: s.onboardingPaywallText(key: "restore")) { Task { await restore() } }
                .disabled(busy)
        }
        .task { await load() }
        .onChange(of: model.store.backgroundUnlockCount) {
            // An Ask to Buy approval can land while this page is open.
            if model.proUnlocked { onDone() }
        }
    }

    private func load() async {
        model.events.paywallShown(.onboarding)
        do {
            product = try await model.store.loadProProduct()
        } catch {
            // No price means no purchase is possible now; say so rather than loading forever.
            message = model.strings.onboardingPaywallText(key: "unavailable")
        }
    }

    private func buy() async {
        guard let product, !busy else { return }
        let s = model.strings
        busy = true
        message = nil
        model.events.purchaseStarted(.onboarding)
        do {
            let result = try await purchase(product)
            switch await model.store.completeProPurchase(result) {
            case .unlocked:
                model.events.purchaseCompleted(restored: false, source: .onboarding)
                busy = false
                onDone()
            case .cancelled:
                model.events.purchaseCanceled(.onboarding)
                busy = false
            case .pending:
                message = s.onboardingPaywallText(key: "pending")
                busy = false
            case .failed:
                model.events.purchaseFailed(.onboarding)
                message = s.onboardingPaywallText(key: "failed")
                busy = false
            }
        } catch StoreKitError.userCancelled {
            model.events.purchaseCanceled(.onboarding)
            busy = false
        } catch {
            model.events.purchaseFailed(.onboarding)
            message = s.onboardingPaywallText(key: "failed")
            busy = false
        }
    }

    private func restore() async {
        guard !busy else { return }
        let s = model.strings
        busy = true
        message = nil
        model.events.restoreStarted(.onboarding)
        let outcome = await model.store.restore()
        busy = false
        switch outcome {
        case .restored:
            model.events.purchaseCompleted(restored: true, source: .onboarding)
            onDone()
        case .notFound:
            model.events.restoreNotFound(.onboarding)
            message = s.proPaywallRestoreNotFound
        case .failed:
            model.events.restoreFailed(.onboarding)
            message = s.proPaywallRestoreFailed
        case .cancelled:
            break
        }
    }
}

/// A highlighted Pro tool: symbol, name, one line and the Pro label; not a button.
private struct PaywallToolRow: View {
    let tool: PatternsTool
    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let s = model.strings
        let words = VStack(alignment: .leading, spacing: 2) {
            Text(tool.name(s)).font(.body.weight(.semibold)).foregroundStyle(AppColors.textPrimary)
            Text(tool.line(s)).font(.subheadline).foregroundStyle(AppColors.textSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .fixedSize(horizontal: false, vertical: true)
        Group {
            // At accessibility sizes the words get the row's full width.
            if typeSize.isAccessibilitySize {
                VStack(alignment: .leading, spacing: 10) {
                    HStack { IconBadge(systemImage: tool.systemImage); Spacer(); AccessTag(pro: true) }
                    words
                }
            } else {
                HStack(spacing: 14) { IconBadge(systemImage: tool.systemImage); words; AccessTag(pro: true) }
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(AppColors.card, in: .rect(cornerRadius: 18))
        .accessibilityElement(children: .combine)
    }
}
