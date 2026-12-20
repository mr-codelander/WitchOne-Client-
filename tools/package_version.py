#!/usr/bin/env python3
"""Create the CM-style version folder: tiny version JAR + full app JAR + version JSON."""
from pathlib import Path
import argparse
import hashlib
import json
import shutil
import subprocess
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
VERSION_ID = "WitchOne-1.8.9"


def download_json(url):
    request = urllib.request.Request(url, headers={"User-Agent": "WitchOneClientBuild/1.0"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.loads(response.read().decode("utf-8"))


def find_app_jar(target):
    preferred = target / "MCP-1.8.9-jar-with-dependencies.jar"
    if preferred.is_file():
        return preferred
    candidates = [p for p in target.glob("*.jar") if "with-dependencies" in p.name]
    if not candidates:
        candidates = [p for p in target.glob("*.jar") if p.name.startswith("MCP-")]
    if not candidates:
        raise FileNotFoundError("MavenMCP output JAR not found in " + str(target))
    return sorted(candidates, key=lambda p: p.stat().st_size, reverse=True)[0]


def validate_app_jar(path):
    required_entries = (
        "net/minecraft/client/main/Main.class",
        "witchone/core/WitchOneClient.class",
        "witchone/gui/WitchOneMainMenu.class",
        "assets/witchone/textures/gui/mainmenu.png",
        "org/apache/logging/log4j/LogManager.class",
        "org/apache/logging/log4j/core/LoggerContext.class",
    )
    try:
        with zipfile.ZipFile(path, "r") as archive:
            entries = set(archive.namelist())
    except (OSError, zipfile.BadZipFile) as exc:
        raise RuntimeError("The Maven output is not a readable JAR: " + str(path)) from exc

    missing = [entry for entry in required_entries if entry not in entries]
    if missing:
        raise RuntimeError(
            "The selected Maven JAR is incomplete. Missing entries: " + ", ".join(missing)
        )


def sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", required=True, type=Path)
    parser.add_argument("--out", default=ROOT / "dist", type=Path)
    args = parser.parse_args()
    base = args.base.resolve()
    output = args.out.resolve()
    version_dir = output / VERSION_ID
    if version_dir.exists():
        shutil.rmtree(version_dir)
    version_dir.mkdir(parents=True, exist_ok=True)

    app_source = find_app_jar(base / "target")
    validate_app_jar(app_source)
    shutil.copy2(app_source, version_dir / "WitchOne_app.jar")

    # Generate the custom launcher-facing metadata from Mojang's official 1.8.9 metadata.
    manifest = download_json("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")
    vanilla = next((v for v in manifest["versions"] if v["id"] == "1.8.9"), None)
    if vanilla is None:
        raise RuntimeError("Official Mojang version manifest did not contain 1.8.9")
    metadata = download_json(vanilla["url"])
    keep = ["time", "releaseTime", "type", "assets", "assetIndex", "libraries",
            "minimumLauncherVersion", "javaVersion", "logging", "complianceLevel"]
    custom = {key: metadata[key] for key in keep if key in metadata}
    custom["id"] = VERSION_ID
    custom["mainClass"] = "witchone.bootstrap.Main"

    # The fat client JAR already embeds the upgraded Log4j from the patched Maven POM.
    # Remove Mojang 1.8.9's beta Log4j entries from the launcher's parent classpath,
    # otherwise parent-first class loading can silently pick the vulnerable old copy.
    custom["libraries"] = [
        library for library in custom.get("libraries", [])
        if not str(library.get("name", "")).startswith("org.apache.logging.log4j:")
    ]
    if "minecraftArguments" in metadata:
        custom["minecraftArguments"] = metadata["minecraftArguments"]
    elif "arguments" in metadata:
        custom["arguments"] = metadata["arguments"]
    custom["type"] = "release"
    (version_dir / (VERSION_ID + ".json")).write_text(
        json.dumps(custom, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    bootstrap_src = ROOT / "src/main/java/witchone/bootstrap/Main.java"
    classes = output / "bootstrap-classes"
    classes.mkdir(parents=True, exist_ok=True)
    subprocess.run(["javac", "-source", "8", "-target", "8", "-encoding", "UTF-8",
                    "-d", str(classes), str(bootstrap_src)], check=True)
    manifest_file = output / "bootstrap-manifest.mf"
    manifest_file.write_text("Manifest-Version: 1.0\nMain-Class: witchone.bootstrap.Main\n\n", encoding="utf-8")
    version_jar = version_dir / (VERSION_ID + ".jar")
    subprocess.run(["jar", "cfm", str(version_jar), str(manifest_file), "-C", str(classes), "."], check=True)
    with zipfile.ZipFile(version_jar, "r") as archive:
        if "witchone/bootstrap/Main.class" not in archive.namelist():
            raise RuntimeError("The generated version JAR is missing its bootstrap main class.")

    (version_dir / "README-INSTALL.txt").write_text(
        "WitchOne Client V1 - Minecraft Java 1.8.9\n\n"
        "Copy the entire " + VERSION_ID + " folder into .minecraft/versions/.\n"
        "Select the WitchOne-1.8.9 version in your existing Minecraft launcher.\n"
        "The folder must contain the JSON, version JAR and WitchOne_app.jar.\n"
        "Java 8 x64 is recommended for Minecraft 1.8.9.\n",
        encoding="utf-8")

    print("App JAR:", version_dir / "WitchOne_app.jar")
    print("Version JAR:", version_jar)
    print("Version JSON:", version_dir / (VERSION_ID + ".json"))
    print("App SHA-256:", sha256(version_dir / "WitchOne_app.jar"))
    print("Version SHA-256:", sha256(version_jar))

    archive = output / "WitchOne-Client-V1.zip"
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED) as zf:
        for file in version_dir.rglob("*"):
            if file.is_file():
                zf.write(file, file.relative_to(output))
    print("Install archive:", archive)


if __name__ == "__main__":
    main()
