#!/usr/bin/env python3
"""Verify QuranApp release APKs are reproducible.

Default mode builds the selected ref twice from clean local clones and compares
the unsigned APKs. That is the pre-release check.

`--against-release TAG` rebuilds a published tag and compares it to the GitHub
APK the same way IzzyOnDroid does: copy the upstream signature onto the rebuild
and require a byte-identical result.

Examples:
  python3 scripts/verify_rb.py
  python3 scripts/verify_rb.py --ref HEAD
  python3 scripts/verify_rb.py --against-release 2026.12.15.1
"""

from __future__ import annotations

import argparse
import hashlib
import os
import shutil
import subprocess
import sys
import tarfile
import tempfile
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CACHE_DIR = Path.home() / ".cache" / "quranapp-rb"
TEMURIN_URL = (
    "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
)
GRADLE_FLAGS = (
    "clean",
    "assembleRelease",
    "--no-build-cache",
    "--no-configuration-cache",
    "--no-daemon",
    "--stacktrace",
)
SIGNING_ENV = (
    "QURANAPP_KEYSTORE_FILE",
    "QURANAPP_KEYSTORE_PASSWORD",
    "QURANAPP_KEY_ALIAS",
    "QURANAPP_KEY_PASSWORD",
)
REQUIRED_PROPERTIES = {
    "android.nonFinalResIds": "true",
    "android.r8.optimizedResourceShrinking": "true",
    "android.r8.threadPoolSize": "1",
}
REQUIRED_JVMARGS = (
    "-Dcom.android.tools.r8.deterministicdebugging=true",
    "-XX:hashCode=3",
)


def run(
    args: list[str],
    *,
    cwd: Path | None = None,
    env: dict[str, str] | None = None,
    check: bool = True,
    capture: bool = False,
) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        args,
        cwd=cwd,
        env=env,
        check=check,
        text=True,
        capture_output=capture,
    )


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def java_major(java_bin: Path) -> int | None:
    result = run([str(java_bin), "-version"], check=False, capture=True)
    text = (result.stderr or "") + (result.stdout or "")
    for line in text.splitlines():
        if "version" not in line:
            continue
        version = line.split('"')[1] if '"' in line else ""
        if version.startswith("1."):
            return int(version.split(".")[1])
        if version:
            return int(version.split(".")[0])
    return None


def find_jdk17() -> Path | None:
    candidates: list[Path] = []

    env_home = os.environ.get("JAVA_HOME")
    if env_home:
        candidates.append(Path(env_home))

    candidates.extend(
        [
            CACHE_DIR / "jdk" / "temurin-17",
            Path("/usr/lib/jvm/java-17-openjdk-amd64"),
            Path("/usr/lib/jvm/java-17-openjdk"),
            Path("/usr/lib/jvm/temurin-17-jdk-amd64"),
        ]
    )

    java_on_path = shutil.which("java")
    if java_on_path:
        candidates.append(Path(java_on_path).resolve().parent.parent)

    seen: set[Path] = set()
    for home in candidates:
        home = home.resolve()
        if home in seen:
            continue
        seen.add(home)
        java_bin = home / "bin" / "java"
        if java_bin.is_file() and java_major(java_bin) == 17:
            return home
    return None


def download_temurin17() -> Path:
    dest = CACHE_DIR / "jdk" / "temurin-17"
    java_bin = dest / "bin" / "java"
    if java_bin.is_file() and java_major(java_bin) == 17:
        return dest

    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    archive = CACHE_DIR / "temurin-17.tar.gz"
    print(f"Downloading Temurin 17 to {archive}", flush=True)
    urllib.request.urlretrieve(TEMURIN_URL, archive)

    staging = Path(tempfile.mkdtemp(prefix="temurin-17-", dir=CACHE_DIR))
    try:
        with tarfile.open(archive, "r:gz") as tar:
            tar.extractall(staging, filter="data")
        extracted = next(path for path in staging.iterdir() if path.is_dir())
        if dest.exists():
            shutil.rmtree(dest)
        dest.parent.mkdir(parents=True, exist_ok=True)
        extracted.rename(dest)
    finally:
        shutil.rmtree(staging, ignore_errors=True)
        archive.unlink(missing_ok=True)

    if not java_bin.is_file() or java_major(java_bin) != 17:
        raise SystemExit(f"Downloaded JDK is not usable: {dest}")
    return dest


