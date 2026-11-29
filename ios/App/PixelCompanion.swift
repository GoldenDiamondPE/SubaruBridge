import SwiftUI
import CoreBluetooth
import CoreLocation
import MapKit
import SubaruBridgeCore

@MainActor final class PixelCompanion: NSObject, ObservableObject, @preconcurrency CBPeripheralManagerDelegate {
    static let serviceID=CBUUID(string:"a3d5c1a0-24df-4a38-8c29-893c62137ef0")
    static let snapshotID=CBUUID(string:"a3d5c1a1-24df-4a38-8c29-893c62137ef0")
    @Published private(set) var enabled=false
    @Published private(set) var status="Sharing is off"
    @Published private(set) var reads=0
    let navigator=CompanionNavigator()
    private var peripheral: CBPeripheralManager?
    private var characteristic: CBMutableCharacteristic?
    private var central: CBCentral?
    private var readValue=Data()
    private var sequence: UInt32=0
    private var pending=false
    override init(){super.init();navigator.changed = { [weak self] in self?.publish() };if UserDefaults.standard.bool(forKey:"pixelSharingEnabled"){start()}}
    func start(){guard !enabled else{return};UserDefaults.standard.set(true,forKey:"pixelSharingEnabled");enabled=true;reads=0;status="Preparing Bluetooth sharing";peripheral=CBPeripheralManager(delegate:self,queue:nil)}
    func stop(){UserDefaults.standard.set(false,forKey:"pixelSharingEnabled");enabled=false;navigator.stop();peripheral?.stopAdvertising();peripheral?.removeAllServices();peripheral=nil;characteristic=nil;central=nil;readValue=Data();pending=false;status="Sharing is off"}
    func peripheralManagerDidUpdateState(_ manager: CBPeripheralManager){
        guard manager===peripheral,enabled else{return}
        guard manager.state == .poweredOn else {central=nil;characteristic=nil;readValue=Data();pending=false;status=manager.state == .unauthorized ? "Allow SubaruBridge Bluetooth access in iPhone Settings" : manager.state == .unsupported ? "Bluetooth sharing is unavailable on this device or simulator" : "Turn on Bluetooth to share with the Pixel";return}
        manager.removeAllServices()
        let value=CBMutableCharacteristic(type:Self.snapshotID,properties:[.read,.notify,.notifyEncryptionRequired],value:nil,permissions:[.readEncryptionRequired])
        characteristic=value;let service=CBMutableService(type:Self.serviceID,primary:true);service.characteristics=[value];manager.add(service)
    }
    func peripheralManager(_ manager:CBPeripheralManager,didAdd service:CBService,error:Error?){
        guard manager===peripheral,enabled else{return};guard error==nil else{status="Bluetooth sharing could not publish its service";return}
        manager.startAdvertising([CBAdvertisementDataServiceUUIDsKey:[Self.serviceID],CBAdvertisementDataLocalNameKey:"SubaruBridge iPhone"])
    }
    func peripheralManagerDidStartAdvertising(_ manager:CBPeripheralManager,error:Error?){guard manager===peripheral else{return};status=error==nil ? "Sharing enabled · find this iPhone from the Pixel" : "Bluetooth advertising could not start"}
    func peripheralManager(_ manager:CBPeripheralManager,central subscriber:CBCentral,didSubscribeTo value:CBCharacteristic){
        guard manager===peripheral,enabled,value.uuid==Self.snapshotID else{return}
        if central==nil {central=subscriber;status="Paired accessory connected"}
        if central?.identifier==subscriber.identifier {publish()}
    }
    func peripheralManager(_ manager:CBPeripheralManager,central subscriber:CBCentral,didUnsubscribeFrom value:CBCharacteristic){
        guard manager===peripheral,central?.identifier==subscriber.identifier else{return};central=nil;readValue=Data();status="Sharing enabled · Pixel disconnected"
    }
    func peripheralManager(_ manager:CBPeripheralManager,didReceiveRead request:CBATTRequest){
        guard manager===peripheral,enabled,request.characteristic.uuid==Self.snapshotID,central?.identifier==request.central.identifier else{manager.respond(to:request,withResult:.insufficientAuthorization);return}
        do{
            if request.offset==0 {readValue=try packet();reads+=1;status="Companion data read by paired accessory"}
            guard request.offset<=readValue.count else{manager.respond(to:request,withResult:.invalidOffset);return}
            request.value=readValue.subdata(in:request.offset..<readValue.count);manager.respond(to:request,withResult:.success)
        }catch{manager.respond(to:request,withResult:.unlikelyError)}
    }
    private func packet()throws->Data{
        sequence &+= 1
        let level=UIDevice.current.batteryLevel
        var route=navigator.snapshot()
        // String escaping must also fit the GATT attribute's 512-byte limit.
        for _ in 0..<250 {
            let sample=CompanionSnapshot(sequence:sequence,battery:level<0 ? nil:UInt8(min(100,max(0,Int(level*100)))),charging:UIDevice.current.batteryState == .charging || UIDevice.current.batteryState == .full,route:route)
            if let data=try? sample.data(){return data}
            guard var value=route else{throw OwnershipError.limit}
            if value.instruction.count>8 {value.instruction.removeLast()}else if value.destination.count>8{value.destination.removeLast()}else{throw OwnershipError.limit};route=value
        }
        throw OwnershipError.limit
    }
    func publish(){guard enabled,let manager=peripheral,let value=characteristic,let subscriber=central else{return};pending = !manager.updateValue(Data([1]),for:value,onSubscribedCentrals:[subscriber])}
    func peripheralManagerIsReady(toUpdateSubscribers manager:CBPeripheralManager){if manager===peripheral,pending{publish()}}
}

