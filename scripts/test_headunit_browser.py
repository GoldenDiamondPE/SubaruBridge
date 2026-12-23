"""Check legacy-engine layout and native, script-free taps against the Android app.

The browser executable is a development-only argument, never an APK dependency.
No OEM source, packet bytes or remote website is used. Screenshots use synthetic
static previews; live checks only create an isolated diagnostic run.
"""
import argparse
import http.client
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import subprocess
import threading
from urllib.parse import urlsplit
from compile_car_ui import compile_ui

BROWSER_TEST = r"""
var system=require('system'),fs=require('fs'),webpage=require('webpage');
var mode=system.args[1],url=system.args[2],output=system.args[3],page=webpage.create(),stage=0,runId='',firstClock='',methods=[];
page.viewportSize={width:Number(system.args[4]||800),height:Number(system.args[5]||480)};
page.onResourceRequested=function(request){if(mode==='refresh')methods.push(request.method);};
function finish(ok,value){fs.write(output+'.json',JSON.stringify({passed:ok,result:value},null,2),'w');if(!ok)page.render(output+'.png');phantom.exit(ok?0:1);}
function inspect(){return page.evaluate(function(){
 function box(e){var r=e.getBoundingClientRect();return {left:r.left,top:r.top,right:r.right,bottom:r.bottom};}
 var main=document.querySelector('.workspace'),dock=document.querySelector('.dock');
 var links=Array.prototype.filter.call(document.querySelectorAll('a, .app-tile, #start-basic'),function(e){return e.offsetWidth&&e.offsetHeight;}).map(function(e){var r=e.getBoundingClientRect(),x=(r.left+r.right)/2,y=(r.top+r.bottom)/2,hit=document.elementFromPoint(x,y);while(hit&&hit!==e)hit=hit.parentNode;return {id:e.id,box:box(e),hit:hit===e,overflow:e.scrollWidth>e.clientWidth+1};});
 return {viewport:[window.innerWidth,window.innerHeight],scroll:[document.documentElement.scrollWidth,document.documentElement.scrollHeight],mainDisplay:window.getComputedStyle(main).display,main:box(main),dock:box(dock),links:links,scripts:document.getElementsByTagName('script').length};
});}
function tap(id){
 page.settings.javascriptEnabled=true;
 var point=page.evaluate(function(id){var e=document.getElementById(id);if(!e)return null;e.scrollIntoView(false);var r=e.getBoundingClientRect(),x=(r.left+r.right)/2,y=(r.top+r.bottom)/2,hit=document.elementFromPoint(x,y);while(hit&&hit!==e)hit=hit.parentNode;return {x:x,y:y,hit:hit===e};},id);
 if(!point||!point.hit)finish(false,{stage:stage,id:id,error:'Tap target missing or covered'});
 page.settings.javascriptEnabled=false;
 // Native browser input, not element.click(), scripted form submission or an event handler.
 page.sendEvent('click',point.x,point.y);
}
page.onLoadFinished=function(status){window.setTimeout(function(){
 try{
  page.settings.javascriptEnabled=true;
  if(status!=='success')throw Error('Page load failed at '+stage);
  if(mode==='layout'){
   var v=inspect();page.render(output+'.png');
   var okay=v.scripts===0&&v.mainDisplay==='block'&&v.main.left>=v.dock.right+8&&v.scroll[0]<=v.viewport[0];
   if(url.indexOf('-grid.html')>=0&&v.viewport[0]>600)okay=okay&&v.scroll[1]<=v.viewport[1];
   for(var n=0;n<v.links.length;n++){var l=v.links[n],r=l.box;if(l.id.indexOf('tile-')===0||l.id==='start-basic'){okay=okay&&!l.overflow&&r.left>=v.main.left&&r.right<=v.viewport[0];if(r.top>=0&&r.bottom<=v.viewport[1])okay=okay&&l.hit;}}
   finish(okay,v);return;
  }
  if(mode==='refresh'){
   var geometry=inspect();if(geometry.scripts!==0||geometry.scroll[0]>geometry.viewport[0]||geometry.scroll[1]>geometry.viewport[1])throw Error('Live dashboard scripts or overflow');
   var clock=page.evaluate(function(){var e=document.getElementById('phone-clock');return e?e.textContent:null;});
   if(!clock)throw Error('Live phone clock missing');
   if(stage===0){firstClock=clock;stage++;page.settings.javascriptEnabled=false;return;}
   if(clock===firstClock)throw Error('Automatic refresh did not advance the phone clock');
   if(methods.join(',')!=='POST,GET')throw Error('Bootstrap refresh replayed a POST or used an unexpected request: '+methods);
   finish(true,{firstClock:firstClock,refreshedClock:clock,methods:methods,automaticLoads:2,applicationJavaScript:false});return;
  }
  if(mode==='direct'){
   if(stage===0){stage++;tap('start-basic');return;}
   var touches=page.evaluate(function(){var e=document.getElementById('touch-count');return e?Number(e.textContent):-1;});
   if(touches!==stage-1)throw Error('Direct touch count mismatch');
   if(stage===4){finish(true,{touches:touches,applicationJavaScript:false});return;}
   stage++;tap('basic-submit');return;
  }
  if(mode==='apps'){
   var ids=['music','navigation','calls','messages','notifications'];
   if(stage===10){finish(true,{nativeClicks:10,apps:ids,applicationJavaScript:false});return;}
   if(stage%2===0){var index=stage/2;stage++;tap('tile-'+ids[index]);}
   else {var opened=page.evaluate(function(){return {path:window.location.pathname,heading:!!document.querySelector('.hero h1')};});if(!opened.heading||opened.path!=='/subarubridge-diag/apps/'+ids[(stage-1)/2])throw Error('Wrong app opened: '+opened.path);stage++;tap('dock-home');}
   return;
  }
  if(stage===0){var home=inspect();if(home.mainDisplay!=='block')throw Error('Legacy container is inline');stage++;tap('dock-test');}
  else if(stage===1){stage++;tap('basic-nav2');}
  else if(stage>=2&&stage<=4){
   var count=page.evaluate(function(){return Number(document.getElementById('touch-count').textContent);});
   if(count!==stage-2)throw Error('Phone touch acknowledgement mismatch');stage++;tap('basic-submit');
  }
  else if(stage===5){var count=page.evaluate(function(){return Number(document.getElementById('touch-count').textContent);});if(count!==3)throw Error('Three touches not acknowledged');stage++;tap('basic-nav3');}
  else if(stage===6){stage++;tap('basic-submit');}
  else if(stage===7){stage++;tap('basic-nav4');}
  else if(stage===8){stage++;tap('basic-submit');}
  else {
   runId=page.evaluate(function(){return document.getElementById('basic-run-id').textContent;});
   finish(true,{run:runId,nativeClicks:9,applicationJavaScript:false});
  }
 }catch(e){finish(false,{stage:stage,error:String(e)});}
},80);};
if(mode==='refresh')page.open(url,'post','pvr=synthetic');else page.open(url);
window.setTimeout(function(){finish(false,{stage:stage,error:'Native navigation timed out'});},45000);
"""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--browser', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--source', type=Path, default=Path(__file__).resolve().parents[1] / 'android/headunit-ui')
    parser.add_argument('--serial', help='Also test a running debug APK on this selected device')
    parser.add_argument('--adb', default='adb')
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=False)
    args.output = args.output.resolve()
    script = args.output / 'browser-test.js'
    script.write_text(BROWSER_TEST, encoding='utf-8')
    previews = args.output / 'previews'
    compile_ui(args.source, args.output / 'assets', args.output / 'home.html', previews)
    results = []

    def browser(mode, url, name, width=800, height=480):
        output = args.output / name
        run = subprocess.run([str(args.browser.resolve()), str(script), mode, url, str(output), str(width), str(height)], capture_output=True, text=True, timeout=55)
        value = json.loads(output.with_suffix('.json').read_text(encoding='utf-8'))
        results.append({'case': name, 'passed': value['passed']})
        if run.returncode or not value['passed']:
            raise AssertionError((name, value, run.stderr[-500:]))
        return value['result']

    for preview in sorted(previews.glob('*.html')):
        for width, height in ((800, 480), (800, 400), (640, 400), (360, 800)):
            browser('layout', preview.resolve().as_uri(), preview.stem+'-'+str(width)+'x'+str(height), width, height)
    if args.serial:
        live(args, browser)
        results.append({'case': 'phone-confirmed-native-taps', 'passed': True})
    (args.output / 'results.json').write_text(json.dumps(results, indent=2)+'\n', encoding='utf-8')
    print(json.dumps({'passed': len(results), 'cases': len(results), 'scope': 'browser and app; not physical head-unit verification'}))


