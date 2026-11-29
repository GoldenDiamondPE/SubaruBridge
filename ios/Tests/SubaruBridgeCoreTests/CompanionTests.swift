import XCTest
@testable import SubaruBridgeCore
final class CompanionTests:XCTestCase{
    func testSharedFrameRoundTrip()throws{
        let value=CompanionSnapshot(sequence:1,battery:86,charging:true,route:.init(destination:"Synthetic library",instruction:"Turn right",distanceMeters:2500,etaSeconds:360,guidance:true))
        XCTAssertEqual(try CompanionSnapshot.decode(value.data()),value)
        let stopped=CompanionSnapshot(sequence:2,battery:nil,charging:false,route:nil)
        XCTAssertEqual(try CompanionSnapshot.decode(stopped.data()),stopped)
    }
    func testBadFramesRejected()throws{
        for text in ["{}","[]","{\"schema\":1,\"sequence\":0,\"battery\":101,\"charging\":false,\"route\":null}","{\"schema\":2,\"sequence\":0,\"battery\":null,\"charging\":false,\"route\":null}"]{XCTAssertThrowsError(try CompanionSnapshot.decode(Data(text.utf8)))}
        XCTAssertThrowsError(try CompanionSnapshot.decode(Data(repeating:32,count:513)))
    }
    func testDestinationURLs()throws{
        XCTAssertEqual(try NavigationDestination.address("https://www.google.com/maps/dir/?api=1&destination=Boston%20MA"),"Boston MA")
        XCTAssertEqual(try NavigationDestination.address("https://maps.apple.com/?daddr=Library"),"Library")
        XCTAssertEqual(try NavigationDestination.address("  City library  "),"City library")
        XCTAssertEqual(try NavigationDestination.address("https://maps.google.com/?q=City+Library"),"City Library")
        XCTAssertEqual(try NavigationDestination.address("https://maps.google.com/?q=A%2BB"),"A+B")
        XCTAssertEqual(try NavigationDestination.address("https://www.google.com/maps/place/City+Library/@0,0"),"City Library")
        XCTAssertThrowsError(try NavigationDestination.address("https://user:secret@maps.google.com/?q=Library"))
        XCTAssertThrowsError(try NavigationDestination.address("https://maps.app.goo.gl/short"))
        XCTAssertThrowsError(try NavigationDestination.address("https://example.invalid/?q=private"))
    }
    func testPolylinePositionAndOffRoute(){
        let points:[NavigationProgress.Point]=[.init(x:0,y:0,step:0),.init(x:100,y:0,step:0),.init(x:100,y:0,step:1),.init(x:100,y:100,step:1)]
        let first=NavigationProgress.locate(x:50,y:1,points:points,previous:0)!
        XCTAssertEqual(first.alongMeters,50,accuracy:0.001);XCTAssertEqual(first.step,0);XCTAssertEqual(first.offRouteMeters,1,accuracy:0.001)
        let next=NavigationProgress.locate(x:101,y:50,points:points,previous:50)!
        XCTAssertEqual(next.alongMeters,150,accuracy:0.001);XCTAssertEqual(next.step,1)
        XCTAssertGreaterThan(NavigationProgress.locate(x:1000,y:1000,points:points,previous:0)!.offRouteMeters,100)
        XCTAssertNil(NavigationProgress.locate(x:.nan,y:0,points:points,previous:0));XCTAssertNil(NavigationProgress.locate(x:0,y:0,points:[],previous:0))
    }
}