def resolve_jdk17(download: bool) -> Path:
    found = find_jdk17()
    if found is not None:
        return found
    if not download:
        raise SystemExit(
            "JDK 17 is required. Install it, set JAVA_HOME, or rerun without --no-download-jdk."
        )
    return download_temurin17()


def resolve_android_home() -> Path:
    for key in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        value = os.environ.get(key)
        if value and Path(value).is_dir():
            return Path(value)

    local_properties = ROOT / "local.properties"
    if local_properties.is_file():
        for line in local_properties.read_text().splitlines():
            if line.startswith("sdk.dir="):
                sdk = Path(line.split("=", 1)[1].strip())
                if sdk.is_dir():
                    return sdk

    raise SystemExit("Android SDK not found. Set ANDROID_HOME or sdk.dir in local.properties.")


def git_output(*args: str, cwd: Path = ROOT) -> str:
    result = run(["git", *args], cwd=cwd, capture=True)
    return result.stdout.strip()


def ensure_clean_tree(allow_dirty: bool) -> None:
    dirty = git_output("status", "--porcelain", "--untracked-files=no")
    if dirty and not allow_dirty:
        raise SystemExit(
            "Working tree has uncommitted tracked changes. Commit them or pass --allow-dirty."
        )


def read_properties(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for raw in path.read_text().splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def check_release_optimizations(repo: Path, *, required: bool) -> None:
    props = read_properties(repo / "gradle.properties")
    missing = [
        f"{key}={expected}"
        for key, expected in REQUIRED_PROPERTIES.items()
        if props.get(key) != expected
    ]
    jvmargs = props.get("org.gradle.jvmargs", "")
    missing.extend(flag for flag in REQUIRED_JVMARGS if flag not in jvmargs)
    rule_files = (
        repo / "androidApp" / "proguard-rules-reproducible.pro",
        repo / "androidApp" / "proguard-rules.pro",
        repo / "app" / "proguard-rules.pro",
    )
    has_dontobfuscate = any(
        path.is_file() and "-dontobfuscate" in path.read_text() for path in rule_files
    )

    problems = missing[:]
    if not has_dontobfuscate:
        problems.append("-dontobfuscate")
    if not problems:
        return

    message = "Release optimizations missing: " + ", ".join(problems)
    if required:
        raise SystemExit(message)
    print(f"Warning: {message}")


def version_name(repo: Path) -> str:
    name = read_properties(repo / "gradle.properties").get("quranapp.versionName")
    if not name:
        raise SystemExit("quranapp.versionName is missing from gradle.properties")
    return name


def prepare_clone(source: Path, dest: Path, ref: str, allow_dirty: bool) -> None:
    if dest.exists():
        shutil.rmtree(dest)
    dest.parent.mkdir(parents=True, exist_ok=True)

    run(["git", "clone", "--local", "--no-hardlinks", str(source), str(dest)])
    run(["git", "checkout", "--detach", ref], cwd=dest)

    if allow_dirty:
        overlay_worktree(source, dest)

    gradlew = dest / "gradlew"
    gradlew.chmod(gradlew.stat().st_mode | 0o111)


def overlay_worktree(source: Path, dest: Path) -> None:
    tracked = git_output("ls-files", "-z", cwd=source).split("\0")
    untracked = git_output(
        "ls-files", "-z", "--others", "--exclude-standard", cwd=source
    ).split("\0")
    for relative in tracked + untracked:
        if not relative:
            continue
        src = source / relative
        target = dest / relative
        if src.is_file():
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, target)
        elif target.exists():
            target.unlink()


def write_local_properties(repo: Path, sdk: Path) -> None:
    (repo / "local.properties").write_text(f"sdk.dir={sdk}\n")


