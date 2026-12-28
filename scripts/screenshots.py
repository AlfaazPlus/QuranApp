#!/usr/bin/env python3
"""Interactively capture, crop, and frame QuranApp screenshots.

Requires adb and Pillow. Captions from screenshots.json are saved to mapping.json for later use.

  python3 scripts/screenshots.py
  python3 scripts/screenshots.py --only 3 9
"""

from __future__ import annotations

import argparse
import io
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw, ImageStat
except ImportError:
    sys.exit("Pillow is required: python3 -m pip install Pillow")

ROOT = Path(__file__).resolve().parent.parent
CONFIG = Path(__file__).with_suffix(".json")
WIDTH = 1440
APP_PACKAGE = "com.quranapp.android"

RECT = r"\[(-?\d+),\s*(-?\d+)\]\[(-?\d+),\s*(-?\d+)\]"
INSET_TYPES = {
    "statusBars": "status",
    "ITYPE_STATUS_BAR": "status",
    "navigationBars": "navigation",
    "ITYPE_NAVIGATION_BAR": "navigation",
    "displayCutout": "cutout",
    "ITYPE_DISPLAY_CUTOUT": "cutout",
    "ime": "ime",
    "ITYPE_IME": "ime",
}


def adb(serial: str | None, *args: str, binary: bool = False):
    command = ["adb"]

    if serial:
        command += ["-s", serial]

    command += list(args)
    result = subprocess.run(command, capture_output=True, timeout=30)

    if result.returncode:
        error = (result.stderr or result.stdout).decode("utf-8", errors="replace").strip()
        raise RuntimeError(error or f"adb command failed: {' '.join(args)}")

    return result.stdout if binary else result.stdout.decode("utf-8", errors="replace")


def select_device(requested: str | None) -> str:
    if not shutil.which("adb"):
        raise RuntimeError("adb was not found. Install Android platform-tools and add adb to PATH.")

    output = adb(None, "devices")
    devices = {}

    for line in output.splitlines()[1:]:
        parts = line.split()

        if len(parts) >= 2:
            devices[parts[0]] = parts[1]

    requested = requested or os.environ.get("ANDROID_SERIAL")

    if requested:
        if devices.get(requested) != "device":
            raise RuntimeError(f"Device {requested} is not available ({devices.get(requested, 'not connected')}).")

        return requested

    ready = [serial for serial, state in devices.items() if state == "device"]

    if len(ready) == 1:
        return ready[0]

    if not ready:
        details = ", ".join(f"{serial}: {state}" for serial, state in devices.items())
        raise RuntimeError("No Android device connected." + (f" ({details})" if details else ""))

    raise RuntimeError("Multiple devices connected. Select one with --serial:\n  " + "\n  ".join(ready))


def parse_insets(display_dump: str) -> tuple[list[tuple[int, int, int, int]], bool, bool]:
    """Return visible system-bar rectangles, whether inset data exists, and keyboard visibility."""
    # Use only the default display on devices with multiple screens.
    sections = re.split(r"(?m)^\s*Display:\s*mDisplayId=", display_dump)

    if len(sections) > 1:
        display_dump = next((s for s in sections[1:] if s.startswith("0 ")), sections[1])

    bars = set()
    found = False
    keyboard = False

    for line in display_dump.splitlines():
        if "InsetsSource" not in line:
            continue

        kind_match = re.search(r"\bm?type=(\w+)", line, re.IGNORECASE)
        frame_match = re.search(r"\b(?:mFrame|frame)=" + RECT, line)

        if not kind_match or not frame_match:
            continue

        kind = INSET_TYPES.get(kind_match.group(1))

        if not kind:
            continue

        found = True
        visible = re.search(r"\b(?:mVisible|visible)=(true|false)", line)

        if visible and visible.group(1) == "false":
            continue

        rect = tuple(map(int, frame_match.groups()))

        if rect[2] <= rect[0] or rect[3] <= rect[1]:
            continue

        if kind == "ime":
            keyboard = True
        else:
            bars.add(rect)

    return sorted(bars), found, keyboard


