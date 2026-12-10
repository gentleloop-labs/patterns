import Foundation
import XCTest
@testable import Patterns

/// The in-app feedback form's sending and error mapping.
@MainActor
final class FeedbackClientTests: XCTestCase {
    private struct StubTransport: FeedbackTransport {
        var status: Int = 202
        var error: Error?
        let received = Received()

        func post(_ body: Data) async throws -> Int {
            await received.store(body)
            if let error { throw error }
            return status
        }
    }

    private actor Received {
        private(set) var body: Data?
        func store(_ data: Data) { body = data }
    }

    private func payload() -> FeedbackPayload {
        FeedbackClient.payload(message: "  Restore did nothing.  ", replyEmail: " me@example.com ")
    }

    func testSendsOnlyTheMessageEmailAndVersions() async throws {
        let transport = StubTransport()
        let result = await FeedbackClient.send(payload(), transport: transport)
        XCTAssertEqual(result, .sent)
        let stored = await transport.received.body
        let body = try XCTUnwrap(stored)
        let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
        XCTAssertEqual(Set(json.keys), ["message", "replyEmail", "platform", "appVersion", "osVersion", "device"])
        XCTAssertEqual(json["message"], "Restore did nothing.")
        XCTAssertEqual(json["replyEmail"], "me@example.com")
        XCTAssertEqual(json["platform"], "ios")
        XCTAssertFalse(json["device"]!.isEmpty)
        XCTAssertTrue(json["appVersion"]!.contains("("))
    }

    func testEachFailureHasItsOwnResult() async {
        let cases: [(StubTransport, FeedbackResult)] = [
            (StubTransport(error: URLError(.notConnectedToInternet)), .offline),
            (StubTransport(error: URLError(.dataNotAllowed)), .offline),
            (StubTransport(error: URLError(.timedOut)), .connectionFailed),
            (StubTransport(error: URLError(.networkConnectionLost)), .connectionFailed),
            (StubTransport(error: URLError(.cannotFindHost)), .connectionFailed),
            (StubTransport(status: 429), .rateLimited),
            (StubTransport(status: 503), .serverFailed),
            (StubTransport(status: 400), .serverFailed),
            (StubTransport(error: URLError(.badServerResponse)), .serverFailed),
        ]
        for (transport, expected) in cases {
            let result = await FeedbackClient.send(payload(), transport: transport)
            XCTAssertEqual(result, expected, "\(transport.status) \(String(describing: transport.error))")
        }
    }

    func testEmailIsOptionalButMustLookValid() {
        XCTAssertTrue(FeedbackClient.isAcceptableEmail(""))
        XCTAssertTrue(FeedbackClient.isAcceptableEmail("  "))
        XCTAssertTrue(FeedbackClient.isAcceptableEmail("a.b@example.co"))
        XCTAssertFalse(FeedbackClient.isAcceptableEmail("not an email"))
        XCTAssertFalse(FeedbackClient.isAcceptableEmail("a@b"))
        XCTAssertFalse(FeedbackClient.isAcceptableEmail("a@b.c\nBcc: x@y.z"))
    }

    /// The Worker accepts the same characters for these fields.
    func testVersionFieldsMatchTheWorkerRules() {
        let rule = #"^[A-Za-z0-9 ._,()+-]{1,64}$"#
        let p = payload()
        for value in [p.appVersion, p.osVersion, p.device] {
            XCTAssertNotNil(value.range(of: rule, options: .regularExpression), value)
        }
    }

    func testProductionEndpointIsTheFeedbackWorker() {
        XCTAssertEqual(FeedbackClient.productionEndpoint.absoluteString,
                       "https://patterns-feedback.maskedsyntax.workers.dev/v1/feedback")
        XCTAssertEqual(FeedbackClient.maxCharacters, 4000)
    }
}
