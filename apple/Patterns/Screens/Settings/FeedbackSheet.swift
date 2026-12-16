import PatternsCore
import SwiftUI

/// Write feedback in the app; `backend/feedback` emails it to the developer.
/// The draft is kept on the device until it is sent, so a failed send never
/// loses it, and every failure says why.
struct FeedbackSheet: View {
    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation
    @Environment(\.dismiss) private var dismiss

    var transport: FeedbackTransport = HTTPFeedbackTransport(endpoint: FeedbackClient.endpoint)

    @State private var message = ""
    @State private var email = ""
    @State private var sending = false
    @State private var failure: FeedbackResult?
    @State private var reachability = NetworkReachability()
    @FocusState private var messageFocused: Bool

    static let draftKey = "feedbackDraft"
    static let draftEmailKey = "feedbackDraftEmail"

    private var trimmed: String { message.trimmingCharacters(in: .whitespacesAndNewlines) }
    private var tooLong: Bool { message.count > FeedbackClient.maxCharacters }
    private var emailOK: Bool { FeedbackClient.isAcceptableEmail(email) }
    private var canSend: Bool { !trimmed.isEmpty && !tooLong && emailOK && reachability.isOnline && !sending }

    var body: some View {
        let strings = model.strings
        NavigationStack {
            Form {
                if !reachability.isOnline {
                    statusRow(strings.feedbackOffline, icon: "wifi.slash")
                } else if let failure, let text = text(for: failure, strings) {
                    statusRow(text, icon: "exclamationmark.circle")
                }

                Section {
                    ZStack(alignment: .topLeading) {
                        if message.isEmpty {
                            Text(strings.feedbackMessagePlaceholder)
                                .foregroundStyle(.secondary)
                                .padding(.top, 8)
                                .padding(.leading, 5)
                                .accessibilityHidden(true)
                        }
                        TextEditor(text: $message)
                            .focused($messageFocused)
                            .frame(minHeight: 180)
                            .scrollContentBackground(.hidden)
                            .accessibilityLabel(strings.feedbackMessagePlaceholder)
                    }
                } footer: {
                    Text("\(message.count)/\(FeedbackClient.maxCharacters)")
                        .monospacedDigit()
                        .foregroundStyle(tooLong ? AppColors.negative : .secondary)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
                .listRowBackground(AppColors.card)

                Section {
                    TextField(strings.feedbackEmailLabel, text: $email)
                        .keyboardType(.emailAddress)
                        .textContentType(.emailAddress)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                } footer: {
                    Text(emailOK ? strings.feedbackPrivacyNote : strings.feedbackEmailInvalid)
                        .foregroundStyle(emailOK ? .secondary : AppColors.negative)
                }
                .listRowBackground(AppColors.card)
            }
            .appListBackground()
            .navigationTitle(strings.settingsSendFeedbackTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.cancelAction) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    if sending {
                        ProgressView()
                    } else {
                        Button(strings.feedbackSendAction) { Task { await send() } }
                            .disabled(!canSend)
                    }
                }
            }
        }
        .onAppear {
            message = model.prefs.string(Self.draftKey) ?? ""
            email = model.prefs.string(Self.draftEmailKey) ?? ""
            reachability.start()
            messageFocused = message.isEmpty
            model.events.feedbackStarted()
        }
        .onDisappear { reachability.stop() }
        .onChange(of: message) { _, value in saveDraft(value, key: Self.draftKey); failure = nil }
        .onChange(of: email) { _, value in saveDraft(value, key: Self.draftEmailKey) }
        .interactiveDismissDisabled(sending)
    }

    private func statusRow(_ text: String, icon: String) -> some View {
        Section {
            Label(text, systemImage: icon)
                .foregroundStyle(AppColors.negative)
                .accessibilityAddTraits(.updatesFrequently)
        }
        .listRowBackground(AppColors.card)
    }

    private func text(for result: FeedbackResult, _ strings: Strings) -> String? {
        switch result {
        case .sent: nil
        case .offline: strings.feedbackOffline
        case .connectionFailed: strings.feedbackConnectionFailed
        case .rateLimited: strings.feedbackRateLimited
        case .serverFailed: strings.feedbackServerFailed
        }
    }

    private func saveDraft(_ value: String, key: String) {
        if value.isEmpty { model.prefs.remove(key) } else { model.prefs.set(value, for: key) }
    }

    private func send() async {
        guard canSend else { return }
        sending = true
        failure = nil
        let result = await FeedbackClient.send(FeedbackClient.payload(message: message, replyEmail: email), transport: transport)
        sending = false
        if result == .sent {
            model.prefs.remove(Self.draftKey)
            model.prefs.remove(Self.draftEmailKey)
            navigation.showToast(model.strings.feedbackSent, kind: .success)
            dismiss()
        } else {
            failure = result
            if let text = text(for: result, model.strings) {
                UIAccessibility.post(notification: .announcement, argument: text)
            }
        }
    }
}
