import XCTest
@testable import SubaruBridgeCore

/// Original synthetic packets shaped like the observed Android startup, never
/// captured bytes, private form values or an asserted iPhone hardware result.
final class AccessoryTransportTests: XCTestCase {
    static func be(_ value: UInt32, _ size: Int) -> [UInt8] { (0..<size).reversed().map { UInt8(truncatingIfNeeded: value >> ($0 * 8)) } }
    static func number(_ bytes: [UInt8], _ at: Int) -> UInt32 { bytes[at..<(at+4)].reduce(0) { $0 << 8 | UInt32($1) } }
    static func checksum(_ bytes: [UInt8]) -> UInt16 {
        var sum: UInt32 = 0
        for index in stride(from: 0, to: bytes.count, by: 2) { sum += UInt32(bytes[index]) << 8 | (index+1 < bytes.count ? UInt32(bytes[index+1]) : 0) }
        while sum >> 16 != 0 { sum = (sum & 65535) + (sum >> 16) }; return ~UInt16(sum)
    }
    static func packet(_ sequence: UInt32, _ ack: UInt32, _ flags: UInt8, _ payload: [UInt8] = [], window: UInt16 = 8192) -> Data {
        let addresses: [UInt8] = [192,168,0,1,192,168,1,1]
        var tcp: [UInt8] = [0x99,0xe8,0,80]
        tcp += be(sequence,4)
        tcp += be(ack,4)
        tcp += [0x50,flags]
        tcp += be(UInt32(window),2)
        tcp += [0,0,0,0]
        tcp += payload
        let tcpSum = checksum(addresses + [0,6] + be(UInt32(tcp.count),2) + tcp); tcp[16] = UInt8(tcpSum >> 8); tcp[17] = UInt8(tcpSum & 255)
        var ip: [UInt8] = [0x45,0] + be(UInt32(20+tcp.count),2) + [0,0,0,0,64,6,0,0] + addresses
        let ipSum = checksum(ip); ip[10] = UInt8(ipSum >> 8); ip[11] = UInt8(ipSum & 255)
        return Data(SlipDecoder.encode(ip + tcp))
    }
    private final class Browser {
        let transport: AccessoryTransport
        var client: UInt32 = 101, server: UInt32 = 0, now: UInt64 = 1
        init(_ router: StarlinkHTTPServer) throws {
            transport = try AccessoryTransport(mode: .starlink, router: router, source: "factory-fixture")
            let syn = AccessoryTransportTests.packet(100,0,2)
            // Even the initial SYN may be split across accessory reads.
            for byte in syn { try transport.receive(Data([byte]), at: 0) }
            let queued = transport.snapshot.queuedBytes
            XCTAssertGreaterThan(queued,0); XCTAssertEqual(try transport.flush { _ in 0 },0)
            XCTAssertEqual(transport.snapshot.queuedBytes,queued,"Backpressure lost the SYN reply")
            let packets = try drain(); let response = try XCTUnwrap(packets.first)
            XCTAssertEqual(response[33],0x12); server = AccessoryTransportTests.number(response,24) &+ 1
            try transport.receive(AccessoryTransportTests.packet(client,server,16), at: now); now += 1
        }
        deinit { transport.close() }
        func drain() throws -> [[UInt8]] {
            var bytes = Data(), calls = 0
            while transport.snapshot.queuedBytes > 0 {
                calls += 1; guard calls < 10000 else { throw AccessoryTransportError.streamWrite }
                try transport.flush { chunk in let count = min(7,chunk.count); bytes.append(chunk.prefix(count)); return count }
            }
            var decoder = SlipDecoder(); return decoder.feed([UInt8](bytes))
        }
        func request(_ method: String, _ target: String, _ body: String = "", closedWindow: Bool = false) throws -> Data {
            let raw = Array("\(method) \(target) HTTP/1.1\r\nHost: 192.168.1.1\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: \(body.utf8.count)\r\n\r\n\(body)".utf8)
            try transport.receive(AccessoryTransportTests.packet(client,server,24,raw,window: closedWindow ? 0 : 8192), at: now); now += 1; client += UInt32(raw.count)
            var packets = try drain(), response = Data(), turns = 0
            if closedWindow {
                XCTAssertTrue(packets.allSatisfy { $0.count == 20 + Int($0[32] >> 4)*4 },"Response ignored the closed receive window")
                now += 400; try transport.tick(at: now); now += 1; packets += try drain()
                XCTAssertFalse(packets.isEmpty,"No reopening probe was generated")
            }
            while !packets.isEmpty {
                turns += 1; guard turns < 1024 else { throw AccessoryTransportError.requestLimit }
                let packet = packets.removeFirst(), offset = 20 + Int(packet[32] >> 4)*4
                XCTAssertEqual(Array(packet[16..<20]),[192,168,0,1],"Response used bench rather than factory addressing")
                guard packet.count > offset else { continue }
                XCTAssertEqual(AccessoryTransportTests.number(packet,24),server,"Response bytes were repeated or reordered")
                let content = packet[offset...]; response.append(contentsOf: content); server += UInt32(content.count)
                try transport.receive(AccessoryTransportTests.packet(client,server,16), at: now); now += 1; packets += try drain()
            }
            XCTAssertTrue(response.starts(with: Data("HTTP/1.1 200".utf8)))
            return response
        }
    }
    private func router() throws -> StarlinkHTTPServer {
        try StarlinkHTTPServer(phone: { StarlinkPhoneSnapshot(batteryPercent: 75,wallTimeMs: 1795777200000,uptimeMs: 5000) })
    }
    func testObservedStartupThroughOriginalRustAndSwiftAdapter() throws {
        let router = try router(); var sources: [String] = []
        router.observed = { source,_,_,_,_ in sources.append(source) }
        let browser = try Browser(router)
        let lookup = try browser.request("GET","http://192.168.1.1/kvs/launcher_url_vehicle/")
        XCTAssertTrue(String(decoding: lookup,as: UTF8.self).contains("http://192.168.1.1" + StarlinkHTTPServer.entry))
        _ = try browser.request("GET","http://192.168.1.1/timestamp/")
        let page = try browser.request("POST","http://192.168.1.1" + StarlinkHTTPServer.entry,"pvr=synthetic&pid=fixture",closedWindow: true)
        let html = String(decoding: page,as: UTF8.self)
        XCTAssertTrue(html.contains("id=\"phone-clock\"")); XCTAssertTrue(html.contains("10;url=/subarubridge-diag/dashboard"))
        _ = try browser.request("GET","/subarubridge-diag/basic?run=accessory_fixture&screen=2")
        let touch = try browser.request("POST","/subarubridge-diag/basic","run=accessory_fixture&seq=2&screen=2&action=touch&ok=1",closedWindow: true)
        let touchHTML = String(decoding: touch,as: UTF8.self)
        XCTAssertTrue(touchHTML.contains("Touches received: 1")); XCTAssertFalse(touchHTML.contains("http-equiv=\"refresh\""))
        let stats = browser.transport.snapshot
        XCTAssertEqual(stats.launcherLookups,1); XCTAssertEqual(stats.clockRequests,1); XCTAssertEqual(stats.launcherPages,1); XCTAssertEqual(stats.touchForms,1)
        XCTAssertEqual(stats.httpRequests,5); XCTAssertEqual(stats.lastHTTPStatus,200); XCTAssertGreaterThan(stats.receivedBytes,0); XCTAssertGreaterThan(stats.sentBytes,0)
        XCTAssertTrue(sources.allSatisfy { $0 == "factory-fixture" },"Synthetic exchange was labeled as hardware")
    }
    func testListenOnlyNeverWritesEvenForRecognizableHandshake() throws {
        let transport = try AccessoryTransport(mode: .observe,router: router())
        try transport.receive(Self.packet(100,0,2),at:0); try transport.tick(at:1000)
        var called = false; XCTAssertEqual(try transport.flush { _ in called = true; return -1 },0)
        XCTAssertFalse(called); XCTAssertEqual(transport.snapshot.slipFrames,1); XCTAssertEqual(transport.snapshot.httpRequests,0); XCTAssertEqual(transport.snapshot.sentBytes,0)
    }
    func testAndroidClockAndThreeTouchJourneyThroughAccessoryPackets() throws {
        var wallTime: UInt64 = 1795777200000
        let router = try StarlinkHTTPServer(phone: {
            StarlinkPhoneSnapshot(batteryPercent: 75,wallTimeMs: wallTime,uptimeMs: 5000)
        })
        let browser = try Browser(router)
        func clock(_ response: Data) throws -> String {
            let html = String(decoding: response,as: UTF8.self)
            let start = try XCTUnwrap(html.range(of: "id=\"phone-clock\">"))
            return String(html[start.upperBound...].prefix(while: { $0 != "<" }))
        }
        let launch = try browser.request("POST",StarlinkHTTPServer.entry,"pvr=synthetic&pid=fixture")
        wallTime += 10_000; browser.now += 10_000
        let refresh = try browser.request("GET","/subarubridge-diag/dashboard",closedWindow: true)
        XCTAssertNotEqual(try clock(launch),try clock(refresh),"GET refresh returned a frozen clock")
        _ = try browser.request("GET","/subarubridge-diag/basic?run=touch_journey&screen=2")
        for count in 1...3 {
            let form = "run=touch_journey&seq=\(count+1)&screen=2&action=touch&ok=1"
            let response = try browser.request("POST","/subarubridge-diag/basic",form,closedWindow: count == 2)
            let html = String(decoding: response,as: UTF8.self)
            XCTAssertTrue(html.contains("Touches received: \(count)"))
            XCTAssertFalse(html.contains("http-equiv=\"refresh\""),"Touch response would replay its POST")
        }
        let duplicate = try browser.request("POST","/subarubridge-diag/basic","run=touch_journey&seq=4&screen=2&action=touch&ok=1")
        XCTAssertTrue(String(decoding: duplicate,as: UTF8.self).contains("Touches received: 3"),"Retry counted the same touch twice")
        XCTAssertEqual(browser.transport.snapshot.queuedBytes,0)
        XCTAssertEqual(browser.transport.snapshot.httpRequests,7)
    }
    func testWriteFailureAndCloseDoNotConsumeOrLeakPendingBytes() throws {
        let transport = try AccessoryTransport(mode: .starlink,router: router())
        try transport.receive(Self.packet(100,0,2),at:0); let queued = transport.snapshot.queuedBytes
        XCTAssertThrowsError(try transport.flush { _ in -1 }); XCTAssertEqual(transport.snapshot.queuedBytes,queued)
        XCTAssertThrowsError(try transport.flush { $0.count+1 }); XCTAssertEqual(transport.snapshot.queuedBytes,queued)
        transport.close(); transport.close(); XCTAssertTrue(transport.snapshot.closed); XCTAssertEqual(transport.snapshot.queuedBytes,0)
        XCTAssertThrowsError(try transport.receive(Self.packet(100,0,2),at:1)); XCTAssertThrowsError(try transport.tick(at:1)); XCTAssertThrowsError(try transport.flush { $0.count })
    }
    func testBoundsMalformedInputAndNoSpeculativePreamble() throws {
        XCTAssertThrowsError(try AccessoryTransport(mode: .starlink))
        let transport = try AccessoryTransport(mode: .starlink,router: router())
        try transport.tick(at:0); XCTAssertEqual(transport.snapshot.queuedBytes,0)
        try transport.receive(Data("Unrecognized accessory stream".utf8),at:1)
        XCTAssertEqual(transport.snapshot.httpRequests,0); XCTAssertEqual(transport.snapshot.queuedBytes,0)
        XCTAssertThrowsError(try transport.receive(Data(repeating:0,count:65537),at:2))
        let tiny = try AccessoryTransport(mode: .starlink,router: router(),maximumQueuedBytes:1)
        XCTAssertThrowsError(try tiny.receive(Self.packet(100,0,2),at:0)); tiny.close(); XCTAssertEqual(tiny.snapshot.queuedBytes,0)
        XCTAssertEqual(AccessoryPolicy.matchingProtocols(declared:["com.example.car","com.example.car","bad"],advertised:["com.example.car"]),["com.example.car"])
    }
}
