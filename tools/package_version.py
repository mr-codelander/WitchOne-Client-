#!/usr/bin/env python3
"""Build the WitchOne 1.8.9 launcher version and distributable ZIP."""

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
    request = urllib.request.Request(
        url,
        headers={"User-Agent": "WitchOneClientBuild/1.0"}
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.loads(response.read().decode("utf-8"))


def find_app_jar(target):
    preferred = target / "MCP-1.8.9-jar-with-dependencies.jar"

    if preferred.is_file():
        return preferred

    candidates = [
        p for p in target.glob("*.jar")
        if "with-dependencies" in p.name
    ]

    if not candidates:
        candidates = [
            p for p in target.glob("*.jar")
            if p.name.startswith("MCP-")
        ]

    if not candidates:
        raise FileNotFoundError(
            "MavenMCP output JAR not found in " + str(target)
        )

    return sorted(
        candidates,
        key=lambda p: p.stat().st_size,
        reverse=True
    )[0]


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
        raise RuntimeError(
            "Invalid Maven output JAR: " + str(path)
        ) from exc

    missing = [
        entry for entry in required_entries
        if entry not in entries
    ]

    if missing:
        raise RuntimeError(
            "Incomplete Maven JAR. Missing: "
            + ", ".join(missing)
        )


def validate_log4j_libraries(libraries):
    log4j_entries = [
        library for library in libraries
        if str(library.get("name", "")).startswith(
            "org.apache.logging.log4j:"
        )
    ]

    required = (
        "org.apache.logging.log4j:log4j-api:",
        "org.apache.logging.log4j:log4j-core:",
    )

    missing = [
        prefix for prefix in required
        if not any(
            str(library.get("name", "")).startswith(prefix)
            for library in log4j_entries
        )
    ]

    if missing:
        raise RuntimeError(
            "Official Minecraft metadata is missing Log4j libraries: "
            + ", ".join(missing)
        )

    print("VERIFIED: Official Log4j libraries retained in version JSON")
    for library in log4j_entries:
        print("LOG4J:", library.get("name"))


def sha256(path):
    digest = hashlib.sha256()

    with path.open("rb") as stream:
        for chunk in iter(
            lambda: stream.read(1024 * 1024), b""
        ):
            digest.update(chunk)

    return digest.hexdigest()


def verify_file(path):
    if not path.is_file() or path.stat().st_size == 0:
        raise RuntimeError(
            "Missing or empty output: " + str(path)
        )

    print("VERIFIED:", path)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--base",
        required=True,
        type=Path
    )

    parser.add_argument(
        "--out",
        default=ROOT / "dist",
        type=Path
    )

    args = parser.parse_args()

    base = args.base.resolve()
    output = args.out.resolve()

    version_dir = output / VERSION_ID

    print("========== WITCHONE PACKAGING ==========")
    print("ROOT:", ROOT)
    print("BASE:", base)
    print("OUTPUT:", output)

    if not (base / "pom.xml").is_file():
        raise FileNotFoundError(
            "MavenMCP project not found: " + str(base)
        )

    if version_dir.exists():
        shutil.rmtree(version_dir)

    version_dir.mkdir(parents=True, exist_ok=True)

    # 1. Find and validate the full client JAR.
    app_source = find_app_jar(base / "target")
    validate_app_jar(app_source)

    app_jar = version_dir / "WitchOne_app.jar"
    shutil.copy2(app_source, app_jar)

    verify_file(app_jar)

    # 2. Download official Minecraft 1.8.9 metadata.
    print("Downloading Mojang metadata...")

    manifest = download_json(
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    )

    vanilla = next(
        (
            version
            for version in manifest["versions"]
            if version["id"] == "1.8.9"
        ),
        None
    )

    if vanilla is None:
        raise RuntimeError(
            "Minecraft 1.8.9 not found in official manifest"
        )

    metadata = download_json(vanilla["url"])

    # 3. Generate WitchOne version JSON.
    keep = [
        "time",
        "releaseTime",
        "type",
        "assets",
        "assetIndex",
        "libraries",
        "minimumLauncherVersion",
        "javaVersion",
        "logging",
        "complianceLevel"
    ]

    custom = {
        key: metadata[key]
        for key in keep
        if key in metadata
    }

    custom["id"] = VERSION_ID
    custom["mainClass"] = "witchone.bootstrap.Main"

    # IMPORTANT:
    # Do NOT remove Log4j from the official Minecraft metadata.
    # PojavLauncher needs these library entries in the version JSON
    # so it can resolve the dependencies on its launcher classpath.
    custom["libraries"] = list(custom.get("libraries", []))
    validate_log4j_libraries(custom["libraries"])

    if "minecraftArguments" in metadata:
        custom["minecraftArguments"] = metadata["minecraftArguments"]

    elif "arguments" in metadata:
        custom["arguments"] = metadata["arguments"]

    custom["type"] = "release"

    json_file = version_dir / (VERSION_ID + ".json")
    json_file.write_text(
        json.dumps(
            custom,
            indent=2,
            ensure_ascii=False
        ) + "\n",
        encoding="utf-8"
    )

    # Validate generated JSON.
    with json_file.open("r", encoding="utf-8") as file:
        generated_json = json.load(file)

    validate_log4j_libraries(generated_json.get("libraries", []))
    verify_file(json_file)

    # 4. Compile launcher bootstrap.
    bootstrap_src = (
        ROOT / "src/main/java/witchone/bootstrap/Main.java"
    )

    if not bootstrap_src.is_file():
        raise FileNotFoundError(
            "Bootstrap source not found: " + str(bootstrap_src)
        )

    classes = output / "bootstrap-classes"

    if classes.exists():
        shutil.rmtree(classes)

    classes.mkdir(parents=True, exist_ok=True)

    subprocess.run(
        [
            "javac",
            "-source", "8",
            "-target", "8",
            "-encoding", "UTF-8",
            "-d", str(classes),
            str(bootstrap_src)
        ],
        check=True
    )

    # 5. Generate manifest.
    manifest_file = output / "bootstrap-manifest.mf"

    manifest_file.write_text(
        "Manifest-Version: 1.0\n"
        "Main-Class: witchone.bootstrap.Main\n\n",
        encoding="utf-8"
    )

    # 6. Generate version JAR.
    version_jar = version_dir / (VERSION_ID + ".jar")

    subprocess.run(
        [
            "jar",
            "cfm",
            str(version_jar),
            str(manifest_file),
            "-C",
            str(classes),
            "."
        ],
        check=True
    )

    with zipfile.ZipFile(version_jar, "r") as archive:
        if (
            "witchone/bootstrap/Main.class"
            not in archive.namelist()
        ):
            raise RuntimeError(
                "Bootstrap main class missing from version JAR"
            )

    verify_file(version_jar)

    # 7. Generate installation instructions.
    readme = version_dir / "README-INSTALL.txt"

    readme.write_text(
        "WitchOne Client V1 - Minecraft Java 1.8.9\n\n"
        "Copy the entire " + VERSION_ID
        + " folder into .minecraft/versions/.\n"
        "Select WitchOne-1.8.9 in your Minecraft launcher.\n"
        "The folder must contain the JSON, version JAR "
        "and WitchOne_app.jar.\n"
        "Java 8 x64 is recommended.\n",
        encoding="utf-8"
    )

    # 8. Verify all required outputs.
    required = [
        json_file,
        version_jar,
        app_jar,
        readme
    ]

    for file in required:
        verify_file(file)

    # 9. Generate final ZIP.
    archive_path = output / "WitchOne-Client-V1.zip"

    if archive_path.exists():
        archive_path.unlink()

    with zipfile.ZipFile(
        archive_path,
        "w",
        zipfile.ZIP_DEFLATED
    ) as archive:
        for file in version_dir.rglob("*"):
            if file.is_file():
                archive.write(
                    file,
                    file.relative_to(output)
                )

    with zipfile.ZipFile(archive_path, "r") as archive:
        bad_file = archive.testzip()

        if bad_file:
            raise RuntimeError(
                "Corrupt ZIP entry: " + bad_file
            )

    verify_file(archive_path)

    # 10. Print final information.
    print()
    print("========== BUILD OUTPUTS ==========")

    print("Version JSON:", json_file)
    print("Version JAR:", version_jar)
    print("Full App JAR:", app_jar)
    print("Install ZIP:", archive_path)

    print("App SHA-256:", sha256(app_jar))
    print("Version SHA-256:", sha256(version_jar))

    print()
    print("ALL PACKAGING CHECKS PASSED!")
    print("WitchOne Client V1 is ready.")


if __name__ == "__main__":
    main()
