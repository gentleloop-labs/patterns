import XCTest

/// The conversational onboarding on a fresh install, as Android's
/// `OnboardingFlowOnDeviceTest`. Needs a clean install: run
/// `xcrun simctl uninstall <device> com.maskedsyntax.patterns` first, or
/// the tests skip (an existing user never sees onboarding).
///
/// Every screen is attached as a screenshot for review.
final class OnboardingFlowTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = false
        // The flow is long, and scrolling to lower options is slow in UI tests.
        executionTimeAllowance = 600
        app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(en)", "-AppleLocale", "en_US", "-flutter.appLockEnabled", "<false/>"]
    }

    private func shot(_ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    private func tap(_ label: String, file: StaticString = #filePath, line: UInt = #line) {
        let button = app.buttons[label].firstMatch
        if !button.waitForExistence(timeout: 5) || !button.isHittable {
            // Long pages: the option may be below the fold.
            for _ in 0..<4 where !button.isHittable { app.swipeUp(velocity: .slow) }
        }
        XCTAssertTrue(button.exists, "no button \(label)", file: file, line: line)
        button.tap()
    }

    private func continueOn(_ name: String) {
        sleep(1)
        shot(name)
        tap("Continue")
    }

    private func requireFreshInstall() throws {
        app.launch()
        if !app.buttons["Get started"].waitForExistence(timeout: 8) {
            throw XCTSkip("Not a fresh install: uninstall the app before running onboarding tests")
        }
    }

    /// Every question answered, every response seen, then the toolkit.
    func testFullFlow() throws {
        try requireFreshInstall()
        shot("01 welcome")
        tap("Get started")

        tap("I want to practise ERP."); continueOn("02 brings you")
        continueOn("03 brings you response")
        tap("No, I’m completely new to it."); continueOn("04 ERP familiarity")
        continueOn("05 ERP response")
        tap("No, but I suspect I have OCD."); continueOn("06 diagnosis")
        continueOn("07 diagnosis response")
        tap("Checking"); tap("Harm-related fears"); continueOn("08 themes")
        continueOn("09 themes response")
        tap("Spending time with people I love"); tap("Enjoying the little things"); continueOn("10 values")
        continueOn("11 values response")
        continueOn("12 why")
        continueOn("13 privacy")
        sleep(1)
        shot("14 toolkit")

        // Back keeps the answers: the toolkit returns to privacy, and so on.
        app.buttons["Back"].tap()
        XCTAssertTrue(app.staticTexts.matching(NSPredicate(format: "label CONTAINS[c] 'stays'")).firstMatch.waitForExistence(timeout: 3)
                      || app.switches.firstMatch.exists, "Back from the toolkit should show privacy")
        tap("Continue")

        // New to ERP and suspecting OCD: Guided ERP first, the self-check offered.
        XCTAssertTrue(app.buttons["Guided ERP"].waitForExistence(timeout: 3))
        tap("Go to my space")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8), "the home should open")
        sleep(1)
        shot("15 home")

        // Onboarding never comes back.
        app.terminate()
        app.launch()
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
    }
}
