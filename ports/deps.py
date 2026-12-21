"""Populate a private build directory. Never commit or distribute Minecraft itself."""
import concurrent.futures
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import urllib.request

root = Path(sys.argv[1]).resolve()
root.mkdir(parents=True, exist_ok=True)

def get(url):
    if not url.startswith("https://"):
        raise ValueError(url)
    with urllib.request.urlopen(url, timeout=100) as response:
        return response.read()

def fetch(url, name, digest):
    path = root / name
    path.parent.mkdir(parents=True, exist_ok=True)
    checksum = hashlib.sha256 if len(digest) == 64 else hashlib.sha1
    if path.exists() and checksum(path.read_bytes()).hexdigest() == digest:
        return path
    data = get(url)
    if checksum(data).hexdigest() != digest:
        raise ValueError(f"Checksum mismatch: {path.name}")
    path.write_bytes(data)
    return path

def game(version, client):
    entry = next(v for v in manifest["versions"] if v["id"] == version)
    meta = json.loads(fetch(entry["url"], version+".json", entry["sha1"]).read_bytes())
    for key, name in [("client",client),("client_mappings","moj.txt")]:
        if key == "client_mappings" and version != "1.21.11":
            continue
        d = meta["downloads"][key]
        fetch(d["url"],name,d["sha1"])
    return meta

manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
targets = set(sys.argv[2:] or ['fabric-26.2','fabric-26.3','forge-1.21.11'])
unknown = targets - {'fabric-26.2','fabric-26.3','forge-1.21.11'}
if unknown:
    raise SystemExit(f"Unknown targets: {sorted(unknown)}")

def fabric_deps(version, jar, directory):
    meta = game(version, jar)
    libs = [a["downloads"]["artifact"] for a in meta["libraries"] if "natives-" not in a["name"]]
    fabric = json.loads(get(f"https://meta.fabricmc.net/v2/versions/loader/{version}/0.20.1"))
    for dep in fabric["launcherMeta"]["libraries"]["common"]:
        group, name, release = dep["name"].split(":")
        url = dep["url"] + group.replace(".","/")+f"/{name}/{release}/{name}-{release}.jar"
        libs.append({"url":url,"sha1":dep["sha1"]})

    def library(a):
        fetch(a["url"], directory+"/"+a["url"].split("/")[-1], a["sha1"])

    with concurrent.futures.ThreadPoolExecutor(6) as pool:
        list(pool.map(library,libs))

if 'fabric-26.2' in targets:
    fabric_deps("26.2","262.jar","lib262")
if targets & {'fabric-26.3','forge-1.21.11'}:
    fabric_deps("26.3","26.jar","lib")
if 'forge-1.21.11' in targets:
    game("1.21.11","121.jar")
    maven = "https://maven.minecraftforge.net/net/minecraftforge/"
    fetch(maven+"javafmllanguage/1.21.11-61.2.6/javafmllanguage-1.21.11-61.2.6.jar",
          "fml.jar","8fab3605a58d3087a18077a90ffee8b8c10db94b6715815f96b020a27116c624")
    fetch(maven+"ForgeAutoRenamingTool/1.0.8/ForgeAutoRenamingTool-1.0.8-all.jar",
          "fart.jar","ffe441c5a1f77baa04fcd5c40fe477a66b2512f6b7ccff75365e8e2d28032430")
    subprocess.run(["java","-Xmx2G","-jar","fart.jar","--input","121.jar","--output","mapped.jar",
                    "--names","moj.txt","--ann-fix","--ids-fix","--src-fix","--record-fix",
                    "--strip-sigs","--reverse","--threads","4"],cwd=root,check=True)
