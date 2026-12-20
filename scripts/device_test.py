#!/usr/bin/env python3
"""Emulator tests for low-end and high-end device profiles.

Examples:
  python3 scripts/device_test.py
  python3 scripts/device_test.py --profile low
  python3 scripts/device_test.py --serial emulator-5554 --no-restart
  python3 scripts/device_test.py --apk path/to/app.apk --avd Medium_Phone
"""

from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
import time
from dataclasses import dataclass
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from adb_ui import AdbUi, sdk_tool

ROOT = Path(__file__).resolve().parents[1]
APK_DIRS = (
    ROOT / "androidApp/build/outputs/apk/release",
    ROOT / "androidApp/build/outputs/apk/debug",
)
MAIN_CLASS = "com.quranapp.android.activities.MainActivity"


@dataclass(frozen=True)
class DeviceProfile:
    name: str
    memory_mb: int
    cores: int
    wm_size: str | None
    wm_density: int | None
    max_pss_mb: int
    max_cold_start_ms: int
    max_janky_pct: float
    atlas_timeout_s: float


PROFILES = {
    "low": DeviceProfile(
        name="low",
        memory_mb=1536,
        cores=2,
        wm_size="720x1280",
        wm_density=320,
        max_pss_mb=320,
        max_cold_start_ms=15000,
        max_janky_pct=90.0,
        atlas_timeout_s=90.0,
    ),
    "high": DeviceProfile(
        name="high",
        memory_mb=4096,
        cores=4,
        wm_size=None,
        wm_density=None,
        max_pss_mb=512,
        max_cold_start_ms=10000,
        max_janky_pct=80.0,
        atlas_timeout_s=60.0,
    ),
}


def apk_is_signed(apk: Path) -> bool:
    apksigner = sdk_tool("apksigner")
    if apksigner:
        result = subprocess.run(
            [apksigner, "verify", str(apk)],
            text=True,
            capture_output=True,
        )
        return result.returncode == 0

    result = subprocess.run(
        ["jarsigner", "-verify", str(apk)],
        text=True,
        capture_output=True,
    )
    return result.returncode == 0 and "unsigned" not in (result.stdout + result.stderr).lower()


def newest_apk() -> Path | None:
    apks: list[Path] = []
    for directory in APK_DIRS:
        if directory.is_dir():
            apks.extend(directory.glob("*.apk"))
    signed = [path for path in apks if apk_is_signed(path)]
    pool = signed or apks
    if not pool:
        return None
    return max(pool, key=lambda path: path.stat().st_mtime)


def apk_package(apk: Path) -> str:
    aapt = sdk_tool("aapt")
    if aapt:
        out = subprocess.run(
            [aapt, "dump", "badging", str(apk)],
            text=True,
            capture_output=True,
        )
        match = re.search(r"package: name='([^']+)'", out.stdout)
        if match:
            return match[1]
    if "debug" in apk.name.lower():
        return "com.quranapp.android.debug"
    return "com.quranapp.android"


def connected_serials() -> list[str]:
    out = subprocess.run(["adb", "devices"], text=True, capture_output=True).stdout
    serials = []
    for line in out.splitlines()[1:]:
        parts = line.split()
        if len(parts) >= 2 and parts[1] == "device":
            serials.append(parts[0])
    return serials


def wait_for_boot(ui: AdbUi, timeout: float = 180.0) -> None:
    ui.adb("wait-for-device")
    end = time.time() + timeout
    while time.time() < end:
        booted = ui.adb("shell", "getprop", "sys.boot_completed", check=False).strip()
        if booted == "1":
            ui.adb("shell", "input", "keyevent", "KEYCODE_WAKEUP", check=False)
            ui.adb("shell", "wm", "dismiss-keyguard", check=False)
            return
        time.sleep(1.5)
    raise RuntimeError("emulator did not finish booting")


def stop_emulator(serial: str | None) -> None:
    cmd = ["adb"]
    if serial:
        cmd += ["-s", serial]
    cmd += ["emu", "kill"]
    subprocess.run(cmd, text=True, capture_output=True)
    time.sleep(2.0)


def start_emulator(avd: str, profile: DeviceProfile) -> str:
    emulator = sdk_tool("emulator")
    if not emulator:
        raise RuntimeError("emulator binary not found; set ANDROID_HOME")

    before = set(connected_serials())
    log_path = Path(f"/tmp/quran_emulator_{profile.name}.log")
    log_file = log_path.open("w")
    subprocess.Popen(
        [
            emulator,
            "-avd",
            avd,
            "-memory",
            str(profile.memory_mb),
            "-cores",
            str(profile.cores),
            "-no-snapshot-save",
            "-no-boot-anim",
            "-gpu",
            "auto",
        ],
        stdout=log_file,
        stderr=subprocess.STDOUT,
    )

    end = time.time() + 60.0
    serial = None
    while time.time() < end:
        now = [item for item in connected_serials() if item not in before]
        if now:
            serial = now[0]
            break
        time.sleep(1.0)
    if serial is None:
        raise RuntimeError(f"emulator did not appear; see {log_path}")

    wait_for_boot(AdbUi(serial))
    return serial


