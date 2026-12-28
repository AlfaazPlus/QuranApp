#!/usr/bin/env python3
"""Generate localized Play Store screenshots from captured transparent screenshots.

  python3 scripts/play_screenshots.py
  python3 scripts/play_screenshots.py 1 7
  python3 scripts/play_screenshots.py 01-home 09-guidance
  python3 scripts/play_screenshots.py --all
  python3 scripts/play_screenshots.py --locale fr-FR --all
  python3 scripts/play_screenshots.py --all-locales
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

from screenshots import ROOT, atomic_image

SCRIPTS = Path(__file__).resolve().parent
DEFAULT_FONT = SCRIPTS / "fonts" / "Archivo.ttf"
STRINGS_FILE = SCRIPTS / "graphics_strings.json"
DEFAULT_LOCALE = "en-US"
WIDTH, HEIGHT = 1440, 2560
BACKGROUND = "#bdbdbd"
TEXT_COLOR = "#000000"


def load_strings() -> dict:
    return json.loads(STRINGS_FILE.read_text(encoding="utf-8"))


def resolve_font_path(locale_data: dict) -> Path:
    custom = locale_data.get("font")

    if not custom:
        return DEFAULT_FONT

    path = Path(custom)
    return path if path.is_absolute() else SCRIPTS / path


def font(size: int, weight: int, width: int, font_path: Path = DEFAULT_FONT) -> ImageFont.FreeTypeFont:
    result = ImageFont.truetype(str(font_path), size)

    try:
        axes = result.get_variation_axes()
    except OSError:
        axes = []

    if axes:
        values = {b"Weight": weight, b"Width": width}
        result.set_variation_by_axes([
            values.get(axis["name"], axis["default"]) for axis in axes
        ])

    return result


def fitted_font(
    draw: ImageDraw.ImageDraw,
    text: str,
    size: int,
    weight: int,
    width: int,
    max_width: int,
    font_path: Path = DEFAULT_FONT,
) -> ImageFont.FreeTypeFont:
    result = font(size, weight, width, font_path)

    while draw.textlength(text, font=result) > max_width and size > 36:
        size -= 2
        result = font(size, weight, width, font_path)

    return result


def add_shadow(canvas: Image.Image, image: Image.Image, x: int, y: int, scale: float = 1.0) -> None:
    alpha = image.getchannel("A")

    ambient = Image.new("L", canvas.size, 0)
    ambient.paste(alpha.point(lambda a: a * 88 // 255), (x, y + round(18 * scale)))
    ambient = ambient.filter(ImageFilter.GaussianBlur(round(30 * scale)))
    ambient_layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ambient_layer.putalpha(ambient)
    canvas.alpha_composite(ambient_layer)

    contact = Image.new("L", canvas.size, 0)
    contact.paste(alpha.point(lambda a: a * 48 // 255), (x, y + round(8 * scale)))
    contact = contact.filter(ImageFilter.GaussianBlur(round(9 * scale)))
    contact_layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    contact_layer.putalpha(contact)
    canvas.alpha_composite(contact_layer)

    canvas.alpha_composite(image, (x, y))


def resolve_input_dir(base_input: Path, locale: str) -> Path:
    localized = base_input / locale

    if (localized / "mapping.json").is_file():
        return localized

    return base_input


def load_screenshot_map(input_dir: Path) -> dict[str, Path]:
    mapping = json.loads((input_dir / "mapping.json").read_text(encoding="utf-8"))
    return {entry["id"]: input_dir / entry["image"] for entry in mapping["screenshots"]}


def resolve_screenshot(shot_id: str, localized_dir: Path, fallback_dir: Path) -> Path | None:
    for directory in (localized_dir, fallback_dir):
        mapping_path = directory / "mapping.json"

        if not mapping_path.is_file():
            continue

        images = load_screenshot_map(directory)
        candidate = images.get(shot_id)

        if candidate and candidate.is_file():
            return candidate

    return None


def render(
    source: Path,
    title: str,
    subtitle: str,
    font_path: Path = DEFAULT_FONT,
    rtl: bool = False,
) -> Image.Image:
    canvas = Image.new("RGBA", (WIDTH, HEIGHT), BACKGROUND)
    draw = ImageDraw.Draw(canvas)
    direction = "rtl" if rtl else None

    title_font = fitted_font(draw, title, 124, 750, 85, WIDTH - 120, font_path)
    subtitle_font = fitted_font(draw, subtitle, 76, 400, 100, WIDTH - 140, font_path)

    draw.text((WIDTH // 2, 208), title, font=title_font, fill=TEXT_COLOR, anchor="ms", direction=direction)
    draw.text((WIDTH // 2, 316), subtitle, font=subtitle_font, fill=TEXT_COLOR, anchor="ms", direction=direction)

    with Image.open(source) as image:
        screen = image.convert("RGBA")

    screen_width = 1190
    screen_height = round(screen.height * screen_width / screen.width)
    screen = screen.resize((screen_width, screen_height), Image.Resampling.LANCZOS)
    x = (WIDTH - screen_width) // 2
    y = 402

    add_shadow(canvas, screen, x, y, scale=1.0)

    # Google Play requires 24-bit PNGs without transparency.
    return canvas.convert("RGB")


def select_indices(shots: list[dict], selectors: list[str]) -> set[int]:
    if not selectors:
        return set()

    if "all" in selectors:
        return set(range(1, len(shots) + 1))

    selected: set[int] = set()

    for selector in selectors:
        match = None

        for index, shot in enumerate(shots, 1):
            aliases = {str(index), shot["id"], shot["id"].split("-", 1)[-1]}

            if selector in aliases:
                match = index
                break

        if match is None:
            raise RuntimeError(f"Unknown screenshot: {selector}")

        selected.add(match)

    return selected


def generate_locale(
    locale: str,
    locale_data: dict,
    base_input: Path,
    output_root: Path,
    selectors: list[str],
    regenerate_all: bool = False,
) -> None:
    localized_dir = resolve_input_dir(base_input, locale)
    font_path = resolve_font_path(locale_data)
    rtl = bool(locale_data.get("rtl", False))
    shots = locale_data["screenshots"]
    selected = set(range(1, len(shots) + 1)) if regenerate_all else select_indices(shots, selectors)

    resolved = []
    missing = []

    for index, shot in enumerate(shots, 1):
        if selected and index not in selected:
            continue

        path = resolve_screenshot(shot["id"], localized_dir, base_input)

        if path is None:
            missing.append(shot["id"])
        else:
            resolved.append((index, shot, path))

    if missing:
        raise RuntimeError(f"[{locale}] Missing screenshots: " + ", ".join(missing))

    out_dir = output_root / locale / "images" / "phoneScreenshots"

    for index, shot, source_path in resolved:
        path = out_dir / f"Screenshot_{index}.png"

        if path.exists() and not selected:
            print(f"[{locale}] Skipped {path} (already exists)")
            continue

        atomic_image(render(source_path, shot["title"], shot["subtitle"], font_path, rtl), path)
        print(f"[{locale}] Saved {path}")


def prompt_interactive(all_strings: dict) -> tuple[list[str], list[str], bool]:
    available = list(all_strings)

    if len(available) == 1:
        locales = available
        print(f"Locale: {locales[0]}")
    else:
        print("Available locales:")

        for idx, code in enumerate(available, 1):
            print(f"  {idx:2}. {code}")

        raw_locale = input(f"Locale [{DEFAULT_LOCALE} / all / number]: ").strip()

        if raw_locale.lower() in ("q", "quit"):
            return [], [], False

        if raw_locale.lower() == "all":
            locales = available
        elif raw_locale.isdigit() and 1 <= int(raw_locale) <= len(available):
            locales = [available[int(raw_locale) - 1]]
        else:
            locales = [raw_locale or DEFAULT_LOCALE]

    first = locales[0]
    if first not in all_strings:
        raise RuntimeError(f"Locale '{first}' not found in {STRINGS_FILE.name}.")

    shots = all_strings[first]["screenshots"]
    out_dir = ROOT / "fastlane" / "metadata" / "android" / first / "images" / "phoneScreenshots"
    print("\nScreenshots:")

    for index, shot in enumerate(shots, 1):
        status = "exists" if (out_dir / f"Screenshot_{index}.png").exists() else "missing"
        print(f"  {index}. {shot['id']:<16} {status:<8} {shot['title']}")

    choice = input("\nGenerate [Enter = missing only | all | numbers/IDs | q = quit]: ").strip()

    if choice.lower() in ("q", "quit"):
        return [], [], False

    if not choice:
        return locales, [], False

    tokens = choice.split()

    if "all" in [t.lower() for t in tokens]:
        return locales, [], True

    return locales, tokens, False


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__,
        formatter_class=argparse.RawDescriptionHelpFormatter,
        allow_abbrev=False,
    )
    parser.add_argument("screens", nargs="*", metavar="SCREEN", help="Screen numbers, IDs, short names, or 'all' to regenerate")
    parser.add_argument("--all", action="store_true", help="Regenerate all screenshots for the selected locale(s)")
    parser.add_argument("--locale", default=DEFAULT_LOCALE, help=f"Fastlane locale code (default: {DEFAULT_LOCALE})")
    parser.add_argument("--all-locales", action="store_true", help="Generate screenshots for all locales in graphics_strings.json")
    parser.add_argument("--input", type=Path, default=ROOT / "repo_assets" / "screenshots")
    parser.add_argument("--output-root", type=Path, default=ROOT / "fastlane" / "metadata" / "android")
    args = parser.parse_args()

    try:
        all_strings = load_strings()

        if len(sys.argv) == 1 and sys.stdin.isatty():
            locales, selectors, regenerate_all = prompt_interactive(all_strings)

            if not locales:
                return 0
        else:
            locales = list(all_strings) if args.all_locales else [args.locale]
            selectors = args.screens
            regenerate_all = args.all

        for locale in locales:
            if locale not in all_strings:
                raise RuntimeError(f"Locale '{locale}' not found in {STRINGS_FILE.name}.")

            generate_locale(locale, all_strings[locale], args.input, args.output_root, selectors, regenerate_all)

        return 0
    except EOFError:
        print()
        return 0
    except (OSError, ValueError, KeyError, RuntimeError) as exc:
        print(f"Error: {exc}", file=sys.stderr)

        return 1


if __name__ == "__main__":
    sys.exit(main())
