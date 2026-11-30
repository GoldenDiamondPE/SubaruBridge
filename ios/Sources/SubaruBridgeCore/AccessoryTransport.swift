import Foundation

public enum AccessoryTransportMode: String { case observe, starlink }
public enum AccessoryTransportError: Error, Equatable { case streamWrite, requestLimit }

public struct AccessoryTransportSnapshot: Equatable {
    public let mode: AccessoryTransportMode
    public let receivedBytes: UInt64
    public let sentBytes: UInt64
    public let httpRequests: UInt64
    public let slipFrames: UInt64
    public let launcherLookups: UInt64
    public let clockRequests: UInt64
    public let launcherPages: UInt64
    public let touchForms: UInt64
    public let lastHTTPStatus: Int?
    public let queuedBytes: Int
    public let closed: Bool
}

/// A session-owned byte pump. Its owner serializes calls on the stream run loop.
/// Observe mode never instantiates a responder or queues outgoing bytes.
public final class AccessoryTransport {
    private let mode: AccessoryTransportMode
    private let router: StarlinkHTTPServer?
    private let core: StarlinkTransportCore?
    private let source: String
    private var framing = SlipDecoder()
    private var output: AccessoryWriteQueue
    private var received: UInt64 = 0, sent: UInt64 = 0, requests: UInt64 = 0
    private var frames: UInt64 = 0, lookups: UInt64 = 0, clocks: UInt64 = 0, pages: UInt64 = 0, touches: UInt64 = 0
    private var lastStatus: Int?
    private var closed = false

    public init(mode: AccessoryTransportMode, router: StarlinkHTTPServer? = nil, maximumQueuedBytes: Int = 262_144, source: String = "accessory") throws {
        guard mode == .observe || router != nil else { throw TransportFailure.unavailable }
        self.mode = mode; self.router = router; self.source = source == "factory-fixture" ? source : "accessory"
        core = mode == .starlink ? try StarlinkTransportCore() : nil
        output = AccessoryWriteQueue(maximumBytes: maximumQueuedBytes)
    }
    deinit { core?.close() }
    public var snapshot: AccessoryTransportSnapshot {
        AccessoryTransportSnapshot(mode: mode, receivedBytes: received, sentBytes: sent, httpRequests: requests, slipFrames: frames, launcherLookups: lookups, clockRequests: clocks, launcherPages: pages, touchForms: touches, lastHTTPStatus: lastStatus, queuedBytes: output.count, closed: closed)
    }
    public func receive(_ bytes: Data, at milliseconds: UInt64) throws {
        guard !closed else { throw TransportFailure.closed }
        guard bytes.count <= 65_536 else { throw TransportFailure.inputLimit }
        received += UInt64(bytes.count)
        frames += UInt64(framing.feed([UInt8](bytes)).count)
        if let core { try apply(core.feed(bytes, at: milliseconds), at: milliseconds) }
    }
    public func tick(at milliseconds: UInt64) throws {
        guard !closed else { throw TransportFailure.closed }
        if let core { try apply(core.tick(at: milliseconds), at: milliseconds) }
    }
    private func apply(_ first: TransportBatch, at milliseconds: UInt64) throws {
        guard let core, let router else { return }
        var batches = [first], index = 0, requestCount = 0
        while index < batches.count {
            let batch = batches[index]; index += 1
            try output.append(batch.wire)
            for request in batch.requests {
                requestCount += 1
                guard requestCount <= 64 else { throw AccessoryTransportError.requestLimit }
                let response = router.handle(request.bytes, source: source); requests += 1; lastStatus = response.status
                if let parsed = try? HeadUnitRequest(request.bytes) {
                    switch parsed.path {
                    case "/kvs/launcher_url_vehicle/": lookups += 1
                    case "/timestamp/": clocks += 1
                    case StarlinkHTTPServer.entry: pages += 1
                    case "/subarubridge-diag/basic": if parsed.method == "POST" { touches += 1 }
                    default: break
                    }
                }
                batches.append(try core.respond(to: request.connection, bytes: response.wire, close: response.close, at: milliseconds))
            }
        }
    }
    /// A zero write means backpressure. Negative/oversized writes are failures;
    /// only bytes actually accepted by the stream leave the queue.
    @discardableResult public func flush(write: (Data) -> Int) throws -> Int {
        guard !closed else { throw TransportFailure.closed }
        var total = 0
        for _ in 0..<16 {
            let bytes = output.next(); if bytes.isEmpty { break }
            let count = write(bytes)
            guard count >= 0, count <= bytes.count else { throw AccessoryTransportError.streamWrite }
            if count == 0 { break }
            try output.consume(count); sent += UInt64(count); total += count
        }
        return total
    }
    public func close() { guard !closed else { return }; closed = true; core?.close(); output.clear(); framing = SlipDecoder() }
}