def apply_display(ui: AdbUi, profile: DeviceProfile) -> None:
    if profile.wm_size:
        ui.adb("shell", "wm", "size", profile.wm_size)
    else:
        ui.adb("shell", "wm", "size", "reset")

    if profile.wm_density:
        ui.adb("shell", "wm", "density", str(profile.wm_density))
    else:
        ui.adb("shell", "wm", "density", "reset")
    time.sleep(1.0)


def device_ram_mb(ui: AdbUi) -> int:
    out = ui.adb("shell", "cat", "/proc/meminfo")
    match = re.search(r"MemTotal:\s+(\d+)\s+kB", out)
    if not match:
        return 0
    return int(match[1]) // 1024


def install_fresh(ui: AdbUi, apk: Path, package: str) -> None:
    ui.adb("uninstall", package, check=False)
    time.sleep(0.4)
    out = ui.adb("install", str(apk))
    if "Success" not in out:
        raise RuntimeError(f"install failed: {out}")
    ui.adb("shell", "pm", "grant", package, "android.permission.POST_NOTIFICATIONS", check=False)


def launch(ui: AdbUi, package: str, wait_s: float = 3.0) -> dict[str, str]:
    ui.adb("logcat", "-c", check=False)
    ui.adb("shell", "am", "force-stop", package, check=False)
    out = ui.adb("shell", "am", "start", "-W", "-n", f"{package}/{MAIN_CLASS}")
    time.sleep(wait_s)
    metrics = {}
    for key in ("ThisTime", "TotalTime", "WaitTime"):
        match = re.search(rf"{key}:\s+(\d+)", out)
        if match:
            metrics[key] = match[1]
    return metrics


def dismiss_interruptions(ui: AdbUi) -> None:
    ui.tap_any(
        "Allow",
        "While using the app",
        "Don't allow",
        "Got it",
        "Close",
        "Skip",
        "SKIP",
        "No thanks",
        "Not now",
        "Wait",
    )


def on_home(ui: AdbUi) -> bool:
    blob = ui.visible_blob()
    return any(
        label in blob
        for label in ("Verse of The Day", "Featured Reading", "Recommended")
    ) and ("Home" in blob or "Library" in blob)


def skip_onboarding(ui: AdbUi) -> None:
    time.sleep(2.0)
    dismiss_interruptions(ui)
    if on_home(ui):
        return

    if ui.tap(text="Skip") or ui.tap(text="SKIP") or ui.tap(contains="Skip"):
        time.sleep(2.0)
        dismiss_interruptions(ui)
        return

    for _ in range(6):
        if on_home(ui):
            return
        if not ui.tap_any("Next", "Done", "Finish", "Get started"):
            break
        time.sleep(1.2)
    dismiss_interruptions(ui)


def wait_home(ui: AdbUi, timeout: float = 45.0) -> bool:
    return ui.wait_for(lambda: on_home(ui), timeout=timeout)


def wait_reader_ready(ui: AdbUi, timeout: float) -> bool:
    def ready() -> bool:
        activity = ui.top_activity()
        if "ActivityReader" not in activity:
            return False
        blob = ui.visible_blob()
        if "Preparing Quran script" in blob:
            return False
        return True

    return ui.wait_for(ready, timeout=timeout, interval=1.5)


def open_reader(ui: AdbUi, atlas_timeout: float) -> None:
    if ui.tap(text="Surah Al-Fatihah") or ui.tap(contains="Ayatul Kursi"):
        time.sleep(1.5)
        if wait_reader_ready(ui, atlas_timeout):
            return

    if ui.tap(text="Verse of The Day"):
        time.sleep(1.0)
        if ui.tap(text="Read »") or ui.tap(contains="Read"):
            time.sleep(1.5)
            if wait_reader_ready(ui, atlas_timeout):
                return

    if not (ui.tap(desc="Quran") or ui.tap(text="Quran") or ui.tap(contains="Quran")):
        raise RuntimeError("could not open Quran tab")
    time.sleep(2.0)

    if not ui.tap_any("Al-Fatihah", "Al-Faatiha", "The Opening"):
        ui.tap(text="1")
    time.sleep(1.5)
    if not wait_reader_ready(ui, atlas_timeout):
        raise RuntimeError("reader did not become ready")


