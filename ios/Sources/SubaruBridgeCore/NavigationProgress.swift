import Foundation
public enum NavigationDestination {
    public static func address(_ text:String)throws->String{
        let value=text.trimmingCharacters(in:.whitespacesAndNewlines)
        guard !value.isEmpty,value.utf8.count<=2048 else{throw OwnershipError.engine("Enter an address or full Maps URL")}
        guard value.contains("://")else{return value}
        guard let url=URLComponents(string:value),url.scheme=="https"||url.scheme=="http",let host=url.host,url.user==nil,url.password==nil,["maps.google.com","www.google.com","google.com","maps.apple.com"].contains(host.lowercased())else{throw OwnershipError.engine("Use an address or a full Apple/Google Maps URL containing the destination")}
        let fields=(url.percentEncodedQuery ?? "").split(separator:"&").map{$0.split(separator:"=",maxSplits:1,omittingEmptySubsequences:false)}
        for key in ["destination","daddr","q","query","address"]{
            if let match=fields.first(where:{$0.count==2 && String($0[0]).removingPercentEncoding==key}){
                let address=String(match[1]).replacingOccurrences(of:"+",with:" ").removingPercentEncoding ?? ""
                if !address.isEmpty{return address}
            }
        }
        let path=url.percentEncodedPath.components(separatedBy:"/")
        if host.lowercased().hasSuffix("google.com"),let index=path.firstIndex(of:"place"),index+1<path.count,let address=path[index+1].replacingOccurrences(of:"+",with:" ").removingPercentEncoding,!address.isEmpty{return address}
        throw OwnershipError.engine("This Maps link contains no destination address. Copy the address from Maps instead")
    }
}
public enum NavigationProgress {
    public struct Point:Sendable{public let x:Double,y:Double;public let step:Int;public init(x:Double,y:Double,step:Int){self.x=x;self.y=y;self.step=step}}
    public struct Position:Sendable{public let alongMeters:Double,offRouteMeters:Double;public let step:Int}
    public static func length(_ points:[Point])->Double{guard points.count>1 else{return 0};return zip(points,points.dropFirst()).reduce(0){$0+hypot($1.1.x-$1.0.x,$1.1.y-$1.0.y)}}
    public static func locate(x:Double,y:Double,points:[Point],previous:Double)->Position?{
        guard x.isFinite,y.isFinite,previous.isFinite,points.count>1 else{return nil}
        var along=0.0,best:Position?
        for (a,b) in zip(points,points.dropFirst()){
            let dx=b.x-a.x,dy=b.y-a.y,length=hypot(dx,dy);guard length.isFinite else{return nil};if length==0{continue}
            let t=min(1,max(0,((x-a.x)*dx+(y-a.y)*dy)/(length*length))),distance=hypot(x-a.x-t*dx,y-a.y-t*dy)
            let candidate=Position(alongMeters:along+t*length,offRouteMeters:distance,step:t>0.98 ? b.step:a.step)
            if best==nil || distance<best!.offRouteMeters-0.5 || (abs(distance-best!.offRouteMeters)<=0.5 && abs(candidate.alongMeters-previous)<abs(best!.alongMeters-previous)){best=candidate}
            along+=length
        }
        return best
    }
}
