import Foundation
import CSubaruBridgeCore

public struct CompanionRoute: Codable, Equatable, Sendable {
    public var destination: String
    public var instruction: String
    public var distanceMeters: UInt32
    public var etaSeconds: UInt32
    public var guidance: Bool
    public var ageSeconds: UInt32
    public init(destination: String,instruction: String,distanceMeters: UInt32,etaSeconds: UInt32,guidance: Bool,ageSeconds: UInt32=0){self.destination=destination;self.instruction=instruction;self.distanceMeters=distanceMeters;self.etaSeconds=etaSeconds;self.guidance=guidance;self.ageSeconds=ageSeconds}
}
public struct CompanionSnapshot: Codable, Equatable, Sendable {
    public var schema: UInt8 = 1
    public var sequence: UInt32
    public var battery: UInt8?
    public var charging: Bool
    public var route: CompanionRoute?
    public init(sequence: UInt32,battery: UInt8?,charging: Bool,route: CompanionRoute?){self.sequence=sequence;self.battery=battery;self.charging=charging;self.route=route}
    private enum CodingKeys:String,CodingKey{case schema,sequence,battery,charging,route}
    public func encode(to encoder: Encoder)throws{
        var c=encoder.container(keyedBy:CodingKeys.self);try c.encode(schema,forKey:.schema);try c.encode(sequence,forKey:.sequence);try c.encode(battery,forKey:.battery);try c.encode(charging,forKey:.charging);try c.encode(route,forKey:.route)
    }
    public static func decode(_ data: Data)throws->CompanionSnapshot{
        guard !data.isEmpty,data.count<=512 else{throw OwnershipError.limit}
        let result=data.withUnsafeBytes{sb_companion_decode($0.bindMemory(to:UInt8.self).baseAddress,data.count)}
        defer{sb_core_buffer_free(result)}
        guard let pointer=result.data,result.len<=1024 else{throw OwnershipError.unavailable}
        let response=try JSONDecoder().decode(JSONValue.self,from:Data(bytes:pointer,count:result.len))
        guard response["ok"].flag else{throw OwnershipError.engine("Unsupported companion data")}
        return try JSONDecoder().decode(CompanionSnapshot.self,from:JSONEncoder().encode(response["snapshot"]))
    }
    public func data()throws->Data{let encoded=try JSONEncoder().encode(self);_ = try Self.decode(encoded);return encoded}
}
