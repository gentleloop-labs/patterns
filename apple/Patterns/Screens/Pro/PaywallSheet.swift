import StoreKit
import SwiftUI

/// `PaywallSheet` from `lib/widgets/paywall_sheet.dart`: sells the one-time
/// Patterns Pro unlock, as a native sheet.
struct PaywallSheet: View {
    var entryPoint: ProEntryPoint = .settings

    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation
    @Environment(\.dismiss) private var dismiss
    @Environment(\.purchase) private var purchase

    @State private var product: Product?
    @State private var loadError: PurchaseStore.LoadError?
    @State private var loading = true
    @State private var purchaseInFlight = false

    @State private var showsAllTools = false

    var body: some View {
        let strings = model.strings
        NavigationStack {
            ScrollView {
                VStack(spacing: 0) {
                    PaywallHero()
                    VStack(spacing: 6) {
                        Text(strings.proPaywallHeroTitle)
                            .font(.title2.weight(.bold))
                            .foregroundStyle(AppColors.textPrimary)
                            .accessibilityAddTraits(.isHeader)
                        if let line = entryPoint.headline(strings) {
                            Text(line)
                                .font(.subheadline)
                                .foregroundStyle(AppColors.textSecondary)
                        }
                        priceLine(strings)
                    }
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.top, 20)
                    VStack(alignment: .leading, spacing: 18) {
                        PaywallFactRow(systemImage: "sparkles",
                                       title: strings.proPaywallEveryToolTitle,
                                       detail: strings.proPaywallEveryToolBody)
                        PaywallFactRow(systemImage: "checkmark.seal",
                                       title: strings.proPaywallPayOnceTitle,
                                       detail: strings.proPaywallPayOnceBody)
                        PaywallFactRow(systemImage: "arrow.clockwise",
                                       title: strings.proPaywallNewPhoneTitle,
                                       detail: strings.proPaywallNewPhoneBodyApple)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, 26)
                    Button { showsAllTools = true } label: {
                        HStack(spacing: 4) {
                            Text(strings.proPaywallSeeAllTools)
                            Image(systemName: "chevron.right").font(.footnote.weight(.semibold))
                        }
                        .font(.subheadline.weight(.semibold))
                    }
                    .tint(AppColors.accent)
                    .padding(.top, 24)
                }
                .padding(.horizontal, 24)
                .padding(.bottom, 20)
            }
            .safeAreaInset(edge: .bottom) {
                purchaseArea(strings)
                    .padding(.horizontal, 24)
                    .padding(.top, 12)
                    .padding(.bottom, 8)
                    .background(.bar)
            }
            .background(AppColors.surface)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.closeAction, systemImage: "xmark") { dismiss() }
                        .disabled(purchaseInFlight)
                }
            }
            .sheet(isPresented: $showsAllTools) { ProToolsSheet() }
        }
        .overlay(alignment: .top) { ToastHost() }
        .task { await loadProduct() }
        .onAppear { model.events.paywallShown(entryPoint) }
        .onChange(of: model.store.backgroundUnlockCount) {
            // An Ask to Buy approval or a purchase finished on another
            // device can land while the sheet is open.
            if model.proUnlocked { finish(restored: false) }
        }
    }

    /// "$19.99 · one time". A same-sized placeholder while the price loads,
    /// so the page does not jump; nothing when it failed (the error shows
    /// above the buttons).
    @ViewBuilder private func priceLine(_ strings: Strings) -> some View {
        if let product {
            Text(strings.proPaywallOneTimePrice(price: product.displayPrice))
                .font(.headline)
                .foregroundStyle(AppColors.accent)
        } else if loading {
            Text(strings.proPaywallOneTimePrice(price: "$00.00"))
                .font(.headline)
                .redacted(reason: .placeholder)
                .accessibilityHidden(true)
        }
    }

    @ViewBuilder private func purchaseArea(_ strings: Strings) -> some View {
        if loading {
            ProgressView()
                .frame(maxWidth: .infinity)
                .padding(.vertical, 16)
                .accessibilityLabel(strings.proPaywallLoadingLabel)
        } else if let loadError {
            VStack(spacing: 10) {
                Text(message(for: loadError, strings))
                    .font(.subheadline)
                    .foregroundStyle(AppColors.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button { Task { await loadProduct() } } label: {
                    Text(strings.proPaywallTryAgainAction).frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .controlSize(.large)
                Button(strings.proPaywallRestorePurchasesAction) { Task { await restore() } }
                    .disabled(purchaseInFlight)
            }
        } else {
            VStack(spacing: 10) {
                Button { Task { await buy() } } label: {
                    Group {
                        if purchaseInFlight {
                            ProgressView().tint(AppColors.onAccent)
                        } else {
                            Text(product.map { strings.proPaywallUnlockWithPrice(price: $0.displayPrice) }
                                ?? strings.proPaywallUnlockAction)
                        }
                    }
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.accentProminent)
                .controlSize(.large)
                .disabled(purchaseInFlight)
                Button(strings.proPaywallRestorePurchasesAction) { Task { await restore() } }
                    .font(.subheadline)
                    .disabled(purchaseInFlight)
            }
        }
    }

    private func message(for error: PurchaseStore.LoadError, _ strings: Strings) -> String {
        switch error {
        case .purchasesUnavailable: strings.proPaywallPurchasesUnavailable
        case .productUnavailable: strings.proPaywallProductUnavailable
        case .failed: strings.proPaywallProductLoadFailed
        }
    }

    private func loadProduct() async {
        loading = true
        loadError = nil
        do {
            product = try await model.store.loadProProduct()
            model.events.productLoadResult(.success)
        } catch {
            product = nil
            loadError = error
            switch error {
            case .purchasesUnavailable, .productUnavailable: model.events.productLoadResult(.unavailable)
            case .failed: model.events.productLoadResult(.error)
            }
        }
        loading = false
    }

    private func buy() async {
        guard let product, !purchaseInFlight else { return }
        let strings = model.strings
        purchaseInFlight = true
        model.events.purchaseStarted(entryPoint)
        do {
            let result = try await purchase(product)
            switch await model.store.completeProPurchase(result) {
            case .unlocked:
                model.events.purchaseCompleted(restored: false, source: entryPoint)
                finish(restored: false)
            case .cancelled:
                model.events.purchaseCanceled(entryPoint)
                purchaseInFlight = false
            case .pending:
                purchaseInFlight = false
            case .failed:
                model.events.purchaseFailed(entryPoint)
                purchaseInFlight = false
                navigation.showToast(strings.proPaywallPurchaseFailed, kind: .error)
            }
        } catch StoreKitError.userCancelled {
            model.events.purchaseCanceled(entryPoint)
            purchaseInFlight = false
        } catch is Product.PurchaseError {
            // Refused before the store sheet opened.
            model.events.purchaseFailed(entryPoint)
            purchaseInFlight = false
            navigation.showToast(strings.proPaywallPurchaseStartFailed, kind: .error)
        } catch {
            model.events.purchaseFailed(entryPoint)
            purchaseInFlight = false
            navigation.showToast(strings.proPaywallPurchaseFailed, kind: .error)
        }
    }

    private func restore() async {
        guard !purchaseInFlight else { return }
        let strings = model.strings
        purchaseInFlight = true
        model.events.restoreStarted(entryPoint)
        let outcome = await model.store.restore()
        purchaseInFlight = false
        switch outcome {
        case .restored:
            model.events.purchaseCompleted(restored: true, source: entryPoint)
            finish(restored: true)
        case .notFound:
            model.events.restoreNotFound(entryPoint)
            navigation.showToast(strings.proPaywallRestoreNotFound, kind: .info)
        case .failed:
            model.events.restoreFailed(entryPoint)
            navigation.showToast(strings.proPaywallRestoreFailed, kind: .error)
        case .cancelled:
            break
        }
    }

    private func finish(restored: Bool) {
        purchaseInFlight = false
        dismiss()
        navigation.dialog = .proUnlocked(restored: restored)
    }
}

/// Doodle on faint gold rings, across the top of the paywall.
private struct PaywallHero: View {
    var body: some View {
        ZStack {
            Canvas { context, size in
                let center = CGPoint(x: size.width * 0.62, y: size.height * 0.5)
                for step in 0..<6 {
                    let w = 70 + CGFloat(step) * 46, h = 52 + CGFloat(step) * 30
                    let rect = CGRect(x: center.x - w / 2, y: center.y - h / 2, width: w, height: h)
                    context.stroke(Path(roundedRect: rect, cornerRadius: h * 0.45),
                                   with: .color(AppColors.accent.opacity(0.28 - Double(step) * 0.035)),
                                   lineWidth: 1.2)
                }
            }
            .accessibilityHidden(true)
            MascotView(.holdingHeart, height: 96)
        }
        .frame(height: 170)
        .frame(maxWidth: .infinity)
        .background(AppColors.accent.opacity(0.07), in: .rect(cornerRadius: 24))
        .clipShape(.rect(cornerRadius: 24))
    }
}

/// One fact about paying once: a gold icon, a short title and one line.
private struct PaywallFactRow: View {
    let systemImage: String
    let title: String
    let detail: String

    var body: some View {
        HStack(alignment: .top, spacing: 14) {
            Image(systemName: systemImage)
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(AppColors.onAccent)
                .frame(width: 40, height: 40)
                .background(AppColors.accent, in: .circle)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.body.weight(.semibold))
                    .foregroundStyle(AppColors.textPrimary)
                Text(detail)
                    .font(.subheadline)
                    .foregroundStyle(AppColors.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

/// Every Pro tool, grouped by the Practice tab's ERP stages.
private struct ProToolsSheet: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let strings = model.strings
        NavigationStack {
            List {
                ForEach(RecoveryDestination.Stage.allCases, id: \.self) { stage in
                    let tools = RecoveryDestination.tools(in: stage).filter(\.isPro)
                    if !tools.isEmpty {
                        Section {
                            ForEach(tools, id: \.self) { tool in
                                HStack(spacing: 14) {
                                    Image(systemName: tool.systemImage)
                                        .font(.title3)
                                        .foregroundStyle(AppColors.accent)
                                        .frame(width: 30)
                                        .accessibilityHidden(true)
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(tool.title(strings)).font(.body.weight(.semibold))
                                        Text(tool.subtitle(strings))
                                            .font(.footnote)
                                            .foregroundStyle(AppColors.textSecondary)
                                    }
                                }
                                .padding(.vertical, 2)
                                .accessibilityElement(children: .combine)
                            }
                        } header: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(strings.recoveryStageTitle(stage: stage.rawValue))
                                    .font(.subheadline.weight(.semibold))
                                    .foregroundStyle(AppColors.accent)
                                    .accessibilityAddTraits(.isHeader)
                                Text(strings.recoveryStageSubtitle(stage: stage.rawValue))
                                    .font(.footnote)
                                    .foregroundStyle(AppColors.textSecondary)
                            }
                            .textCase(nil)
                        }
                    }
                }
            }
            .safeAreaInset(edge: .bottom) {
                Text(strings.onboardingPaywallText(key: "freeStaysFree"))
                    .font(.footnote)
                    .foregroundStyle(AppColors.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 20)
                    .padding(.vertical, 10)
                    .background(.bar)
            }
            .navigationTitle(strings.proPaywallTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.closeAction) { dismiss() }
                }
            }
        }
        .presentationDetents([.large])
    }
}