@MainActor final class CompanionNavigator: NSObject,ObservableObject,@preconcurrency CLLocationManagerDelegate {
    @Published private(set) var status="Enter a destination to plan a route"
    @Published private(set) var instruction=""
    @Published private(set) var destination=""
    @Published private(set) var guiding=false
    var changed:(()->Void)?
    private let location=CLLocationManager()
    private var lookup: MKLocalSearch?
    private var directions: MKDirections?
    private var route: MKRoute?
    private var points:[NavigationProgress.Point]=[]
    private var origin: CLLocationCoordinate2D?
    private var steps:[String]=[]
    private var distance: Double=0,eta: Double=0,progress: Double=0
    private var lastLocation:Date?
    private var requestID=UUID()
    override init(){super.init();location.delegate=self;location.desiredAccuracy=kCLLocationAccuracyBestForNavigation;location.distanceFilter=10;location.activityType = .automotiveNavigation}
    private func clean(_ value:String,bytes:Int)->String{var out=value.components(separatedBy:.whitespacesAndNewlines).filter{!$0.isEmpty}.joined(separator:" ");while out.utf8.count>bytes{out.removeLast()};return out}
    func plan(_ query:String)async{
        let id=UUID();requestID=id;directions?.cancel();lookup?.cancel();stopGuidance();route=nil;instruction="";destination="";points=[];steps=[];lastLocation=nil;changed?()
        do{
            let address=try NavigationDestination.address(query)
            guard !address.isEmpty else{throw OwnershipError.engine("Enter a destination address")}
            status="Finding destination…"
            let request=MKLocalSearch.Request();request.naturalLanguageQuery=address;let search=MKLocalSearch(request:request);lookup=search
            let found=try await search.start();guard requestID==id else{return};guard let target=found.mapItems.first else{throw OwnershipError.engine("Destination was not found")}
            if location.authorizationStatus == .notDetermined {location.requestWhenInUseAuthorization();status="Allow location, then plan the route again";return}
            guard location.authorizationStatus == .authorizedWhenInUse || location.authorizationStatus == .authorizedAlways else{throw OwnershipError.engine("Allow location in iPhone Settings to calculate a route from your position")}
            status="Planning route…";let requestDirections=MKDirections.Request();requestDirections.source = .forCurrentLocation();requestDirections.destination=target;requestDirections.transportType = .automobile
            let planner=MKDirections(request:requestDirections);directions=planner;let result=try await planner.calculate();guard requestID==id else{return}
            guard let selected=result.routes.first else{throw OwnershipError.engine("No driving route was returned")}
            guard selected.distance<=5_000_000,selected.expectedTravelTime<=604800 else{throw OwnershipError.engine("This route exceeds the supported distance or duration")}
            route=selected;destination=clean(target.name ?? address,bytes:80);distance=selected.distance;eta=selected.expectedTravelTime;progress=0;steps=[];points=[];origin=nil
            for step in selected.steps where !step.instructions.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty {
                let index=steps.count;steps.append(clean(step.instructions,bytes:160))
                for n in 0..<step.polyline.pointCount {let coordinate=step.polyline.points()[n].coordinate;if origin==nil{origin=coordinate};let base=origin!;points.append(.init(x:(coordinate.longitude-base.longitude)*111320*cos(base.latitude * .pi/180),y:(coordinate.latitude-base.latitude)*111320,step:index))}
            }
            guard let first=steps.first,!points.isEmpty else{throw OwnershipError.engine("This route has no usable driving instructions")}
            instruction=first;lastLocation=nil;status="Route preview ready · start guidance for location updates";changed?()
        }catch{if requestID==id{route=nil;instruction="";status=error.localizedDescription;changed?()}}
    }
    func startGuidance(){guard route != nil else{return};guard location.authorizationStatus == .authorizedWhenInUse || location.authorizationStatus == .authorizedAlways else{status="Allow location in iPhone Settings";return};guiding=true;location.allowsBackgroundLocationUpdates=true;location.showsBackgroundLocationIndicator=true;location.startUpdatingLocation();status="Guidance started · waiting for current location";changed?()}
    private func stopGuidance(){guiding=false;location.stopUpdatingLocation();location.allowsBackgroundLocationUpdates=false}
    func stop(){requestID=UUID();directions?.cancel();lookup?.cancel();stopGuidance();route=nil;points=[];steps=[];origin=nil;instruction="";destination="";lastLocation=nil;status="Route sharing stopped";changed?()}
    func locationManagerDidChangeAuthorization(_ manager:CLLocationManager){if manager.authorizationStatus == .denied || manager.authorizationStatus == .restricted{stop();status="Location access is off"}}
    func locationManager(_ manager:CLLocationManager,didFailWithError error:Error){status="Location unavailable · showing the last instruction"}
    func locationManager(_ manager:CLLocationManager,didUpdateLocations values:[CLLocation]){
        guard guiding,let current=values.last,current.horizontalAccuracy>=0,current.horizontalAccuracy<=75,abs(current.timestamp.timeIntervalSinceNow)<15,let base=origin else{return}
        let x=(current.coordinate.longitude-base.longitude)*111320*cos(base.latitude * .pi/180),y=(current.coordinate.latitude-base.latitude)*111320
        guard let value=NavigationProgress.locate(x:x,y:y,points:points,previous:progress)else{return}
        if value.offRouteMeters>100{instruction="Off route · recalculate on iPhone";status="Away from planned route · plan again for a new route";lastLocation=current.timestamp;changed?();return}
        progress=value.alongMeters;instruction=steps[min(steps.count-1,value.step)];lastLocation=current.timestamp;status="Guidance active · route text shared with Pixel"
        if let end=points.last,hypot(x-end.x,y-end.y)<25,current.horizontalAccuracy<=35,progress>NavigationProgress.length(points)*0.97{stopGuidance();instruction="You have arrived";status="Arrived · location updates stopped"}
        changed?()
    }
    func snapshot()->CompanionRoute?{
        guard route != nil,!destination.isEmpty,!instruction.isEmpty else{return nil}
        let total=NavigationProgress.length(points),fraction=total>0 ? min(1,max(0,progress/total)):0
        return .init(destination:destination,instruction:instruction,distanceMeters:UInt32(max(0,distance*(1-fraction))),etaSeconds:UInt32(min(604800,max(0,eta*(1-fraction)))),guidance:guiding,ageSeconds:guiding && lastLocation==nil ? 604800 : UInt32(min(604800,max(0,-(lastLocation ?? Date()).timeIntervalSinceNow))))
    }
}

