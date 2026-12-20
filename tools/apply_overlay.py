#!/usr/bin/env python3
"""Apply WitchOne sources and minimal hooks to a clean MavenMCP 1.8.9 checkout."""
from pathlib import Path
import argparse
import shutil
import sys


def find_method_body(source: str, method_token: str):
    start = source.find(method_token)
    if start < 0:
        raise RuntimeError(f"Method signature not found: {method_token}")
    brace = source.find("{", start)
    if brace < 0:
        raise RuntimeError(f"Opening brace not found after: {method_token}")
    depth = 0
    i = brace
    state = "code"
    while i < len(source):
        c = source[i]
        n = source[i + 1] if i + 1 < len(source) else ""
        if state == "code":
            if c == '"': state = "string"
            elif c == "'": state = "char"
            elif c == "/" and n == "/": state = "line_comment"; i += 1
            elif c == "/" and n == "*": state = "block_comment"; i += 1
            elif c == "{": depth += 1
            elif c == "}":
                depth -= 1
                if depth == 0:
                    return brace, i
        elif state == "string":
            if c == "\\": i += 1
            elif c == '"': state = "code"
        elif state == "char":
            if c == "\\": i += 1
            elif c == "'": state = "code"
        elif state == "line_comment":
            if c == "\n": state = "code"
        elif state == "block_comment":
            if c == "*" and n == "/": state = "code"; i += 1
        i += 1
    raise RuntimeError(f"Could not parse method body: {method_token}")


def inject_at_start(path: Path, token: str, code: str):
    source = path.read_text(encoding="utf-8")
    if code.strip() in source:
        return
    brace, _ = find_method_body(source, token)
    source = source[:brace + 1] + "\n        " + code + "\n" + source[brace + 1:]
    path.write_text(source, encoding="utf-8")


def inject_at_end(path: Path, token: str, code: str):
    source = path.read_text(encoding="utf-8")
    if code.strip() in source:
        return
    _, close = find_method_body(source, token)
    source = source[:close] + "\n        " + code + "\n    " + source[close:]
    path.write_text(source, encoding="utf-8")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", required=True, type=Path)
    parser.add_argument("--project", default=Path(__file__).resolve().parents[1], type=Path)
    args = parser.parse_args()

    base = args.base.resolve()
    project = args.project.resolve()
    java_root = base / "src/main/java"
    resource_root = base / "src/main/resources"
    if not (java_root / "net/minecraft/client/Minecraft.java").is_file():
        raise SystemExit("The selected base is not the expected MavenMCP 1.8.9 source tree.")

    # Copy only WitchOne's own source and resources; no CM bytecode is copied.
    overlay_java = project / "src/main/java/witchone"
    shutil.copytree(overlay_java, java_root / "witchone", dirs_exist_ok=True)
    overlay_resources = project / "src/main/resources/assets/witchone"
    shutil.copytree(overlay_resources, resource_root / "assets/witchone", dirs_exist_ok=True)
    pack_icon = project / "src/main/resources/pack.png"
    if pack_icon.is_file():
        shutil.copy2(pack_icon, resource_root / "pack.png")

    minecraft = java_root / "net/minecraft/client/Minecraft.java"
    source = minecraft.read_text(encoding="utf-8")
    # Replace every construction, including the first menu shown during startup.
    # Replacing only the null-screen fallback misses Minecraft's initial menu creation.
    if "new GuiMainMenu()" not in source and "new witchone.gui.WitchOneMainMenu()" not in source:
        raise SystemExit("Could not find vanilla GuiMainMenu construction points in Minecraft.java")
    source = source.replace("new GuiMainMenu()", "new witchone.gui.WitchOneMainMenu()")
    vanilla_menu_guard = "if (guiScreenIn instanceof GuiMainMenu)"
    witchone_menu_guard = (
        "if (guiScreenIn instanceof GuiMainMenu || "
        "guiScreenIn instanceof witchone.gui.WitchOneMainMenu)"
    )
    if vanilla_menu_guard not in source and witchone_menu_guard not in source:
        raise SystemExit("Could not find Minecraft.displayGuiScreen main-menu type check.")
    source = source.replace(vanilla_menu_guard, witchone_menu_guard)
    minecraft.write_text(source, encoding="utf-8")

    # Tick, HUD and end-of-frame hooks. Fail loudly if upstream signatures change.
    inject_at_start(minecraft, "void runTick()", "witchone.core.WitchOneClient.tick(this);")
    inject_at_start(
        minecraft, "void clickMouse()",
        "if (witchone.core.WitchOneClient.isFreecamActive()) return; witchone.core.WitchOneClient.recordLeftClick();"
    )
    inject_at_start(
        minecraft, "void rightClickMouse()",
        "if (witchone.core.WitchOneClient.isFreecamActive()) return; witchone.core.WitchOneClient.recordRightClick();"
    )
    movement_input = java_root / "net/minecraft/util/MovementInputFromOptions.java"
    inject_at_end(
        movement_input, "void updatePlayerMoveState()",
        "witchone.core.WitchOneClient.suppressMovementInput(this);"
    )
    gui_ingame = java_root / "net/minecraft/client/gui/GuiIngame.java"
    inject_at_end(gui_ingame, "void renderGameOverlay(float partialTicks)",
                  "witchone.core.WitchOneClient.renderHud(partialTicks);")
    entity_renderer = java_root / "net/minecraft/client/renderer/EntityRenderer.java"
    # Blend the previous world frame before first-person hand and HUD rendering,
    # preventing blur trails on chat, menus, and the client's HUD widgets.
    inject_at_end(entity_renderer, "void renderWorld(float partialTicks, long finishTimeNano)",
                  "witchone.core.WitchOneClient.renderMotionBlur();")

    # Keep the old 1.8.9-era project buildable while replacing the vulnerable beta Log4j.
    pom = base / "pom.xml"
    if pom.is_file():
        pom_text = pom.read_text(encoding="utf-8")
        old_log4j = "<version>2.0-beta9</version>"
        if old_log4j in pom_text:
            pom_text = pom_text.replace(old_log4j, "<version>2.17.2</version>")
        elif "<version>2.17.2</version>" not in pom_text:
            raise SystemExit("MavenMCP Log4j dependency version was not recognized; refusing an unsafe build.")
        pom.write_text(pom_text, encoding="utf-8")

    print("WitchOne source overlay applied.")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"[WitchOne overlay error] {exc}", file=sys.stderr)
        raise