def legacy_bars(windows_dump: str) -> tuple[list[tuple[int, int, int, int]], bool]:
    bars = []
    found = False

    for block in re.split(r"(?m)^\s*Window #\d+\s+", windows_dump)[1:]:
        header = block.splitlines()[0]

        if not re.search(r"\s(?:StatusBar|NavigationBar|NavigationBar0|NavigationBar2)\s", header + " "):
            # Window headers end with the name on some Android versions.
            if not re.search(r"\s(?:StatusBar|NavigationBar)\}", header):
                continue

        match = re.search(r"(?:\bmFrame|\bframe)=" + RECT, block)

        if not match:
            continue

        found = True

        if re.search(r"\bisVisible=false|\bmViewVisibility=0x8|\bmViewVisibility=0x4", block):
            continue

        if "mHasSurface=false" in block:
            continue

        bars.append(tuple(map(int, match.groups())))

    return bars, found


def crop_bounds(size: tuple[int, int], bars: list[tuple[int, int, int, int]]) -> list[int]:
    width, height = size
    left, top, right, bottom = 0, 0, width, height

    for x1, y1, x2, y2 in bars:
        w, h = x2 - x1, y2 - y1

        if w <= 0 or h <= 0:
            continue

        if y1 <= 0 and h < height * 0.2 and w > h:
            top = max(top, y2)
        elif y2 >= height and h < height * 0.2 and w > h:
            bottom = min(bottom, y1)
        elif x1 <= 0 and w < width * 0.2 and h > w:
            left = max(left, x2)
        elif x2 >= width and w < width * 0.2 and h > w:
            right = min(right, x1)

    return [left, top, right, bottom]


def detect_crop(serial: str, size: tuple[int, int], display_dump: str) -> tuple[list[int], list[str]]:
    bars, found, _ = parse_insets(display_dump)
    warnings = []

    if not found:
        bars, found = legacy_bars(adb(serial, "shell", "dumpsys", "window", "windows"))

    if not found:
        warnings.append("Could not detect system bars; the screenshot was not cropped.")

    # Screenshot dimensions can differ from the logical display dimensions.
    display = re.search(r"\bcur=(\d+)x(\d+)", display_dump)

    if display:
        dw, dh = map(int, display.groups())

        if dw and dh and (dw, dh) != size:
            sx, sy = size[0] / dw, size[1] / dh
            bars = [
                (round(x1 * sx), round(y1 * sy), round(x2 * sx), round(y2 * sy))
                for x1, y1, x2, y2 in bars
            ]

    return crop_bounds(size, bars), warnings


def rounded_mask(width: int, height: int, radius: int) -> Image.Image:
    # Supersample the mask for smooth rounded corners.
    mask = Image.new("L", (width * 2, height * 2), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0, 0, width * 2 - 1, height * 2 - 1),
        radius=radius * 2,
        fill=255,
    )

    return mask.resize((width, height), Image.Resampling.LANCZOS)


def render(raw: Image.Image, crop: list[int]) -> Image.Image:
    screen = raw.convert("RGB").crop(tuple(crop))
    border = 28
    radius = 100

    sw = WIDTH - 2 * border
    sh = max(1, round(screen.height * sw / screen.width))

    if sh + 2 * border > 3840:
        sh = 3840 - 2 * border
        sw = max(1, round(screen.width * sh / screen.height))

    screen = screen.resize((sw, sh), Image.Resampling.LANCZOS)
    fw = sw + 2 * border
    fh = sh + 2 * border
    canvas = Image.new("RGBA", (fw, fh), (0, 0, 0, 255))
    canvas.paste(screen, (border, border), rounded_mask(sw, sh, radius))
    canvas.putalpha(rounded_mask(fw, fh, radius + border))

    return canvas