def live(args, browser):
    def adb(*params):
        return subprocess.check_output([args.adb, '-s', args.serial, *params], text=True).strip()
    device_port = int(adb('shell', 'run-as', 'org.subarubridge.app', 'cat', 'no_backup/preview-port'))
    token = adb('shell', 'run-as', 'org.subarubridge.app', 'cat', 'no_backup/preview-session')
    port = int(adb('forward', 'tcp:0', 'tcp:'+str(device_port)))

    class Proxy(BaseHTTPRequestHandler):
        def log_message(self, *_args):
            pass

        def do_GET(self):
            self.relay()

        def do_POST(self):
            self.relay()

        def relay(self):
            path = urlsplit(self.path)
            if path.scheme or not (path.path.startswith('/subarubridge-diag/') or path.path == '/smartaccess/launcher/subarubridge-demo.html'):
                self.send_error(403)
                return
            length = int(self.headers.get('Content-Length', '0'))
            if length > 2048:
                self.send_error(413)
                return
            connection = http.client.HTTPConnection('127.0.0.1', port, timeout=10)
            try:
                connection.request(self.command, self.path, self.rfile.read(length), {'Host': '192.168.1.1', 'Content-Type': 'application/x-www-form-urlencoded', 'X-Bridge-Preview': token})
                response = connection.getresponse()
                body = response.read()
                self.send_response(response.status)
                self.send_header('Content-Type', response.getheader('Content-Type'))
                self.send_header('Cache-Control', 'no-store')
                self.send_header('Content-Length', str(len(body)))
                self.end_headers()
                self.wfile.write(body)
            finally:
                connection.close()

    server = ThreadingHTTPServer(('127.0.0.1', 0), Proxy)
    worker = threading.Thread(target=server.serve_forever, daemon=True)
    worker.start()
    try:
        browser('direct','http://127.0.0.1:'+str(server.server_port)+'/subarubridge-diag/dashboard','direct-touch')
        browser('apps','http://127.0.0.1:'+str(server.server_port)+'/subarubridge-diag/dashboard','app-taps')
        value = browser('live', 'http://127.0.0.1:'+str(server.server_port)+'/subarubridge-diag/dashboard', 'native-taps')
        connection = http.client.HTTPConnection('127.0.0.1', port, timeout=10)
        try:
            connection.request('GET', '/subarubridge-diag/status?run='+value['run'], headers={'X-Bridge-Preview': token})
            response = connection.getresponse()
            status = json.loads(response.read())
            assert response.status == 200 and status['touches'] == 3 and status['screensSeen'] == 4 and status['dataChecks'] == 1 and status['summarySaved'], status
        finally:
            connection.close()
        browser('refresh','http://127.0.0.1:'+str(server.server_port)+'/smartaccess/launcher/subarubridge-demo.html','automatic-refresh')
        browser('refresh','http://127.0.0.1:'+str(server.server_port)+'/smartaccess/launcher/subarubridge-demo.html','automatic-refresh-compact',640,400)
    finally:
        server.shutdown()
        server.server_close()
        worker.join(timeout=2)
        adb('forward', '--remove', 'tcp:'+str(port))


if __name__ == '__main__':
    main()