def build_env(jdk: Path, sdk: Path) -> dict[str, str]:
    env = os.environ.copy()
    env["JAVA_HOME"] = str(jdk)
    env["ANDROID_HOME"] = str(sdk)
    env["ANDROID_SDK_ROOT"] = str(sdk)
    env["PATH"] = f"{jdk / 'bin'}:{env.get('PATH', '')}"
    for key in SIGNING_ENV:
        env.pop(key, None)
    return env


def find_release_apk(repo: Path) -> Path:
    output_dir = repo / "androidApp" / "build" / "outputs" / "apk" / "release"
    expected = output_dir / f"QuranApp-{version_name(repo)}.apk"
    if expected.is_file():
        return expected

    apks = sorted(output_dir.glob("QuranApp-*.apk"))
    if len(apks) == 1:
        return apks[0]
    raise SystemExit(f"Release APK not found in {output_dir}")


def assemble_release(repo: Path, jdk: Path, sdk: Path, log_path: Path) -> Path:
    write_local_properties(repo, sdk)
    log_path.parent.mkdir(parents=True, exist_ok=True)
    print(f"Building {repo.name} -> {log_path}", flush=True)

    with log_path.open("w") as log:
        process = subprocess.Popen(
            ["./gradlew", *GRADLE_FLAGS],
            cwd=repo,
            env=build_env(jdk, sdk),
            stdout=log,
            stderr=subprocess.STDOUT,
            text=True,
        )
        code = process.wait()

    if code != 0:
        tail = log_path.read_text(errors="replace").splitlines()[-40:]
        raise SystemExit(
            f"assembleRelease failed in {repo} (exit {code}). Last log lines:\n"
            + "\n".join(tail)
        )
    return find_release_apk(repo)


def apk_entries(path: Path) -> dict[str, zipfile.ZipInfo]:
    with zipfile.ZipFile(path) as apk:
        return {info.filename: info for info in apk.infolist()}


def is_signing_entry(name: str) -> bool:
    upper = name.upper()
    return upper.startswith("META-INF/") and (
        upper.endswith(".SF")
        or upper.endswith(".RSA")
        or upper.endswith(".DSA")
        or upper.endswith(".EC")
        or upper.endswith("MANIFEST.MF")
    )


def diff_apks(left: Path, right: Path, *, ignore_signing: bool) -> list[str]:
    left_entries = apk_entries(left)
    right_entries = apk_entries(right)
    names = sorted(set(left_entries) | set(right_entries))
    lines: list[str] = []

    for name in names:
        if ignore_signing and is_signing_entry(name):
            continue
        left_info = left_entries.get(name)
        right_info = right_entries.get(name)
        if left_info is None:
            lines.append(f"+ {name}")
            continue
        if right_info is None:
            lines.append(f"- {name}")
            continue
        if (
            left_info.CRC != right_info.CRC
            or left_info.file_size != right_info.file_size
            or left_info.compress_size != right_info.compress_size
            or left_info.compress_type != right_info.compress_type
        ):
            lines.append(
                f"~ {name} "
                f"crc {left_info.CRC:08x}/{right_info.CRC:08x} "
                f"size {left_info.file_size}/{right_info.file_size} "
                f"csize {left_info.compress_size}/{right_info.compress_size}"
            )
    return lines


def copy_apk(src: Path, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dest)


def download_release_apk(tag: str, dest: Path) -> Path:
    url = (
        "https://github.com/AlfaazPlus/QuranApp/releases/download/"
        f"{tag}/QuranApp-{tag}.apk"
    )
    dest.parent.mkdir(parents=True, exist_ok=True)
    print(f"Downloading {url}", flush=True)
    urllib.request.urlretrieve(url, dest)
    return dest