struct PixelCompanionView: View {
    @ObservedObject var link: PixelCompanion
    @State private var destination=""
    var body:some View{
        Form{
            Section("Bluetooth sharing"){
                Toggle("Share with Pixel",isOn:Binding(get:{link.enabled},set:{if $0{link.start()}else{link.stop()}})).accessibilityIdentifier("companion-sharing")
                Text(link.status).accessibilityIdentifier("pixel-relay-status")
                Text("Snapshots read: \(link.reads)").accessibilityIdentifier("pixel-relay-reads")
                Text("Enable this, then choose Find iPhone companion in the Pixel app. Confirm normal Bluetooth pairing on both phones. Navigation and phone status use an encrypted Bluetooth connection.").font(.callout).foregroundStyle(.secondary)
            }
            CompanionRouteView(navigation:link.navigator,enabled:link.enabled,destination:$destination)
            Section("Taurus and other music apps"){
                Text("On the Pixel, enable Music controls and choose iPhone media. Start Taurus on this iPhone. Track details and the commands offered by iPhone Now Playing use Apple's Media Service on the same connection.").accessibilityIdentifier("companion-media-explanation")
                Text("Music and call audio stay on your iPhone's normal Subaru Bluetooth pairing. The car must support that audio connection alongside Pixel STARLINK.").foregroundStyle(.secondary).accessibilityIdentifier("companion-audio-explanation")
            }
            Section("Current limits"){
                Text("These are SubaruBridge-owned directions. Google Maps' running navigation, its map imagery, other apps' notifications and call audio are not read by this companion. Phone and car hardware testing is still required.").font(.callout).foregroundStyle(.secondary)
            }
        }.navigationTitle("iPhone + Pixel").navigationBarTitleDisplayMode(.inline)
    }
}
private struct CompanionRouteView:View{
    @ObservedObject var navigation:CompanionNavigator
    var enabled:Bool
    @Binding var destination:String
    var body:some View{
        Section("Directions to the car"){
            TextField("Destination address or full Maps URL",text:$destination).textInputAutocapitalization(.words).accessibilityIdentifier("companion-destination")
            Button("Plan route"){Task{await navigation.plan(destination)}}.disabled(destination.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty || !enabled).accessibilityIdentifier("companion-plan-route")
            Text(navigation.status)
            if !navigation.instruction.isEmpty{
                Text(navigation.destination).font(.headline);Text(navigation.instruction)
                Button(navigation.guiding ? "Stop sharing route":"Start guidance"){if navigation.guiding{navigation.stop()}else{navigation.startGuidance()}}
                Button("Clear route"){navigation.stop()}
            }
            Text("Planning uses Apple Maps and requires internet. Guidance uses this iPhone's location and can continue in the background while active. Only route text, distance, estimated time and battery status go to the Pixel; coordinates and route history are not sent.").font(.footnote).foregroundStyle(.secondary)
        }
    }
}
