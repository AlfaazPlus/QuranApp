#!/usr/bin/env python3
"""Simple UI-driven upgrade tests: old APK -> latest, with seeded user data."""

from __future__ import annotations

import re
import subprocess
import time
import xml.etree.ElementTree as ET
from dataclasses import dataclass, field
from pathlib import Path

PKG = "com.quranapp.android"
MAIN = f"{PKG}/.activities.MainActivity"
UI_REMOTE = "/sdcard/ui.xml"
UI_LOCAL = Path("/tmp/quran_upgrade_ui.xml")
LATEST = Path(
    "/mnt/faisal/ANDROID_PROJECTS/OSS/QuranApp/androidApp/build/outputs/apk/release/"
    "QuranApp-2026.12.15.1.apk"
)
OLD_DIR = Path("/home/deblober/Downloads/previous_releases")


@dataclass
class SeedPlan:
    name: str
    apk: Path
    # Collections shipped in 2026.10.25.2; available in 11.05+ APKs we have.
    has_collections: bool = False
    notes: str = ""


SEEDS = [
    SeedPlan(
        "2026.05.13.2",
        OLD_DIR / "2026.05.13.2-release.apk",
        notes="bookmarks+history only (pre-collections)",
    ),
    SeedPlan(
        "2026.09.07.1",
        OLD_DIR / "2026.09.07.1-release.apk",
        notes="bookmarks+history (pre-collections)",
    ),
    SeedPlan(
        "2026.11.05.1",
        OLD_DIR / "QuranApp-2026.11.05.1.apk",
        has_collections=True,
        notes="bookmarks+history+collections (user_db v4)",
    ),
    SeedPlan(
        "2026.11.16.1",
        OLD_DIR / "QuranApp-2026.11.16.1.apk",
        has_collections=True,
        notes="bookmarks+history+collections (user_db v5 / room3 transl)",
    ),
]


def sh(*args: str, check: bool = True) -> str:
    r = subprocess.run(args, text=True, capture_output=True)
    if check and r.returncode != 0:
        raise RuntimeError(f"cmd failed {args}: {r.stderr or r.stdout}")
    return (r.stdout or "") + (r.stderr or "")


def dump() -> ET.Element:
    sh("adb", "shell", "uiautomator", "dump", UI_REMOTE)
    sh("adb", "pull", UI_REMOTE, str(UI_LOCAL))
    return ET.parse(UI_LOCAL).getroot()


def center(bounds: str) -> tuple[int, int]:
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    assert m
    return (int(m[1]) + int(m[3])) // 2, (int(m[2]) + int(m[4])) // 2


def all_texts(root: ET.Element | None = None) -> list[str]:
    root = root or dump()
    return [n.attrib.get("text") or "" for n in root.iter("node") if n.attrib.get("text")]


def all_descs(root: ET.Element | None = None) -> list[str]:
    root = root or dump()
    return [
        n.attrib.get("content-desc") or ""
        for n in root.iter("node")
        if n.attrib.get("content-desc")
    ]


def find_nodes(
    *, text: str | None = None, desc: str | None = None, contains: str | None = None
):
    root = dump()
    out = []
    for n in root.iter("node"):
        t = n.attrib.get("text") or ""
        d = n.attrib.get("content-desc") or ""
        ok = False
        if text is not None and t == text:
            ok = True
        if desc is not None and d == desc:
            ok = True
        if contains is not None and (contains in t or contains in d):
            ok = True
        if ok:
            out.append(n)
    return out


def tap(
    *,
    text: str | None = None,
    desc: str | None = None,
    contains: str | None = None,
    index: int = 0,
) -> bool:
    nodes = find_nodes(text=text, desc=desc, contains=contains)
    if index >= len(nodes):
        return False
    x, y = center(nodes[index].attrib["bounds"])
    sh("adb", "shell", "input", "tap", str(x), str(y))
    return True


def tap_xy(x: int, y: int) -> None:
    sh("adb", "shell", "input", "tap", str(x), str(y))


