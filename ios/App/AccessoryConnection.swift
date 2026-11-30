import Foundation
import Combine
import ExternalAccessory
import UIKit
import SubaruBridgeCore

/// Owns one OS-authorized accessory session. The Android SDP UUID is not an
/// Apple protocol name. No protocol or accessory identity is guessed here.
@MainActor final class AccessoryConnection: NSObject, ObservableObject, @preconcurrency StreamDelegate {
    @Published private(set) var status = "Inspect the Subaru data connection to begin."
    @Published private(set) var stage = "idle"
    @Published private(set) var accessories: [AccessorySummary] = []
    @Published private(set) var inspected = false
    @Published private(set) var active = false
    @Published private(set) var pickerBusy = false
    @Published private(set) var snapshot: AccessoryTransportSnapshot?
    var router: StarlinkHTTPServer?
    var event: ((String, [String: JSONValue]) -> Void)?
    var declaredProtocols: [String] {
        (Bundle.main.object(forInfoDictionaryKey: "UISupportedExternalAccessoryProtocols") as? [String] ?? []).filter(AccessoryPolicy.validProtocol)
    }
    var observedProtocolList: String {
        let names = Set(accessories.flatMap(\.protocols).filter(AccessoryPolicy.validProtocol)).sorted()
        return names.isEmpty ? "No accessory protocol names were reported by iOS." : names.joined(separator: "\n")
    }
    private var observers: [NSObjectProtocol] = []
    private var session: EASession?
    private var input: InputStream?
    private var output: OutputStream?
    private var transport: AccessoryTransport?
    private var timer: Timer?
    private var peerID: Int?
    private var generation: UInt64 = 0
    private var openedInput = false, openedOutput = false
    private var started: UInt64 = 0
    private var previousIdlePolicy: Bool?
    private var now: UInt64 { UInt64(max(0, ProcessInfo.processInfo.systemUptime * 1000)) }

