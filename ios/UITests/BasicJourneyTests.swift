import XCTest

@MainActor final class BasicJourneyTests: XCTestCase {
    override func tearDownWithError() throws {
        #if targetEnvironment(simulator)
        if (testRun?.failureCount ?? 0) > 0 {
            let app=XCUIApplication()
            let tree=XCTAttachment(string:app.debugDescription);tree.name="Failed screen hierarchy";tree.lifetime = .keepAlways;add(tree)
            let capture=XCTAttachment(screenshot:app.screenshot());capture.name="Failed screen";capture.lifetime = .keepAlways;add(capture)
        }
        #endif
    }
    private func reveal(_ field: XCUIElement, app: XCUIApplication) {
        for _ in 0..<5 { if field.isHittable { return }; app.swipeUp() }
        XCTAssertTrue(field.isHittable)
    }
    private func dismissKeyboard(_ app: XCUIApplication) {
        if app.buttons["Done"].exists { app.buttons["Done"].tap() } else { app.swipeDown() }
    }
    private func openCalls(_ app: XCUIApplication) {
        let link=app.buttons["app-calls"]
        for _ in 0..<5 { if link.isHittable { break }; app.swipeDown() }
        link.tap()
    }
    func testCompanionSetupStartsPrivateAndRequiresSharing() throws {
        continueAfterFailure=false
        let app=XCUIApplication();app.launch()
        XCTAssertTrue(app.staticTexts["unified-home"].waitForExistence(timeout:20))
        let link=app.buttons["workspace-pixel-relay"]
        for _ in 0..<4 {if link.isHittable{break};app.swipeUp()}
        XCTAssertTrue(link.waitForExistence(timeout:5));link.tap()
        XCTAssertTrue(app.switches["companion-sharing"].waitForExistence(timeout:5))
        XCTAssertEqual(app.switches["companion-sharing"].value as? String,"0")
        XCTAssertEqual(app.staticTexts["pixel-relay-reads"].label,"Snapshots read: 0")
        let plan=app.buttons["companion-plan-route"]
        if !plan.isHittable{app.swipeUp()}
        XCTAssertTrue(plan.waitForExistence(timeout:5));XCTAssertFalse(plan.isEnabled)
        XCTAssertTrue(app.staticTexts["pixel-relay-status"].exists)
        let capture=XCTAttachment(screenshot:app.screenshot());capture.name="iPhone companion setup";capture.lifetime = .keepAlways;add(capture)
    }
    func testDirectSubaruAvailabilityAndProtocolGate() throws {
        continueAfterFailure = false
        let app = XCUIApplication(); app.launch()
        XCTAssertTrue(app.staticTexts["unified-home"].waitForExistence(timeout:20))
        let direct = app.buttons["workspace-direct-subaru"]; reveal(direct,app:app); direct.tap()
        XCTAssertTrue(app.staticTexts["direct-status"].waitForExistence(timeout:5))
        let inspect = app.buttons["direct-inspect"]; inspect.tap()
        XCTAssertFalse(app.staticTexts["direct-status"].label.contains("display verified"))
        reveal(app.staticTexts["direct-protocol-help"],app:app)
        reveal(app.staticTexts["direct-empty"],app:app)
        let disconnect = app.buttons["direct-disconnect"]; reveal(disconnect,app:app); XCTAssertFalse(disconnect.isEnabled)
        let capture = XCTAttachment(screenshot:app.screenshot()); capture.name = "Direct Subaru availability"; capture.lifetime = .keepAlways; add(capture)
    }
    func testAppCardsAndUnavailableActions() throws {
        continueAfterFailure = false
        let app = XCUIApplication(); app.launch()
        XCTAssertTrue(app.staticTexts["unified-home"].waitForExistence(timeout: 20))
        for id in ["music", "navigation", "calls", "messages", "notifications"] {
            let link = app.buttons["app-" + id]
            if !link.isHittable { app.swipeUp() }
            XCTAssertTrue(link.waitForExistence(timeout: 5)); link.tap()
            if id == "music" {
                XCTAssertTrue(app.buttons["Choose library music"].waitForExistence(timeout: 5))
                for title in ["Previous", "Play", "Next"] { XCTAssertFalse(app.buttons[title].isEnabled) }
            }
            if id == "navigation" { XCTAssertFalse(app.buttons["Open directions on iPhone"].isEnabled) }
            if id == "calls" { XCTAssertFalse(app.buttons["Open iPhone calling prompt"].isEnabled) }
            if id == "messages" { XCTAssertFalse(app.buttons["Compose message"].isEnabled) }
            if id == "notifications" {
                XCTAssertTrue(app.staticTexts["notification-status"].waitForExistence(timeout: 5))
                XCTAssertFalse(app.buttons["local-notification-test"].isEnabled)
            }
            app.navigationBars.buttons.element(boundBy: 0).tap()
        }
        XCTAssertTrue(app.tabBars.buttons["Tools"].exists)
        app.tabBars.buttons["Tools"].tap()
        reveal(app.buttons["Inspect connected accessories"], app: app)
    }
    func testFavoriteValidationAndKeyboardDismissal() throws {
        continueAfterFailure=false
        let app=XCUIApplication();app.launch()
        let number=app.textFields["favorite-number"];reveal(number,app:app);number.tap();number.typeText("2");dismissKeyboard(app)
        openCalls(app);XCTAssertFalse(app.buttons["Open iPhone calling prompt"].isEnabled)
        app.navigationBars.buttons.element(boundBy:0).tap()
        reveal(number,app:app);number.tap();number.typeText(XCUIKeyboardKey.delete.rawValue+"2025550100");dismissKeyboard(app)
        openCalls(app);XCTAssertTrue(app.buttons["Open iPhone calling prompt"].isEnabled)
        app.navigationBars.buttons.element(boundBy:0).tap()
        reveal(number,app:app);number.tap();number.typeText(String(repeating:XCUIKeyboardKey.delete.rawValue,count:10));dismissKeyboard(app)
    }
    func testPixelRelaySetupExplainsAudioAndVerification() throws {
        continueAfterFailure=false
        let app=XCUIApplication();app.launch()
        let setup=app.buttons["workspace-pixel-relay"];XCTAssertTrue(setup.waitForExistence(timeout:20));reveal(setup,app:app);setup.tap()
        XCTAssertTrue(app.staticTexts["pixel-relay-status"].waitForExistence(timeout:5))
        let media=app.staticTexts["companion-media-explanation"];reveal(media,app:app)
        XCTAssertTrue(media.label.contains("Taurus"));XCTAssertTrue(media.label.contains("Media Service"))
        let audio=app.staticTexts["companion-audio-explanation"];reveal(audio,app:app)
        XCTAssertTrue(audio.label.contains("normal Subaru Bluetooth pairing"));XCTAssertTrue(audio.label.contains("alongside Pixel STARLINK"))
        app.navigationBars.buttons.element(boundBy:0).tap()
        XCTAssertTrue(app.buttons["workspace-garage"].exists)
    }
    func testNotificationPermissionDenial() throws {
        continueAfterFailure=false
        let app=XCUIApplication();app.launch();reveal(app.buttons["app-notifications"], app:app);app.buttons["app-notifications"].tap()
        let permission=app.buttons["notification-permission"];XCTAssertTrue(permission.waitForExistence(timeout:5));permission.tap()
        let alert=XCUIApplication(bundleIdentifier:"com.apple.springboard").alerts.firstMatch
        XCTAssertTrue(alert.waitForExistence(timeout:8))
        let deny=alert.buttons.matching(NSPredicate(format:"label MATCHES[c] %@","Don['’]t Allow")).firstMatch
        XCTAssertTrue(deny.exists);deny.tap()
        let status=app.staticTexts["notification-status"]
        XCTAssertTrue(status.waitForExistence(timeout:5))
        XCTAssertTrue(status.label.contains("Off — change this in iPhone Settings"))
        XCTAssertTrue(app.buttons["Open iPhone Settings"].exists)
        XCTAssertFalse(app.buttons["local-notification-test"].isEnabled)
    }
    func testToolsLocalJourneyAndExport() throws {
        continueAfterFailure=false
        let app=XCUIApplication();app.launch();app.tabBars.buttons["Tools"].tap()
        for stage in 1...4 {
            let tile=app.buttons["tool-\(stage)"]
            XCTAssertTrue(tile.waitForExistence(timeout:5));reveal(tile, app:app);tile.tap()
            switch stage {
            case 1: XCTAssertTrue(app.staticTexts["A clear beginning."].exists)
            case 2:
                for _ in 0..<3 { app.buttons["Record local touch"].tap() }
                XCTAssertTrue(app.staticTexts["3"].exists)
            case 3: app.buttons["Read this iPhone"].tap()
            default:
                XCTAssertTrue(app.staticTexts["Local check progress"].exists)
                app.buttons["Save local result"].tap()
                XCTAssertTrue(app.staticTexts["Local checks complete"].waitForExistence(timeout:5))
                XCTAssertTrue(app.buttons["Share this local test result"].exists)
            }
            app.navigationBars.buttons.element(boundBy:0).tap()
        }
    }
    private func fill(_ key: String, _ value: String, app: XCUIApplication) {
        let field = app.textFields["garage-field-" + key]; reveal(field, app: app); field.tap()
        let old = (field.value as? String).flatMap { $0 == field.placeholderValue ? nil : $0 } ?? ""
        field.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: old.count) + value); dismissKeyboard(app)
    }
    private func screenshot(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIApplication().screenshot()); attachment.name = name; attachment.lifetime = .keepAlways; add(attachment)
    }
    private func setSwitch(_ toggle: XCUIElement, on: Bool, app: XCUIApplication) {
        reveal(toggle, app:app)
        let expected = on ? "1" : "0"
        if toggle.value as? String != expected {
            print("Switch before: " + toggle.debugDescription)
            let control = toggle.switches.firstMatch
            // Some SDKs expose both the row and the small native control as
            // Switches. Hit the control's center, avoiding its padded edge.
            if control.exists && control.frame.width < 120 { control.tap() }
            else { toggle.coordinate(withNormalizedOffset:CGVector(dx:0.875,dy:0.5)).tap() }
        }
        let changed = XCTWaiter.wait(for:[XCTNSPredicateExpectation(predicate:NSPredicate(format:"value == %@",expected),object:toggle)],timeout:3) == .completed
        if !changed { screenshot("switch-failure-" + toggle.identifier); print("Switch after: " + toggle.debugDescription) }
        XCTAssertTrue(changed)
    }
    func testGarageSavingHistoryAndRelaunch() throws {
        continueAfterFailure = false
        let app = XCUIApplication(); app.launchArguments = ["--garage-ui-test", "--garage-reset", "-AppleLocale", "en_US"]; app.launch()
        XCTAssertTrue(app.staticTexts["unified-home"].waitForExistence(timeout:20)); screenshot("unified-home")
        app.tabBars.buttons["Garage"].tap(); XCTAssertTrue(app.buttons["garage-add-vehicle"].waitForExistence(timeout:10)); app.buttons["garage-add-vehicle"].tap()
        XCTAssertTrue(app.buttons["garage-save"].waitForExistence(timeout:5)); app.buttons["garage-save"].tap()
        XCTAssertTrue(app.buttons["garage-log-odometer"].waitForExistence(timeout:10)); app.buttons["garage-log-odometer"].tap()
        fill("distance", "81000", app:app); app.buttons["garage-save"].tap()
        XCTAssertTrue(app.buttons["garage-log-service"].waitForExistence(timeout:10)); screenshot("unified-garage")
        app.buttons["garage-log-service"].tap(); app.buttons["garage-choose-items"].tap()
        let oil = app.switches["garage-item-engine-oil"]; XCTAssertTrue(oil.waitForExistence(timeout:5)); setSwitch(oil,on:true,app:app)
        setSwitch(app.switches["garage-item-oil-filter"],on:true,app:app); app.navigationBars.buttons.element(boundBy:0).tap()
        setSwitch(app.switches["garage-toggle-dateKnown"],on:false,app:app); fill("low", "70000", app:app)
        setSwitch(app.switches["garage-toggle-range"],on:true,app:app)
        XCTAssertTrue(app.textFields["garage-field-high"].waitForExistence(timeout:5)); fill("high", "74000", app:app)
        app.buttons["garage-save"].tap()
        XCTAssertTrue(XCTWaiter.wait(for:[XCTNSPredicateExpectation(predicate:NSPredicate(format:"hittable == true"),object:app.buttons["garage-log-service"])],timeout:10) == .completed)
        app.segmentedControls["garage-sections"].buttons["Maintenance"].tap(); screenshot("unified-maintenance")
        app.segmentedControls["garage-sections"].buttons["History"].tap(); XCTAssertTrue(app.buttons.containing(.staticText, identifier:"Oil service, Oil filter service").firstMatch.waitForExistence(timeout:5))
        app.terminate(); app.launchArguments = ["--garage-ui-test", "-AppleLocale", "en_US"]; app.launch(); app.tabBars.buttons["Garage"].tap()
        XCTAssertTrue(app.buttons["garage-log-odometer"].waitForExistence(timeout:10))
        XCTAssertTrue(app.staticTexts["garage-current-mileage"].label.contains("81,000"))
        app.segmentedControls["garage-sections"].buttons["More"].tap(); app.buttons["garage-export"].tap()
        // Files can restore On My iPhone, where the leading button is Browse.
        // Newer Files versions label export Save and hide the filename field.
        let exportAction=app.buttons.matching(NSPredicate(format:"label IN %@", ["Save","Move"])).firstMatch
        XCTAssertTrue(exportAction.waitForExistence(timeout:15))
        if app.textFields.count > 0 {
            XCTAssertTrue(app.textFields.matching(NSPredicate(format:"value == %@", "SubaruBridge-Garage")).firstMatch.exists)
        }
        screenshot("garage-export-picker")
        let cancelExport=app.buttons["Cancel"].firstMatch
        if !cancelExport.exists { let browse=app.buttons["Browse"].firstMatch;XCTAssertTrue(browse.waitForExistence(timeout:5));browse.tap() }
        XCTAssertTrue(cancelExport.waitForExistence(timeout:5))
        cancelExport.tap();XCTAssertTrue(app.buttons["garage-export"].waitForExistence(timeout:5))
    }
    func testRecorderAndJavaScriptFreeDashboard() throws {
        continueAfterFailure = false
        let app = XCUIApplication(); app.launch(); XCTAssertTrue(app.staticTexts["unified-home"].waitForExistence(timeout:20))
        app.buttons["workspace-recorder"].tap(); app.buttons["recorder-start"].tap()
        XCTAssertTrue(app.buttons["recorder-stop"].isEnabled); app.buttons["Run phone self-check"].tap()
        let checks = app.staticTexts["phone-self-check-result"]; XCTAssertTrue(checks.label.contains("Maintenance engine: passed")); screenshot("unified-recorder")
        app.buttons["recorder-stop"].tap(); XCTAssertTrue(app.buttons["recorder-start"].isEnabled)
        app.tabBars.buttons["Dashboard"].tap()
        let check = app.webViews.links["Check"]; XCTAssertTrue(check.waitForExistence(timeout:15)); screenshot("unified-dashboard")
        check.tap(); let touch = app.webViews.links.matching(NSPredicate(format:"label CONTAINS[c] %@", "touch")).firstMatch
        XCTAssertTrue(touch.waitForExistence(timeout:15)); touch.tap()
        let send = app.webViews.buttons["Send touch to iPhone"]; XCTAssertTrue(send.waitForExistence(timeout:5)); send.tap()
        XCTAssertTrue(app.webViews.staticTexts.matching(NSPredicate(format:"label CONTAINS %@", "1")).firstMatch.exists)
        let appearance = app.webViews.links["Appearance"]; appearance.tap()
        let daylight = app.webViews.buttons["Daylight"]; XCTAssertTrue(daylight.waitForExistence(timeout:5)); daylight.tap()
        XCTAssertTrue(app.webViews.staticTexts["Saved on your iPhone."].waitForExistence(timeout:5))
    }
}
