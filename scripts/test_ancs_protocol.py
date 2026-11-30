"""Run the original Android ANCS codec/state regressions using JDK 17 only."""
from pathlib import Path
import subprocess
import tempfile

root=Path(__file__).resolve().parents[1]
package=Path('org/mlpi/pixelprobe/starlink')
sources=[root/'android/src/main/java'/package/(name+'.java') for name in ('AncsCodec','AncsState')]
sources.append(root/'tests/java'/package/'AncsProtocolChecks.java')
with tempfile.TemporaryDirectory(prefix='subarubridge-ancs-') as output:
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-d',output,*map(str,sources)],check=True)
    subprocess.run(['java','-cp',output,'org.mlpi.pixelprobe.starlink.AncsProtocolChecks'],check=True)
