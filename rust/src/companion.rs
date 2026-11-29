//! Bounded, versioned companion data. No coordinates, credentials or third-party inbox.
use serde::{Deserialize, Serialize};
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(deny_unknown_fields, rename_all = "camelCase")]
pub struct Route {
    pub destination: String,
    pub instruction: String,
    pub distance_meters: u32,
    pub eta_seconds: u32,
    pub guidance: bool,
    pub age_seconds: u32,
}
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(deny_unknown_fields, rename_all = "camelCase")]
pub struct Snapshot {
    pub schema: u8,
    pub sequence: u32,
    pub battery: Option<u8>,
    pub charging: bool,
    pub route: Option<Route>,
}
fn text(value:&str,limit:usize)->bool {
    !value.trim().is_empty() && value.len()<=limit && !value.chars().any(|v| v.is_control())
}
pub fn decode(bytes:&[u8])->Result<Snapshot,&'static str> {
    if bytes.is_empty() || bytes.len()>512 {return Err("Companion length");}
    let value:Snapshot=serde_json::from_slice(bytes).map_err(|_|"Companion format")?;
    if value.schema!=1 || value.battery.is_some_and(|v|v>100) {return Err("Companion version or battery");}
    if let Some(route)=&value.route {
        if !text(&route.destination,80)||!text(&route.instruction,160)||route.distance_meters>5_000_000||route.eta_seconds>604_800||route.age_seconds>604_800 {return Err("Companion route");}
    }
    Ok(value)
}
pub fn decode_json(bytes:&[u8])->Vec<u8> {
    match decode(bytes) {
        Ok(value)=>serde_json::to_vec(&serde_json::json!({"ok":true,"snapshot":value})).unwrap(),
        Err(error)=>serde_json::to_vec(&serde_json::json!({"ok":false,"error":error})).unwrap(),
    }
}
#[cfg(test)] mod tests {
    use super::*;
    fn good()->Vec<u8>{br#"{"schema":1,"sequence":4,"battery":86,"charging":true,"route":{"destination":"Library","instruction":"Turn right","distanceMeters":2500,"etaSeconds":360,"guidance":true,"ageSeconds":0}}"#.to_vec()}
    #[test] fn roundtrip(){let v=decode(&good()).unwrap();assert_eq!(decode(&serde_json::to_vec(&v).unwrap()).unwrap(),v);}
    #[test] fn rejects_future_unknown_and_duplicate(){for (a,b) in [("\"schema\":1","\"schema\":2"),("\"schema\":1","\"schema\":1,\"private\":true"),("\"schema\":1","\"schema\":1,\"schema\":1")] {assert!(decode(String::from_utf8(good()).unwrap().replace(a,b).as_bytes()).is_err());}}
    #[test] fn rejects_limits_and_malformed(){for value in [vec![0xff],vec![b' ';513],b"[]".to_vec(),b"{} trailing".to_vec()] {assert!(decode(&value).is_err());}}
    #[test] fn validates_units_and_text(){for (a,b) in [("Turn right","Turn\\nright"),("\"battery\":86","\"battery\":101"),("\"distanceMeters\":2500","\"distanceMeters\":-1"),("\"etaSeconds\":360","\"etaSeconds\":604801")] {assert!(decode(String::from_utf8(good()).unwrap().replace(a,b).as_bytes()).is_err());}}
    #[test] fn stopped_route_and_unknown_battery(){assert!(decode(br#"{"schema":1,"sequence":0,"battery":null,"charging":false,"route":null}"#).is_ok());}
    #[test] fn counts_utf8_bytes(){let mut v=decode(&good()).unwrap();v.route.as_mut().unwrap().instruction="é".repeat(81);assert!(decode(&serde_json::to_vec(&v).unwrap()).is_err());}
}