    override init() {
        super.init()
        let center = NotificationCenter.default
        for name in [Notification.Name.EAAccessoryDidConnect, .EAAccessoryDidDisconnect] {
            observers.append(center.addObserver(forName: name, object: nil, queue: .main) { [weak self] _ in
                Task { @MainActor in self?.inspect() }
            })
        }
        EAAccessoryManager.shared().registerForLocalNotifications()
    }
    deinit { timer?.invalidate(); for observer in observers { NotificationCenter.default.removeObserver(observer) } }
    private func setStage(_ value: String, _ message: String) {
        let changed = stage != value; stage = value; status = message
        if changed { event?("accessory_stage", metadata()) }
    }
    func metadata() -> [String: JSONValue] {
        var value: [String: JSONValue] = ["stage": .string(stage), "accessoryCount": .integer(Int64(accessories.count)), "configuredProtocols": .integer(Int64(declaredProtocols.count)), "active": .bool(active)]
        if let stats = snapshot {
            value.merge(["mode": .string(stats.mode.rawValue), "receivedBytes": .integer(Int64(clamping: stats.receivedBytes)), "sentBytes": .integer(Int64(clamping: stats.sentBytes)), "slipFrames": .integer(Int64(clamping: stats.slipFrames)), "httpRequests": .integer(Int64(clamping: stats.httpRequests)), "launcherLookups": .integer(Int64(clamping: stats.launcherLookups)), "clockRequests": .integer(Int64(clamping: stats.clockRequests)), "launcherPages": .integer(Int64(clamping: stats.launcherPages)), "checkForms": .integer(Int64(clamping: stats.touchForms)), "queuedBytes": .integer(Int64(stats.queuedBytes)), "lastHTTPStatus": stats.lastHTTPStatus.map { .integer(Int64($0)) } ?? .null]) { _, new in new }
        }
        return value
    }
    func inspect() {
        let connected = EAAccessoryManager.shared().connectedAccessories
        accessories = connected.map { AccessorySummary(id: $0.connectionID, name: $0.name, model: $0.modelNumber, protocols: $0.protocolStrings) }
        inspected = true
        if active {
            if !connected.contains(where: { $0.connectionID == peerID && $0.isConnected }) { stop("The accessory disconnected.") }
        } else if connected.isEmpty {
            setStage("no_accessory", "No app-accessible data accessory reported. This does not establish that the Subaru is incompatible.")
        } else if declaredProtocols.isEmpty {
            setStage("needs_protocol", "Accessory detected. Its real data protocol must be declared in this build before iOS can open a session.")
        } else if connected.contains(where: { !AccessoryPolicy.matchingProtocols(declared: declaredProtocols, advertised: $0.protocolStrings).isEmpty }) {
            setStage("eligible", "An accessory advertises a declared protocol. Choose listen-only or experimental dashboard mode.")
        } else {
            setStage("no_matching_protocol", "No accessory currently advertises a data protocol declared by this app. Check the cable, pairing and protocol list.")
        }
        event?("accessory_inventory", metadata())
    }
    func canOpen(_ accessory: AccessorySummary) -> Bool {
        !active && !AccessoryPolicy.matchingProtocols(declared: declaredProtocols, advertised: accessory.protocols).isEmpty
    }
    func showBluetoothPicker() {
        guard !pickerBusy else { return }; pickerBusy = true
        EAAccessoryManager.shared().showBluetoothAccessoryPicker(withNameFilter: nil) { [weak self] error in
            Task { @MainActor in
                guard let self else { return }; self.pickerBusy = false; self.inspect()
                if let error, !self.active { self.setStage("picker_ended", "Accessory picker ended (code \((error as NSError).code)). USB and ordinary audio pairing remain separate checks.") }
            }
        }
    }
    func connect(_ connectionID: Int, mode: AccessoryTransportMode) {
        guard !active else { return }
        inspect()
        guard let accessory = EAAccessoryManager.shared().connectedAccessories.first(where: { $0.connectionID == connectionID && $0.isConnected }),
              case let .ready(protocolName) = AccessoryPolicy.eligibility(declared: declaredProtocols, advertised: accessory.protocolStrings) else {
            setStage("not_eligible", "The selected accessory or declared protocol is no longer available. Inspect again."); return
        }
        guard mode == .observe || router != nil else { setStage("not_ready", "The dashboard handler could not start. Run the phone self-check and retry."); return }
        guard let opened = EASession(accessory: accessory, forProtocol: protocolName), let read = opened.inputStream, let write = opened.outputStream else {
            setStage("session_refused", "iOS did not open this advertised protocol. Protocol support or accessory authorization needs verification; no app data was sent."); return
        }
        do { transport = try AccessoryTransport(mode: mode, router: router) }
        catch { setStage("engine_failed", "The local connection engine could not start."); return }
        generation &+= 1; let expected = generation
        session = opened; input = read; output = write; peerID = connectionID
        openedInput = false; openedOutput = false; active = true; started = now; snapshot = transport?.snapshot
        previousIdlePolicy = UIApplication.shared.isIdleTimerDisabled; UIApplication.shared.isIdleTimerDisabled = true
        setStage("opening", "Opening the accessory streams. Keep SubaruBridge in the foreground for this test.")
        read.delegate = self; write.delegate = self
        read.schedule(in: .main, forMode: .common); write.schedule(in: .main, forMode: .common)
        read.open(); write.open()
        let pulse = Timer(timeInterval: 0.2, repeats: true) { [weak self] _ in Task { @MainActor in self?.tick(expected) } }
        timer = pulse; RunLoop.main.add(pulse, forMode: .common)
    }
    func stream(_ aStream: Stream, handle eventCode: Stream.Event) {
        guard active, aStream === input || aStream === output else { return }
        if eventCode.contains(.errorOccurred) { fail(aStream); return }
        if eventCode.contains(.endEncountered) { stop("The accessory ended its data stream."); return }
        if eventCode.contains(.openCompleted) { if aStream === input { openedInput = true }; if aStream === output { openedOutput = true } }
        if eventCode.contains(.hasBytesAvailable) { readAvailable() }
        if eventCode.contains(.hasSpaceAvailable) { flush() }
        updateSnapshot()
    }
    private func readAvailable() {
        guard active, let input, let transport else { return }
        var buffer = [UInt8](repeating: 0, count: 8192)
        for _ in 0..<16 {
            guard input.hasBytesAvailable else { break }
            let size = buffer.count, count = input.read(&buffer, maxLength: size)
            if count < 0 { fail(input); return }; if count == 0 { stop("The accessory ended its data stream."); return }
            do { try transport.receive(Data(buffer.prefix(count)), at: now) }
            catch { stop("The accessory data exceeded the supported STARLINK stream limits.", failed: true); return }
        }
        flush()
    }
    private func flush() {
        guard active, openedOutput, let output, let transport else { return }
        do {
            try transport.flush { bytes in
                guard output.hasSpaceAvailable else { return 0 }
                return bytes.withUnsafeBytes { raw in
                    guard let base = raw.bindMemory(to: UInt8.self).baseAddress else { return 0 }
                    return output.write(base, maxLength: bytes.count)
                }
            }
        } catch { fail(output) }
    }
    private func tick(_ expected: UInt64) {
        guard active, generation == expected else { return }
        if (!openedInput || !openedOutput) && now - started >= 30_000 { stop("Accessory streams did not open within 30 seconds.", failed: true); return }
        if input?.hasBytesAvailable == true { readAvailable() }
        guard active else { return }
        do { try transport?.tick(at: now) } catch { stop("The local STARLINK transport stopped.", failed: true); return }
        flush(); updateSnapshot()
    }
    private func updateSnapshot() {
        guard active, let transport else { return }; snapshot = transport.snapshot
        guard openedInput && openedOutput, let stats = snapshot else { return }
        if stats.mode == .observe { setStage("observing", "Listen-only session open. Received \(stats.receivedBytes) bytes; no app bytes are sent.") }
        else if stats.httpRequests > 0 { setStage("http_received", "Received \(stats.httpRequests) local HTTP requests. Verify the actual Subaru display and touch separately.") }
        else if stats.receivedBytes > 0 { setStage("traffic_received", "Accessory bytes received. Waiting for a supported STARLINK HTTP request.") }
        else { setStage("waiting_for_car", "Streams open. Waiting for the car to initiate its data connection; no display result is established yet.") }
    }
    private func fail(_ stream: Stream) { stop("Accessory stream failed (code \((stream.streamError as NSError?)?.code ?? -1)).", failed: true) }
    func stop(_ message: String = "Direct accessory session stopped.", failed: Bool = false) {
        generation &+= 1; timer?.invalidate(); timer = nil
        for stream in [input as Stream?, output as Stream?].compactMap({ $0 }) { stream.delegate = nil; stream.close(); stream.remove(from: .main, forMode: .common) }
        transport?.close(); snapshot = transport?.snapshot ?? snapshot
        transport = nil; input = nil; output = nil; session = nil; peerID = nil; active = false
        openedInput = false; openedOutput = false
        if let previousIdlePolicy { UIApplication.shared.isIdleTimerDisabled = previousIdlePolicy }; previousIdlePolicy = nil
        setStage(failed ? "failed" : "stopped", message)
    }
}
