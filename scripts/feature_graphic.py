#!/usr/bin/env python3
"""Generate localized Google Play feature graphics.

  python3 scripts/feature_graphic.py
  python3 scripts/feature_graphic.py en-US
  python3 scripts/feature_graphic.py all
  python3 scripts/feature_graphic.py --locale fr-FR
  python3 scripts/feature_graphic.py --all-locales
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from PIL import Image, ImageDraw

from play_screenshots import (
    BACKGROUND,
    DEFAULT_FONT,
    DEFAULT_LOCALE,
    STRINGS_FILE,
    TEXT_COLOR,
    add_shadow,
    fitted_font,
    font,
    load_strings,
    resolve_font_path,
    resolve_input_dir,
    resolve_screenshot,
)
from screenshots import ROOT, atomic_image

WIDTH, HEIGHT = 1024, 500
SCALE = 2
LOGO_PATH = ROOT / "shared" / "src" / "commonMain" / "composeResources" / "drawable" / "logo_full_dark.webp"


def s(value: float) -> int:
    return round(value * SCALE)


def load_logo(height: int) -> Image.Image:
    with Image.open(LOGO_PATH) as image:
        logo = image.convert("RGBA")

    width = round(logo.width * height / logo.height)

    return logo.resize((width, height), Image.Resampling.LANCZOS)


def render(
    base_input: Path,
    locale: str,
    locale_data: dict,
) -> Image.Image:
    canvas = Image.new("RGBA", (s(WIDTH), s(HEIGHT)), BACKGROUND)
    localized_dir = resolve_input_dir(base_input, locale)
    font_path = resolve_font_path(locale_data)
    rtl = bool(locale_data.get("rtl", False))
    direction = "rtl" if rtl else None
    copy = locale_data["feature_graphic"]

    for shot_id, x, y, width in (
        ("03-reader", 756, 108, 224),
        ("01-home", 548, 48, 240),
    ):
        shot_path = resolve_screenshot(shot_id, localized_dir, base_input)

        if shot_path is None:
            raise RuntimeError(f"[{locale}] Missing screenshot: {shot_id}")

        with Image.open(shot_path) as image:
            screen = image.convert("RGBA")

        height = round(screen.height * width / screen.width)
        screen = screen.resize((s(width), s(height)), Image.Resampling.LANCZOS)
        add_shadow(canvas, screen, s(x), s(y), scale=0.65)

    draw = ImageDraw.Draw(canvas)
    left = 58
    text_max_width = s(548 - left - 44)
    logo = load_logo(s(50))
    canvas.alpha_composite(logo, (s(left), s(90)))

    headline_lines = copy["headline"]
    headline_size = min(
        fitted_font(draw, line, s(82), 750, 85, text_max_width, font_path).size
        for line in headline_lines
    )
    headline_font = font(headline_size, 750, 85, font_path)
    line_y = s(242)

    for index, line in enumerate(headline_lines):
        draw.text(
            (s(left), line_y + index * round(headline_size * 1.04)),
            line,
            font=headline_font,
            fill=TEXT_COLOR,
            anchor="ls",
            direction=direction,
        )

    subtitle = copy["subtitle"]
    subtitle_font = fitted_font(draw, subtitle, s(30), 400, 100, text_max_width, font_path)
    subtitle_y = line_y + (len(headline_lines) - 1) * round(headline_size * 1.04) + s(58)
    draw.text(
        (s(left), subtitle_y),
        subtitle,
        font=subtitle_font,
        fill=TEXT_COLOR,
        anchor="ls",
        direction=direction,
    )

    return canvas.convert("RGB").resize((WIDTH, HEIGHT), Image.Resampling.LANCZOS)


def prompt_interactive(all_strings: dict, output_root: Path) -> tuple[list[str], bool]:
    available = list(all_strings)
    print("Feature graphics:")

    for idx, code in enumerate(available, 1):
        exists = (output_root / code / "images" / "featureGraphic.png").exists()
        status = "exists" if exists else "missing"
        print(f"  {idx:2}. {code:<10} {status}")

    choice = input("\nGenerate [Enter = missing only | all | locale/number | q = quit]: ").strip()

    if choice.lower() in ("q", "quit"):
        return [], False

    if not choice:
        return available, False

    if choice.lower() == "all":
        return available, True

    selected = []

    for token in choice.split():
        if token.isdigit() and 1 <= int(token) <= len(available):
            selected.append(available[int(token) - 1])
        else:
            selected.append(token)

    return selected, True


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__,
        formatter_class=argparse.RawDescriptionHelpFormatter,
        allow_abbrev=False,
    )
    parser.add_argument("locales", nargs="*", metavar="LOCALE", help="Locale codes or 'all' to regenerate")
    parser.add_argument("--all", action="store_true", help="Regenerate the feature graphic for the selected locale(s)")
    parser.add_argument("--locale", default=DEFAULT_LOCALE, help=f"Fastlane locale code (default: {DEFAULT_LOCALE})")
    parser.add_argument("--all-locales", action="store_true", help="Generate feature graphics for all locales in graphics_strings.json")
    parser.add_argument("--input", type=Path, default=ROOT / "repo_assets" / "screenshots")
    parser.add_argument("--output-root", type=Path, default=ROOT / "fastlane" / "metadata" / "android")
    args = parser.parse_args()

    try:
        all_strings = load_strings()

        if len(sys.argv) == 1 and sys.stdin.isatty():
            locales, explicit = prompt_interactive(all_strings, args.output_root)

            if not locales:
                return 0
        else:
            explicit = bool(args.locales) or args.all

            if "all" in args.locales:
                locales = list(all_strings)
            elif args.locales:
                locales = args.locales
            elif args.all_locales:
                locales = list(all_strings)
            else:
                locales = [args.locale]

        for locale in locales:
            if locale not in all_strings:
                raise RuntimeError(f"Locale '{locale}' not found in {STRINGS_FILE.name}.")

            output = args.output_root / locale / "images" / "featureGraphic.png"

            if output.exists() and not explicit:
                print(f"[{locale}] Skipped {output} (already exists)")
                continue

            atomic_image(render(args.input, locale, all_strings[locale]), output)
            print(f"[{locale}] Saved {output}")

        return 0
    except EOFError:
        print()
        return 0
    except (OSError, ValueError, KeyError, RuntimeError) as exc:
        print(f"Error: {exc}", file=sys.stderr)

        return 1


if __name__ == "__main__":
    sys.exit(main())