def return_to_main(ui: AdbUi, package: str) -> None:
    for _ in range(5):
        activity = ui.top_activity()
        if "MainActivity" in activity:
            ui.tap(desc="Home") or ui.tap(text="Home")
            time.sleep(0.8)
            return
        if package not in activity:
            break
        ui.back(1)

    ui.adb("shell", "am", "start", "-n", f"{package}/{MAIN_CLASS}")
    time.sleep(2.0)
    ui.tap(desc="Home") or ui.tap(text="Home")
    time.sleep(0.8)


def open_menu_item(ui: AdbUi, package: str, label: str) -> None:
    return_to_main(ui, package)
    if not (ui.tap(desc="Menu") or ui.tap(text="Menu")):
        raise RuntimeError("menu button missing")
    time.sleep(1.0)
    if not (ui.tap(text=label) or ui.tap(contains=label)):
        raise RuntimeError(f"menu item missing: {label}")
    time.sleep(1.5)


def tap_after_scroll(ui: AdbUi, label: str, swipes: int = 5) -> bool:
    for _ in range(swipes + 1):
        if ui.tap(text=label) or ui.tap(desc=label) or ui.tap(contains=label):
            return True
        ui.swipe_up()
        time.sleep(0.5)
    return False


def pss_mb(ui: AdbUi, package: str) -> float:
    out = ui.adb("shell", "dumpsys", "meminfo", package)
    match = re.search(r"TOTAL PSS:\s+(\d+)", out)
    if not match:
        match = re.search(r"^\s*TOTAL\s+(\d+)", out, re.M)
    if not match:
        return 0.0
    return int(match[1]) / 1024.0


def janky_pct(ui: AdbUi, package: str) -> float:
    out = ui.adb("shell", "dumpsys", "gfxinfo", package)
    match = re.search(r"Janky frames:\s+\d+\s+\(([\d.]+)%\)", out)
    if not match:
        return 0.0
    return float(match[1])


def fatal_lines(ui: AdbUi, package: str) -> list[str]:
    crash = ui.adb("logcat", "-d", "-b", "crash", check=False)
    main = ui.adb("logcat", "-d", check=False)
    hits = []
    if package in crash:
        for line in crash.splitlines():
            if "FATAL EXCEPTION" in line or "IllegalStateException" in line:
                hits.append(line)
    for line in main.splitlines():
        if f"ANR in {package}" in line:
            hits.append(line)
    # Keep unique lines in order.
    seen = set()
    unique = []
    for line in hits:
        if line in seen:
            continue
        seen.add(line)
        unique.append(line)
    return unique[:12]


def run_profile(
    ui: AdbUi,
    profile: DeviceProfile,
    apk: Path,
    package: str,
) -> dict:
    result = {
        "profile": profile.name,
        "ram_mb": device_ram_mb(ui),
        "cold_start_ms": 0,
        "reader_ok": False,
        "scripts_ok": False,
        "cleanup_ok": False,
        "pss_mb": 0.0,
        "janky_pct": 0.0,
        "fatals": [],
        "errors": [],
    }

    install_fresh(ui, apk, package)

    start = launch(ui, package, wait_s=2.5)
    result["cold_start_ms"] = int(start.get("TotalTime") or start.get("WaitTime") or 0)
    time.sleep(6.0 if profile.name == "low" else 3.0)
    if "ActivitySearch" in ui.top_activity():
        ui.back(1)
    skip_onboarding(ui)
    if not wait_home(ui):
        result["errors"].append("home screen did not appear")
        result["pss_mb"] = pss_mb(ui, package)
        result["fatals"] = fatal_lines(ui, package)
        return result

    try:
        open_reader(ui, profile.atlas_timeout_s)
        result["reader_ok"] = True
    except Exception as exc:
        result["errors"].append(str(exc))
        result["pss_mb"] = pss_mb(ui, package)
        result["fatals"] = fatal_lines(ui, package)
        return result

    ui.adb("shell", "dumpsys", "gfxinfo", package, "reset", check=False)
    for _ in range(6):
        ui.swipe_up()
        time.sleep(0.35)
    time.sleep(0.8)
    result["janky_pct"] = janky_pct(ui, package)
    result["pss_mb"] = pss_mb(ui, package)

    return_to_main(ui, package)

    try:
        open_menu_item(ui, package, "Settings")
        if not tap_after_scroll(ui, "Scripts"):
            raise RuntimeError("Scripts settings missing")
        time.sleep(1.5)
        blob = ui.visible_blob()
        result["scripts_ok"] = "Uthmani" in blob or "Scripts" in blob
        if not result["scripts_ok"]:
            result["errors"].append("scripts screen missing Uthmani")
    except Exception as exc:
        result["errors"].append(str(exc))

    return_to_main(ui, package)

    try:
        open_menu_item(ui, package, "Storage cleanup")
        blob = ui.visible_blob()
        result["cleanup_ok"] = (
            "Storage cleanup" in blob
            or "nothing to clean up" in blob
            or "Free up space" in blob
        )
        if not result["cleanup_ok"]:
            result["errors"].append("storage cleanup screen missing")
    except Exception as exc:
        result["errors"].append(str(exc))

    result["pss_mb"] = max(result["pss_mb"], pss_mb(ui, package))
    result["fatals"] = fatal_lines(ui, package)
    return result


