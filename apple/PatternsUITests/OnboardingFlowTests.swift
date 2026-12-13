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
        app.launchArguments = ["-AppleLanguages", "(en)", "-AppleLocale", "en_US", "-flutter.appLockEnabled", "<false/>",
                               // The simulator can't make payments; show the Pro step anyway.
                               "-forceOnboardingPaywall"]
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
            for _ in 0..<10 where !button.isHittable { app.swipeUp() }
        }
        XCTAssertTrue(button.exists, "no button \(label)", file: file, line: line)
        button.tap()
    }

    /// A button whose label starts with `prefix` (rows that also carry a subtitle).
    private func tapStarting(_ prefix: String, file: StaticString = #filePath, line: UInt = #line) {
        let button = app.buttons.matching(NSPredicate(format: "label BEGINSWITH %@", prefix)).firstMatch
        for _ in 0..<5 where !(button.exists && button.isHittable) { app.swipeUp(velocity: .slow) }
        XCTAssertTrue(button.waitForExistence(timeout: 5), "no button starting \(prefix)", file: file, line: line)
        button.tap()
    }

    private func text(_ label: String) -> XCUIElement {
        app.staticTexts.matching(NSPredicate(format: "label == %@", label)).firstMatch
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
        // The Pro step: the same for everyone, with Not now as easy as buying.
        XCTAssertTrue(app.buttons["Not now"].waitForExistence(timeout: 5), "the Pro step should follow privacy")
        sleep(2)
        shot("13b pro step")
        app.swipeUp()
        sleep(1)
        shot("13c pro step lower")
        tap("Not now")
        sleep(1)
        shot("14 toolkit")

        // Back keeps the answers: the toolkit returns to the Pro step, and so on.
        app.buttons["Back"].tap()
        XCTAssertTrue(app.buttons["Not now"].waitForExistence(timeout: 3), "Back from the toolkit should show the Pro step")
        tap("Not now")

        // New to ERP and suspecting OCD: Guided ERP first, the self-check offered.
        XCTAssertTrue(app.buttons["Guided ERP"].waitForExistence(timeout: 3))
        tap("Go to my space")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8), "the home should open")
        sleep(1)
        shot("15 home")
        // New to ERP: Today suggests Guided ERP, from the answers.
        XCTAssertTrue(text("Guided ERP").waitForExistence(timeout: 3), "Today should suggest Guided ERP")

        // Settings › Your preferences shows, edits and resets the answers.
        app.buttons["Settings"].firstMatch.tap()
        tapStarting("Your preferences")
        XCTAssertTrue(text("No, but I suspect I have OCD.").waitForExistence(timeout: 3))
        sleep(1)
        shot("16 your preferences")
        tapStarting("Have you been diagnosed with OCD?")
        tap("Yes, professionally diagnosed.")
        sleep(1)
        shot("17 edit preference")
        tap("Done")
        XCTAssertTrue(text("Yes, professionally diagnosed.").waitForExistence(timeout: 3), "the edited answer should show")
        tapStarting("Reset personalisation")
        let confirm = app.buttons.matching(NSPredicate(format: "label == 'Reset'")).firstMatch
        XCTAssertTrue(confirm.waitForExistence(timeout: 3))
        confirm.tap()
        XCTAssertTrue(text("Not answered").waitForExistence(timeout: 3), "reset should clear the answers")
        sleep(2)
        shot("18 after reset")

        // Onboarding never comes back.
        app.terminate()
        app.launch()
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
    }

    /// Immediate access, then "Make Patterns yours" from Today.
    func testImmediateAccessThenPersonalise() throws {
        try requireFreshInstall()
        tap("Need immediate access to tools?")
        sleep(1)
        shot("21 immediate access")
        tapStarting("I'm just exploring")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
        XCTAssertTrue(text("Make Patterns yours").waitForExistence(timeout: 3), "Today should invite personalisation")
        sleep(1)
        shot("22 today with invite")

        tap("Personalise my experience")
        tap("I want to manage my compulsions."); continueOn("23 personalise question")
        continueOn("24 personalise response")
        tap("I’m not sure."); tap("Continue")
        tap("Continue")
        tap("Skip")
        tap("Skip")
        tap("I’d rather skip this"); tap("Continue")
        sleep(1)
        shot("25 last response")
        tap("Continue")

        // Back on Today: the invite is gone and the suggestion follows the answers.
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 5))
        XCTAssertTrue(text("Compulsion Delay").waitForExistence(timeout: 3), "Today should suggest Compulsion Delay")
        XCTAssertFalse(text("Make Patterns yours").exists)
        sleep(1)
        shot("26 today personalised")
    }

    /// Light mode and the largest accessibility text: the pages stay readable.
    func testLightLargeText() throws {
        app.launchArguments += ["-flutter.appearance", "light",
                                "-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL"]
        try requireFreshInstall()
        shot("31 welcome large")
        tap("Get started")
        sleep(1)
        shot("32 question large")
        tap("I want to practise ERP."); tap("Continue")
        sleep(1)
        shot("33 response large")
        app.swipeUp()
        shot("34 response preview large")
        tap("Skip the questions")
        continueOn("35 why large")
        sleep(1)
        shot("36 privacy large")
        tap("Continue")
        sleep(1)
        shot("36b pro step large")
        tap("Not now")
        sleep(1)
        shot("37 toolkit large")
    }

    /// Skipping the questions, then Settings › Show the welcome screens, must
    /// offer the questions again (it once resumed past them).
    func testShowWelcomeAfterSkipAsksTheQuestionsAgain() throws {
        try requireFreshInstall()
        tap("Get started")
        tap("Skip the questions")
        tap("Continue")
        tap("Continue")
        tap("Not now")
        tap("Go to my space")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
        tap("Settings")
        tapStarting("Show the welcome screens")
        sleep(1)
        app.terminate()
        app.launch()
        tap("Get started")
        XCTAssertTrue(app.buttons["I want to practise ERP."].waitForExistence(timeout: 5),
                      "the first question should follow the welcome")
        shot("first question after Show welcome")
    }

    /// Settings › Tester (TestFlight, Xcode and Debug builds) shows the Pro
    /// step once more even though Pro is unlocked.
    func testTesterShowsProStepWhenProOwned() throws {
        app.launchArguments = app.launchArguments.filter { $0 != "-forceOnboardingPaywall" }
            + ["-flutter.proUnlocked", "<true/>"]
        try requireFreshInstall()
        tap("Get started")
        tap("Skip the questions")
        tap("Continue")
        tap("Continue")
        // Pro owned: straight to the toolkit.
        XCTAssertFalse(app.buttons["Not now"].waitForExistence(timeout: 2))
        tap("Go to my space")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
        tap("Settings")
        tapStarting("Show onboarding with the Pro step")
        sleep(1)
        shot("tester section")
        app.terminate()
        app.launch()
        tap("Get started")
        tap("Skip the questions")
        tap("Continue")
        tap("Continue")
        XCTAssertTrue(app.buttons["Not now"].waitForExistence(timeout: 5), "the Pro step should show")
        shot("pro step while owned")
        tap("Not now")
        tap("Go to my space")
        // One time only: a later Show welcome skips the step again.
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
        tap("Settings")
        tapStarting("Show the welcome screens")
        sleep(1)
        app.terminate()
        app.launch()
        tap("Get started")
        tap("Skip the questions")
        tap("Continue")
        tap("Continue")
        XCTAssertTrue(app.buttons["Go to my space"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.buttons["Not now"].exists)
    }

    /// With sharing turned on at the privacy step, the queue is read after
    /// this test (see `scripts`): nothing from before consent, step numbers only.
    /// The endpoint goes nowhere, so events stay queued on the device.
    func testAnalyticsAfterConsent() throws {
        app.launchEnvironment["PATTERNS_ANALYTICS_DEV_ENDPOINT"] = "http://127.0.0.1:9"
        try requireFreshInstall()
        tap("Get started")
        tap("I want to practise ERP."); tap("Continue")
        tap("Skip the questions")
        tap("Continue")
        let share = app.switches.firstMatch
        XCTAssertTrue(share.waitForExistence(timeout: 5))
        share.tap()
        tap("Continue")
        tap("Not now")
        tap("Go to my space")
        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
        sleep(2)
        app.terminate()
    }

    /// A paced tour for a screen recording: the whole onboarding, then every
    /// tab, a Pro tool's paywall and Your preferences. Runs only when asked
    /// (`TEST_RUNNER_PATTERNS_TOUR=1`), so normal runs stay quick.
    func testTour() throws {
        guard ProcessInfo.processInfo.environment["PATTERNS_TOUR"] == "1" else {
            throw XCTSkip("Recording tour; set TEST_RUNNER_PATTERNS_TOUR=1")
        }
        executionTimeAllowance = 900
        func look(_ seconds: UInt32 = 2) { sleep(seconds) }
        func next() { look(); tap("Continue") }
        try requireFreshInstall()
        look(3)
        tap("Get started")

        look(); tap("I want to practise ERP."); next()
        look(3); next()                                   // response with the Guided ERP example
        look(); tap("No, I’m completely new to it."); next()
        look(3); next()
        look(); tap("No, but I suspect I have OCD."); next()
        look(3); next()
        look(); tap("Checking"); tap("Harm-related fears"); next()
        look(3); next()
        look(); tap("Spending time with people I love"); tap("Enjoying the little things"); next()
        look(3); next()
        look(4); next()                                   // founder note
        look(3); app.swipeUp(); look(2); next()           // privacy
        look(3); app.swipeUp(); look(2); app.swipeDown()  // Pro step
        look(); tap("Not now")
        look(4)
        tap("Go to my space")

        XCTAssertTrue(app.tabBars.firstMatch.waitForExistence(timeout: 8))
        look(4)
        app.swipeUp(); look(2); app.swipeDown(); look()
        for tab in ["Journal", "Track", "Practice"] {
            app.tabBars.buttons[tab].tap()
            look(3)
        }
        app.swipeUp(); look(2); app.swipeDown(); look()
        tapStarting("Exposure Hierarchy")                 // a Pro tool: the paywall
        look(4)
        app.swipeUp(); look(2)
        if app.buttons["Close"].exists { app.buttons["Close"].tap() } else { app.swipeDown(velocity: .fast) }
        look()
        app.tabBars.buttons["Insights"].tap()
        look(3)
        app.tabBars.buttons["Today"].tap()
        look()
        app.buttons["Settings"].firstMatch.tap()
        look(3)
        tapStarting("Your preferences")
        look(4)
        app.navigationBars.buttons.element(boundBy: 0).tap()
        look(2)
    }

    /// Today's suggestion card and a Pro tool's paywall, in the appearance
    /// from TEST_RUNNER_PATTERNS_LOOK (light or dark), on an app already past
    /// onboarding. For design review; skipped otherwise.
    func testLookTodayAndPaywall() throws {
        guard let look = ProcessInfo.processInfo.environment["PATTERNS_LOOK"] else {
            throw XCTSkip("Design review shots; set TEST_RUNNER_PATTERNS_LOOK=light or dark")
        }
        app.launchArguments += ["-flutter.appearance", look, "-flutter.mobileSelectedTab", "home"]
        app.launch()
        guard app.tabBars.firstMatch.waitForExistence(timeout: 8) else { throw XCTSkip("Not past onboarding") }
        sleep(2)
        shot("look \(look) today")
        app.tabBars.buttons["Practice"].tap()
        sleep(1)
        tapStarting("Exposure Hierarchy")
        sleep(3)
        shot("look \(look) paywall")
    }
}