def back(times: int = 1, wait: float = 0.8) -> None:
    for _ in range(times):
        sh("adb", "shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(wait)


def top_activity() -> str:
    out = sh("adb", "shell", "dumpsys", "activity", "activities")
    for line in out.splitlines():
        if "topResumedActivity" in line:
            return line.strip()
    return ""


def wait_for(predicate, timeout: float = 20.0, interval: float = 0.7) -> bool:
    end = time.time() + timeout
    while time.time() < end:
        try:
            if predicate():
                return True
        except Exception:
            pass
        time.sleep(interval)
    return False


def skip_onboarding() -> None:
    # Skip if present; otherwise already on main.
    time.sleep(2.5)
    if tap(text="Skip") or tap(contains="Skip"):
        time.sleep(2.0)
        return
    # Some builds use Next-only last page.
    for _ in range(6):
        texts = all_texts()
        if "Home" in texts or "Library" in texts or "Verse of The Day" in texts:
            return
        if not (tap(text="Next") or tap(text="Done") or tap(text="Finish") or tap(text="Get started")):
            break
        time.sleep(1.2)


def open_menu_item(label: str) -> bool:
    if not tap(desc="Menu"):
        return False
    time.sleep(1.0)
    ok = tap(text=label)
    time.sleep(1.5)
    return ok


def seed_bookmarks_and_history() -> dict:
    """Create a few bookmarks + read-history entries via the reader UI."""
    # VOTD -> reader
    assert wait_for(lambda: tap(text="Read »") or tap(contains="Read")), "no VOTD Read"
    time.sleep(2.5)
    # Bookmark first available verse action
    assert tap(desc="Bookmark", index=0), "bookmark 1 missing"
    time.sleep(0.4)
    if tap(desc="Bookmark", index=1):
        time.sleep(0.4)
    back(1)
    time.sleep(1.0)

    # Quran index -> Al-Baqarah
    assert tap(desc="Quran") or tap(text="Quran"), "no Quran tab"
    time.sleep(2.0)
    assert tap(text="Al-Baqarah"), "no Al-Baqarah"
    time.sleep(2.5)
    assert tap(desc="Bookmark", index=0), "baqarah bookmark"
    time.sleep(0.3)
    if tap(desc="Bookmark", index=1):
        time.sleep(0.3)
    back(2)
    time.sleep(1.0)

    # Ensure Home
    tap(desc="Home") or tap(text="Home")
    time.sleep(1.0)
    return {"ok": True}


def seed_collection() -> bool:
    """Create one collection with a couple of verses (Library tab)."""
    if not (tap(desc="Library") or tap(text="Library")):
        return False
    time.sleep(2.0)
    if not (tap(text="Create Collection") or tap(contains="Create Collection")):
        # Maybe empty-state wording differs
        if not tap(contains="Collection"):
            return False
        time.sleep(0.8)
        tap(text="Create Collection") or tap(contains="Create")
    time.sleep(1.2)

    # Name field - tap first EditText-ish by focusing and typing
    # Compose TextField often has no resource-id; try tapping near dialog center-ish.
    root = dump()
    # Prefer a node that looks like a text field (often empty text + editable/focusable)
    focused = None
    for n in root.iter("node"):
        cls = n.attrib.get("class") or ""
        if "EditText" in cls or n.attrib.get("focusable") == "true" and not (
            n.attrib.get("text") or n.attrib.get("content-desc")
        ):
            focused = n
            break
    if focused is not None:
        x, y = center(focused.attrib["bounds"])
        tap_xy(x, y)
    else:
        # Fallback: middle of screen
        tap_xy(540, 1100)

    time.sleep(0.3)
    sh("adb", "shell", "input", "text", "UpgradeTestDuas")
    time.sleep(0.5)

    # Confirm create
    for label in ("Create", "Save", "Done", "OK"):
        if tap(text=label):
            break
    time.sleep(1.5)

    # Add verses if an add button exists
    if tap(text="Add verses") or tap(contains="Add verse") or tap(desc="Add"):
        time.sleep(1.5)
        # Pick Al-Fatihah if shown, else first chapter-looking row
        if not tap(text="Al-Fatihah"):
            tap(text="1")
        time.sleep(1.0)
        # Select verse 1 / confirm
        tap(text="1") or tap(contains="1:1")
        time.sleep(0.5)
        for label in ("Add", "Done", "Save", "OK"):
            if tap(text=label):
                break
        time.sleep(1.0)

    back(1)
    tap(desc="Home") or tap(text="Home")
    time.sleep(0.8)
    return True


def verify_after_upgrade(expect_collections: bool) -> dict:
    result = {
        "started": False,
        "history_ok": False,
        "bookmarks_ok": False,
        "collections_ok": None if not expect_collections else False,
        "fatal": [],
        "activity": "",
        "details": "",
    }
    time.sleep(2.0)
    act = top_activity()
    result["activity"] = act
    result["started"] = PKG in act and "Activity" in act

    # Library is the post-10.25 home for history/bookmarks
    if tap(desc="Library") or tap(text="Library"):
        time.sleep(2.0)
    texts = all_texts()
    result["details"] = " | ".join(t for t in texts if t)[:500]
    hist_hit = any(
        x in result["details"]
        for x in ("Al-Baqarah", "Al-Ankaboot", "Ankaboot", "Baqarah")
    )
    bm_hit = ("Bookmarks" in texts) and hist_hit
    # bookmarks section shows chapter numbers / names
    result["history_ok"] = hist_hit
    result["bookmarks_ok"] = ("Bookmarks" in texts) and (
        "Al-Baqarah" in result["details"]
        or "Al-Ankaboot" in result["details"]
        or "Verse" in result["details"]
    )

    if expect_collections:
        joined = result["details"]
        result["collections_ok"] = (
            "UpgradeTestDuas" in joined
            or "My Collections" in texts
            and "No collections" not in joined
        )

    fatal = sh(
        "adb",
        "logcat",
        "-d",
        "-s",
        "AndroidRuntime:E",
        check=False,
    )
    result["fatal"] = [
        line for line in fatal.splitlines() if "FATAL" in line or "Fatal" in line
    ][:10]
    return result


def install_fresh(apk: Path) -> None:
    sh("adb", "uninstall", PKG, check=False)
    time.sleep(0.5)
    out = sh("adb", "install", str(apk))
    if "Success" not in out:
        raise RuntimeError(f"install failed: {out}")


def upgrade_to_latest() -> None:
    out = sh("adb", "install", "-r", str(LATEST))
    if "Success" not in out:
        raise RuntimeError(f"upgrade install failed: {out}")


def launch() -> None:
    sh("adb", "logcat", "-c", check=False)
    sh("adb", "shell", "am", "force-stop", PKG, check=False)
    sh("adb", "shell", "am", "start", "-n", MAIN)
    time.sleep(4.0)


def run_one(plan: SeedPlan) -> dict:
    print(f"\n=== {plan.name} -> latest ===")
    print(f"notes: {plan.notes}")
    install_fresh(plan.apk)
    launch()
    skip_onboarding()
    # Dismiss update banner by ignoring it; seed anyway.
    seed_bookmarks_and_history()
    if plan.has_collections:
        ok = seed_collection()
        print(f"collection seed: {ok}")
    # Sanity on old build before upgrade
    pre_texts = " | ".join(all_texts())
    print(f"pre-upgrade UI sample: {pre_texts[:240]}")

    upgrade_to_latest()
    launch()
    # Extra settle for migrations
    time.sleep(4.0)
    result = verify_after_upgrade(plan.has_collections)
    result["name"] = plan.name
    print(
        f"result started={result['started']} history={result['history_ok']} "
        f"bookmarks={result['bookmarks_ok']} collections={result['collections_ok']} "
        f"fatals={len(result['fatal'])}"
    )
    print(f"activity: {result['activity']}")
    print(f"ui: {result['details'][:300]}")
    return result


def main() -> None:
    if not LATEST.exists():
        raise SystemExit(f"latest apk missing: {LATEST}")
    results = []
    for plan in SEEDS:
        if not plan.apk.exists():
            print(f"SKIP missing apk {plan.apk}")
            continue
        try:
            results.append(run_one(plan))
        except Exception as e:
            print(f"FAIL {plan.name}: {e}")
            results.append(
                {
                    "name": plan.name,
                    "started": False,
                    "history_ok": False,
                    "bookmarks_ok": False,
                    "collections_ok": False,
                    "fatal": [str(e)],
                    "error": str(e),
                }
            )

    print("\n======== SUMMARY ========")
    for r in results:
        status = (
            "PASS"
            if r.get("started")
            and r.get("history_ok")
            and r.get("bookmarks_ok")
            and (r.get("collections_ok") in (None, True))
            and not r.get("fatal")
            else "FAIL"
        )
        print(
            f"{status} {r.get('name')}: start={r.get('started')} "
            f"hist={r.get('history_ok')} bm={r.get('bookmarks_ok')} "
            f"col={r.get('collections_ok')} fatal={bool(r.get('fatal'))}"
        )


if __name__ == "__main__":
    main()
