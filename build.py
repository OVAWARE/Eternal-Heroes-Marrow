"""Build the 26.4.1 Marrow pack and JDK 25 companion, then bootstrap both."""
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import platform
import subprocess
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parent
OUT = ROOT / 'build'
CACHE = ROOT / '.cache'
MC = '26.4.1'
META = '2e78ccd27d8b41f8450ba452a9d47689ee544578'
LIB = Path(os.environ.get('MARROW_LIB', Path.home() / '.local/share/marrow/runtimes/0.3.2/lib')).resolve()
AGENT = LIB / 'marrow-agent-core.jar'
NATIVE = LIB / {'Windows':'marrow.dll','Darwin':'libmarrow.dylib','Linux':'libmarrow.so'}[platform.system()]


def run(*args, cwd=ROOT):
    result = subprocess.run(list(map(str,args)),cwd=cwd)
    if result.returncode:
        raise SystemExit(f"{args[0]} exited with status {result.returncode}")


def fetch(spec):
    """Use Mojang's pinned manifests and check every artifact before use."""
    dest = CACHE / spec['sha1'] / spec['url'].split('/')[-1]
    if not dest.exists() or hashlib.sha1(dest.read_bytes()).hexdigest()!=spec['sha1']:
        dest.parent.mkdir(parents=True,exist_ok=True)
        with urllib.request.urlopen(spec['url'],timeout=90) as response:
            binary = response.read()
        if hashlib.sha1(binary).hexdigest()!=spec['sha1']:
            raise ValueError('Checksum mismatch for '+str(dest))
        dest.write_bytes(binary)
    return dest


def minecraft():
    manifest = fetch(dict(url=f'https://piston-meta.mojang.com/v1/packages/{META}/{MC}.json',sha1=META))
    version = json.loads(manifest.read_text())
    specs = [version['downloads']['client']]
    for lib in version['libraries']:
        if 'natives-' not in lib['name'] and 'artifact' in lib['downloads']:
            specs.append(lib['downloads']['artifact'])
    with concurrent.futures.ThreadPoolExecutor(6) as pool:
        return list(pool.map(fetch,specs))


def main():
    if not (AGENT.is_file() and NATIVE.is_file()):
        raise SystemExit('Set MARROW_LIB to the lib directory of Marrow 0.3.2')
    OUT.mkdir(exist_ok=True)
    run('marrow','test','ascendant')
    pack = OUT / 'pack.clot'
    run('marrow','fuse','--compile','ascendant','-o',pack,'--assets-dir','resources')
    run('marrow','inspect',pack)
    jars = minecraft()
    companion = OUT / 'eternal-heroes.jar'
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        tmp = Path(tmp)
        classes = tmp / 'classes'
        classes.mkdir()
        cp = os.pathsep.join(map(str,[AGENT,*jars]))
        run('javac','-proc:none','--release','25','-encoding','UTF-8','-cp',cp,'-d',classes,*sorted(ROOT.glob('host/src/**/*.java')))
        run('jar','cfm',companion,'host/MANIFEST.MF','-C',classes,'.')
        run('javac','-proc:none','-cp',cp+os.pathsep+str(companion),'-d',tmp,'host/test/Smoke.java')
        run('java','-Xss8m','--enable-native-access=ALL-UNNAMED',f'-javaagent:{companion}',
            f'-javaagent:{AGENT}',f'-Dmarrow.mc={MC}',f'-Dmarrow.dll={NATIVE}',f'-Dmarrow.clot={pack}',
            f'-Dmarrow.gamedir={tmp}','-cp',cp+os.pathsep+str(tmp),'Smoke',cwd=tmp)
    with zipfile.ZipFile(OUT/'Eternal-Heroes-Marrow.zip','w',zipfile.ZIP_DEFLATED) as z:
        for f in [companion,pack,ROOT/'README.md']:
            z.write(f,f.name)


if __name__ == '__main__':
    main()