def profile_passed(result: dict, profile: DeviceProfile) -> bool:
    if result["errors"] or result["fatals"]:
        return False
    if not (result["reader_ok"] and result["scripts_ok"] and result["cleanup_ok"]):
        return False
    if result["cold_start_ms"] and result["cold_start_ms"] > profile.max_cold_start_ms:
        return False
    if result["pss_mb"] and result["pss_mb"] > profile.max_pss_mb:
        return False
    if result["janky_pct"] > profile.max_janky_pct:
        return False
    return True


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--profile", choices=("low", "high", "both"), default="both")
    parser.add_argument("--avd", default="Medium_Phone")
    parser.add_argument("--apk", type=Path)
    parser.add_argument("--serial")
    parser.add_argument(
        "--no-restart",
        action="store_true",
        help="Use the current emulator as-is; only apply display size/density",
    )
    parser.add_argument(
        "--keep-emulator",
        action="store_true",
        help="Leave an emulator started by this script running",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    apk = args.apk or newest_apk()
    if apk is None or not apk.exists():
        print("APK missing. Build a debug APK or pass --apk", file=sys.stderr)
        return 2
    if not apk_is_signed(apk):
        print(
            f"APK is unsigned: {apk}\n"
            "Build :androidApp:assembleDebug, or pass a signed --apk.",
            file=sys.stderr,
        )
        return 2

    package = apk_package(apk)
    names = ("low", "high") if args.profile == "both" else (args.profile,)
    started_here = False
    serial = args.serial
    results = []

    print(f"apk: {apk}", flush=True)
    print(f"package: {package}", flush=True)

    try:
        for name in names:
            profile = PROFILES[name]
            print(
                f"\n=== {profile.name}-end  ram={profile.memory_mb}MB cores={profile.cores} ===",
                flush=True,
            )

            if args.no_restart:
                serial = serial or (connected_serials()[0] if connected_serials() else None)
                if not serial:
                    raise RuntimeError("no running device; drop --no-restart or pass --serial")
            else:
                if serial or connected_serials():
                    stop_emulator(serial or connected_serials()[0])
                    serial = None
                serial = start_emulator(args.avd, profile)
                started_here = True

            ui = AdbUi(serial)
            wait_for_boot(ui)
            apply_display(ui, profile)
            print(
                f"device ram={device_ram_mb(ui)}MB display={ui.adb('shell', 'wm', 'size').strip()} "
                f"density={ui.adb('shell', 'wm', 'density').strip()}",
                flush=True,
            )
            result = run_profile(ui, profile, apk, package)
            result["passed"] = profile_passed(result, profile)
            results.append(result)
            print(
                f"start={result['cold_start_ms']}ms pss={result['pss_mb']:.1f}MB "
                f"jank={result['janky_pct']:.1f}% reader={result['reader_ok']} "
                f"scripts={result['scripts_ok']} cleanup={result['cleanup_ok']} "
                f"fatals={len(result['fatals'])}",
                flush=True,
            )
            for error in result["errors"]:
                print(f"  error: {error}")
            for fatal in result["fatals"]:
                print(f"  fatal: {fatal}")
    finally:
        if started_here and not args.keep_emulator and serial:
            stop_emulator(serial)

    print("\n======== SUMMARY ========", flush=True)
    failed = False
    for result in results:
        status = "PASS" if result["passed"] else "FAIL"
        if not result["passed"]:
            failed = True
        print(
            f"{status} {result['profile']}: start={result['cold_start_ms']}ms "
            f"pss={result['pss_mb']:.1f}MB jank={result['janky_pct']:.1f}% "
            f"reader={result['reader_ok']} scripts={result['scripts_ok']} "
            f"cleanup={result['cleanup_ok']}"
        )
    return 1 if failed else 0


if __name__ == "__main__":
    os.chdir(ROOT)
    raise SystemExit(main())