def atomic_image(image: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temp = path.with_name(f".{path.stem}.tmp{path.suffix}")
    save_kwargs = {"optimize": True, "compress_level": 9} if path.suffix.lower() == ".png" else {}

    try:
        image.save(temp, **save_kwargs)
        temp.replace(path)
    finally:
        temp.unlink(missing_ok=True)


def atomic_json(data: dict, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temp = path.with_name(f".{path.name}.tmp")

    try:
        temp.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
        temp.replace(path)
    finally:
        temp.unlink(missing_ok=True)


def image_path(output: Path, shot: dict) -> Path:
    return output / f"{shot['id']}.png"


def capture(serial: str, shot: dict, no_crop: bool) -> tuple[Image.Image, list[int], list[str]]:
    warnings = []
    focus_dump = adb(serial, "shell", "dumpsys", "window")
    focus_match = re.search(r"mCurrentFocus=(.+)", focus_dump)
    focus = focus_match.group(1).strip() if focus_match else ""
    in_app = bool(re.search(r"(?<![\w.])" + re.escape(APP_PACKAGE) + r"(?:\.debug)?(?![\w.])", focus))

    if not in_app and not shot.get("allow_launcher", False):
        warnings.append(f"QuranApp does not appear to be in the foreground ({focus or 'unknown window'}).")

    if "NotificationShade" in focus or "Keyguard" in focus:
        if shot.get("allow_launcher", False):
            warnings.append("The lock screen or notification panel appears to be open.")

    display_dump = adb(serial, "shell", "dumpsys", "window", "displays")
    data = adb(serial, "exec-out", "screencap", "-p", binary=True)

    try:
        image = Image.open(io.BytesIO(data))
        image.load()
        image = image.convert("RGB")
    except Exception as exc:
        raise RuntimeError(f"Could not read the device screenshot: {exc}") from exc

    if no_crop:
        crop = [0, 0, image.width, image.height]
    else:
        crop, crop_warnings = detect_crop(serial, image.size, display_dump)
        warnings.extend(crop_warnings)

    _, _, keyboard = parse_insets(display_dump)

    if keyboard:
        warnings.append("The on-screen keyboard is visible.")

    if max(ImageStat.Stat(image.crop(tuple(crop))).stddev) < 3:
        warnings.append("The screenshot appears to be blank.")

    return image, crop, warnings


def save_capture(output: Path, shot: dict, image: Image.Image, crop: list[int]) -> Path:
    path = image_path(output, shot)
    atomic_image(render(image, crop), path)

    return path


def save_mapping(output: Path, shots: list[dict]) -> None:
    mapping = []

    for shot in shots:
        path = image_path(output, shot)

        if not path.exists():
            continue

        mapping.append({
            "id": shot["id"],
            "name": shot["name"],
            "title": shot["title"],
            "description": shot.get("subtitle", ""),
            "image": path.relative_to(output).as_posix(),
        })

    if mapping:
        atomic_json({"screenshots": mapping}, output / "mapping.json")


def select_shots(shots: list[dict], selectors: list[str] | None) -> list[dict]:
    if not selectors:
        return shots

    selected = []

    for selector in selectors:
        match = None

        for index, shot in enumerate(shots, 1):
            aliases = {str(index), shot["id"], shot["id"].split("-", 1)[-1]}

            if selector in aliases:
                match = shot
                break

        if match is None:
            raise RuntimeError(f"Unknown screenshot: {selector}. Use --list to see available screenshots.")

        if match not in selected:
            selected.append(match)

    return selected


def interactive(
    serial: str,
    shots: list[dict],
    output: Path,
    no_crop: bool,
    all_shots: list[dict],
    start: int = 0,
) -> None:
    print(f"Connected to {serial}.")
    print("Open each screen on the device, then press Enter.")
    print("Controls: Enter = capture/recapture | s = skip/keep existing | b = back | number = go to screen | q = quit\n")
    index = start

    while index < len(shots):
        shot = shots[index]
        existing = " (already saved; Enter replaces it)" if image_path(output, shot).exists() else ""
        print(f"[{all_shots.index(shot) + 1}/{len(all_shots)}] {shot['name']}{existing}")
        print(f"  {shot['title']} — {shot.get('subtitle', '')}")

        try:
            command = input("  > ").strip().lower()
        except EOFError:
            print()
            break

        if command in ("q", "quit"):
            break

        if command in ("s", "skip"):
            index += 1
            print()
            continue

        if command in ("b", "back"):
            if index > 0:
                index -= 1
            else:
                print("  This is the first screenshot.")

            print()
            continue

        if command:
            try:
                target = select_shots(all_shots, [command])[0]

                if target not in shots:
                    target = None
            except RuntimeError:
                target = None

            if target is not None:
                index = shots.index(target)
            else:
                print("  Unknown command. Use Enter, s, b, a screen number, or q.")

            print()
            continue

        try:
            image, crop, warnings = capture(serial, shot, no_crop)

            if warnings:
                for warning in warnings:
                    print(f"  Warning: {warning}")

                try:
                    keep = input("  Save this screenshot anyway? [y/N] ").strip().lower()
                except EOFError:
                    break

                if keep not in ("y", "yes"):
                    print("  Discarded. Adjust the device and try again.\n")
                    continue

            path = save_capture(output, shot, image, crop)
            save_mapping(output, all_shots)
            print(f"  Saved {path}\n")
            index += 1
        except (RuntimeError, OSError, ValueError, subprocess.TimeoutExpired) as exc:
            print(f"  Error: {exc}\n  Fix the problem and press Enter to retry.\n")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("-s", "--serial", help="ADB device serial when multiple devices are connected")
    parser.add_argument("--only", nargs="+", metavar="SCREEN", help="Capture or retake selected screens by number or ID")
    parser.add_argument("--all", action="store_true", help="Retake all screenshots, including previously saved ones")
    parser.add_argument("--list", action="store_true", help="List screenshots and their saved status")
    parser.add_argument("--no-crop", action="store_true", help="Keep the status and navigation bars")
    parser.add_argument("--locale", help="Optional locale subdirectory under --output (e.g. ar, fr-FR)")
    parser.add_argument("--output", type=Path, default=ROOT / "repo_assets" / "screenshots", help="Output directory")
    args = parser.parse_args()

    try:
        shots = json.loads(CONFIG.read_text(encoding="utf-8"))
        ids = [shot["id"] for shot in shots]

        if len(set(ids)) != len(ids) or any(not re.fullmatch(r"[a-z0-9][a-z0-9-]*", name) for name in ids):
            raise RuntimeError("Screenshot IDs must be unique lowercase names containing letters, numbers, and hyphens.")

        selected = select_shots(shots, args.only)
        output = args.output.expanduser().resolve()

        if args.locale:
            output = output / args.locale

        if args.list:
            for index, shot in enumerate(shots, 1):
                status = "saved" if image_path(output, shot).exists() else "missing"
                print(f"{index:2}. {shot['id']:<22} {status:<8} {shot['title']}")

            return 0

        start = 0

        if not args.only and not args.all:
            start = next(
                (i for i, shot in enumerate(selected) if not image_path(output, shot).exists()),
                0,
            )

        serial = select_device(args.serial)

        try:
            interactive(serial, selected, output, args.no_crop, shots, start)
        except KeyboardInterrupt:
            print("\nStopped. Saved screenshots are kept.")

        save_mapping(output, shots)

        return 0
    except (RuntimeError, OSError, ValueError, KeyError, subprocess.TimeoutExpired) as exc:
        print(f"Error: {exc}", file=sys.stderr)

        return 1


if __name__ == "__main__":
    sys.exit(main())
