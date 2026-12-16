import Foundation
import Network
import Observation
import UIKit

/// What the app sends to `backend/feedback`: the message, an optional
/// reply address, and the app, iOS and device versions. Nothing else.
struct FeedbackPayload: Encodable, Equatable {
    var message: String
    var replyEmail: String
    var platform = "ios"
    var appVersion: String
    var osVersion: String
    var device: String
}

/// Every result has its own short message, so nobody keeps retrying
/// without knowing why it failed.
enum FeedbackResult: Equatable {
    case sent, offline, connectionFailed, rateLimited, serverFailed
}

/// Posts a body and returns the HTTP status. A protocol so tests can stand in.
protocol FeedbackTransport: Sendable {
    func post(_ body: Data) async throws -> Int
}

struct HTTPFeedbackTransport: FeedbackTransport {
    let endpoint: URL

    func post(_ body: Data) async throws -> Int {
        var request = URLRequest(url: endpoint, timeoutInterval: 20)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = body
        let session = URLSession(configuration: .ephemeral)
        defer { session.finishTasksAndInvalidate() }
        let (_, response) = try await session.data(for: request)
        return (response as? HTTPURLResponse)?.statusCode ?? 0
    }
}

enum FeedbackClient {
    /// The Worker enforces the same limit.
    static let maxCharacters = 4000

    static let productionEndpoint = URL(string: "https://patterns-feedback.maskedsyntax.workers.dev/v1/feedback")!

    /// Debug builds can point at a local Worker with
    /// `PATTERNS_FEEDBACK_DEV_ENDPOINT`.
    static var endpoint: URL {
        #if DEBUG
        if let raw = ProcessInfo.processInfo.environment["PATTERNS_FEEDBACK_DEV_ENDPOINT"], let url = URL(string: raw) {
            return url
        }
        #endif
        return productionEndpoint
    }

    static func send(_ payload: FeedbackPayload, transport: FeedbackTransport) async -> FeedbackResult {
        guard let body = try? JSONEncoder().encode(payload) else { return .serverFailed }
        do {
            return result(forStatus: try await transport.post(body))
        } catch {
            return result(for: error)
        }
    }

    static func result(forStatus status: Int) -> FeedbackResult {
        switch status {
        case 200 ..< 300: .sent
        case 429: .rateLimited
        default: .serverFailed
        }
    }

    static func result(for error: Error) -> FeedbackResult {
        guard let error = error as? URLError else { return .serverFailed }
        switch error.code {
        case .notConnectedToInternet, .dataNotAllowed, .internationalRoamingOff:
            return .offline
        case .timedOut, .networkConnectionLost, .cannotFindHost, .cannotConnectToHost, .dnsLookupFailed,
             .secureConnectionFailed:
            return .connectionFailed
        default:
            return .serverFailed
        }
    }

    /// Empty is fine (no reply wanted); otherwise a plausible address.
    static func isAcceptableEmail(_ email: String) -> Bool {
        let trimmed = email.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return true }
        return trimmed.count <= 254
            && trimmed.range(of: #"^[^\s@<>()",;:]+@[^\s@<>()",;:]+\.[^\s@<>()",;:]+$"#, options: .regularExpression) != nil
    }

    /// For example "2.0.3 (106)".
    static var appVersion: String {
        let info = Bundle.main.infoDictionary
        let version = info?["CFBundleShortVersionString"] as? String ?? "?"
        let build = info?["CFBundleVersion"] as? String ?? "?"
        return "\(version) (\(build))"
    }

    /// The hardware identifier, such as "iPhone17,1".
    static var deviceModel: String {
        if let simulated = ProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] { return simulated }
        var info = utsname()
        uname(&info)
        return withUnsafeBytes(of: &info.machine) { raw in
            String(decoding: raw.prefix { $0 != 0 }, as: UTF8.self)
        }
    }

    @MainActor
    static func payload(message: String, replyEmail: String) -> FeedbackPayload {
        FeedbackPayload(
            message: message.trimmingCharacters(in: .whitespacesAndNewlines),
            replyEmail: replyEmail.trimmingCharacters(in: .whitespacesAndNewlines),
            appVersion: appVersion,
            osVersion: UIDevice.current.systemVersion,
            device: deviceModel
        )
    }
}

/// Live connectivity, so the form can say "offline" before Send is tapped.
@MainActor
@Observable
final class NetworkReachability {
    private(set) var isOnline = true
    private var monitor: NWPathMonitor?

    func start() {
        guard monitor == nil else { return }
        let monitor = NWPathMonitor()
        monitor.pathUpdateHandler = { [weak self] path in
            let online = path.status == .satisfied
            Task { @MainActor in self?.isOnline = online }
        }
        monitor.start(queue: DispatchQueue(label: "com.maskedsyntax.patterns.reachability"))
        self.monitor = monitor
    }

    func stop() {
        monitor?.cancel()
        monitor = nil
    }
}
