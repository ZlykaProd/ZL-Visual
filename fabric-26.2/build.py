"""Build the full 26.2 client. Requires Python 3.10+ and a JDK 25 on PATH."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import urllib.request
import zipfile

root = Path(__file__).resolve().parent
build = root / "build"
deps = build / "deps"
if "--offline" not in sys.argv:
    subprocess.run([sys.executable, root.parent / "ports/deps.py", deps, "fabric-26.2"], check=True)


def fabric(path, sha):
    dest = deps / path.split("/")[-1]
    if not dest.exists() and "--offline" not in sys.argv:
        with urllib.request.urlopen("https://maven.fabricmc.net/net/fabricmc/" + path, timeout=90) as r:
            data = r.read()
        if hashlib.sha256(data).hexdigest() != sha:
            raise ValueError(path)
        dest.write_bytes(data)
    if hashlib.sha256(dest.read_bytes()).hexdigest() != sha:
        raise ValueError(dest)
    return dest


loader = fabric("fabric-loader/0.20.1/fabric-loader-0.20.1.jar",
                "d0c5a082e07410aaff9de7ab196aa6b4236002870f9ba3ad5c1260fcce5110ad")
api = fabric("fabric-api/fabric-api/0.161.2+26.2/fabric-api-0.161.2+26.2.jar",
             "4bedc5106b3d27aa77f55a2c496249279e8051ce206935a7e30dba2c9bac040f")
cp = [loader, api, deps / "262.jar", deps / "lib262/*"]
with zipfile.ZipFile(api) as z:
    for mod in json.loads(z.read("fabric.mod.json"))["jars"]:
        part = deps / Path(mod["file"]).name
        part.write_bytes(z.read(mod["file"]))
        cp.append(part)

out = build / "classes"
if out.exists():
    shutil.rmtree(out)
src = root / "src/main"
shutil.copytree(root.parent / "src/main/resources", out)
shutil.copytree(src / "resources", out, dirs_exist_ok=True)
subprocess.run(["javac", "-proc:none", "--release", "25", "-encoding", "UTF-8",
                "-cp", os.pathsep.join(map(str, cp)), "-d", out,
                *sorted((src / "java").rglob("*.java"))], check=True)
version = json.loads((out / "fabric.mod.json").read_text(encoding="utf-8"))["version"]
target = build / ("ZL-Visuals-" + version.replace("+", "-") + ".jar")
with zipfile.ZipFile(target, "w") as archive:
    for f in sorted(out.rglob("*")):
        if f.is_file():
            info = zipfile.ZipInfo(f.relative_to(out).as_posix())
            archive.writestr(info, f.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
print(target, hashlib.sha256(target.read_bytes()).hexdigest())