def compare_with_apksigcopier(upstream: Path, rebuilt: Path, copied: Path) -> None:
    tool = shutil.which("apksigcopier")
    if tool is None:
        raise SystemExit(
            "apksigcopier is required for --against-release. "
            "Install it, or compare two local rebuilds without that flag."
        )

    result = run(
        [tool, "compare", "--unsigned", str(upstream), str(rebuilt)],
        check=False,
        capture=True,
    )
    output = ((result.stdout or "") + (result.stderr or "")).strip()
    if output:
        print(output)
    if result.returncode != 0:
        raise SystemExit("Published APK does not match the rebuild.")

    run([tool, "copy", str(upstream), str(rebuilt), str(copied)])
    upstream_hash = sha256_file(upstream)
    copied_hash = sha256_file(copied)
    print(f"copied.apk   {copied_hash}")
    if upstream_hash != copied_hash:
        raise SystemExit("Signature-copied rebuild is not byte-identical to the published APK.")


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ref", default="HEAD", help="Git ref to rebuild (default: HEAD)")
    parser.add_argument(
        "--against-release",
        metavar="TAG",
        help="Rebuild TAG and compare it to the published GitHub APK",
    )
    parser.add_argument(
        "--out",
        type=Path,
        default=CACHE_DIR / "out",
        help="Directory for clones, logs, and APKs",
    )
    parser.add_argument(
        "--allow-dirty",
        action="store_true",
        help="Overlay uncommitted tracked files onto the rebuild clones",
    )
    parser.add_argument(
        "--no-download-jdk",
        action="store_true",
        help="Fail instead of downloading Temurin 17 when JDK 17 is missing",
    )
    parser.add_argument(
        "--keep",
        action="store_true",
        help="Keep clone directories after a successful run",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    ensure_clean_tree(args.allow_dirty)

    jdk = resolve_jdk17(download=not args.no_download_jdk)
    sdk = resolve_android_home()
    ref = args.against_release or args.ref
    commit = git_output("rev-parse", ref)

    out = args.out.resolve()
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)

    print(f"JDK 17: {jdk}", flush=True)
    print(f"Android SDK: {sdk}", flush=True)
    print(f"Ref: {ref} ({commit})", flush=True)
    if args.allow_dirty:
        print("Dirty overlay: uncommitted tracked and untracked files applied on top of that ref", flush=True)
    print(f"Output: {out}", flush=True)

    first_clone = out / "src-a"
    prepare_clone(ROOT, first_clone, commit, args.allow_dirty)
    check_release_optimizations(first_clone, required=args.against_release is None)

    first_apk = assemble_release(first_clone, jdk, sdk, out / "build-a.log")
    copy_apk(first_apk, out / "build-a.apk")
    print(f"build-a.apk  {sha256_file(out / 'build-a.apk')}")

    if args.against_release:
        upstream = download_release_apk(args.against_release, out / "upstream.apk")
        print(f"upstream.apk {sha256_file(upstream)}")
        try:
            compare_with_apksigcopier(upstream, out / "build-a.apk", out / "copied.apk")
        except SystemExit:
            diffs = diff_apks(upstream, out / "build-a.apk", ignore_signing=True)
            if diffs:
                print("APK entry differences:")
                print("\n".join(diffs))
            raise
        print("Reproducible: True")
        if not args.keep:
            shutil.rmtree(first_clone, ignore_errors=True)
        return 0

    second_clone = out / "src-b"
    prepare_clone(ROOT, second_clone, commit, args.allow_dirty)
    second_apk = assemble_release(second_clone, jdk, sdk, out / "build-b.log")
    copy_apk(second_apk, out / "build-b.apk")
    print(f"build-b.apk  {sha256_file(out / 'build-b.apk')}")

    if sha256_file(out / "build-a.apk") == sha256_file(out / "build-b.apk"):
        print("Reproducible: True")
        if not args.keep:
            shutil.rmtree(first_clone, ignore_errors=True)
            shutil.rmtree(second_clone, ignore_errors=True)
        return 0

    print("Reproducible: False")
    diffs = diff_apks(out / "build-a.apk", out / "build-b.apk", ignore_signing=False)
    if diffs:
        print("APK entry differences:")
        print("\n".join(diffs))
    return 1


if __name__ == "__main__":
    sys.exit(main())
