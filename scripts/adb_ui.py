#!/usr/bin/env python3
"""ADB + uiautomator helpers for emulator UI tests."""

from __future__ import annotations

import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

UI_REMOTE = "/sdcard/quran_device_ui.xml"
UI_LOCAL = Path("/tmp/quran_device_ui.xml")


class AdbUi:
    def __init__(self, serial: str | None = None) -> None:
        self.serial = serial

    def adb(self, *args: str, check: bool = True) -> str:
        cmd = ["adb"]
        if self.serial:
            cmd += ["-s", self.serial]
        cmd += list(args)
        result = subprocess.run(cmd, text=True, capture_output=True)
        if check and result.returncode != 0:
            raise RuntimeError(f"cmd failed {cmd}: {result.stderr or result.stdout}")
        return (result.stdout or "") + (result.stderr or "")

    def dump(self) -> ET.Element:
        last_error = None
        for _ in range(4):
            try:
                self.adb("shell", "uiautomator", "dump", UI_REMOTE)
                self.adb("pull", UI_REMOTE, str(UI_LOCAL))
                return ET.parse(UI_LOCAL).getroot()
            except Exception as exc:
                last_error = exc
                time.sleep(0.8)
        raise RuntimeError(f"uiautomator dump failed: {last_error}")

    def all_texts(self, root: ET.Element | None = None) -> list[str]:
        root = root or self.dump()
        return [n.attrib.get("text") or "" for n in root.iter("node") if n.attrib.get("text")]

    def all_descs(self, root: ET.Element | None = None) -> list[str]:
        root = root or self.dump()
        return [
            n.attrib.get("content-desc") or ""
            for n in root.iter("node")
            if n.attrib.get("content-desc")
        ]

    def find_nodes(
        self,
        *,
        text: str | None = None,
        desc: str | None = None,
        contains: str | None = None,
    ) -> list[ET.Element]:
        root = self.dump()
        out = []
        for node in root.iter("node"):
            label = node.attrib.get("text") or ""
            desc_label = node.attrib.get("content-desc") or ""
            matched = False
            if text is not None and label == text:
                matched = True
            if desc is not None and desc_label == desc:
                matched = True
            if contains is not None and (contains in label or contains in desc_label):
                matched = True
            if matched:
                out.append(node)
        return out

    def tap(
        self,
        *,
        text: str | None = None,
        desc: str | None = None,
        contains: str | None = None,
        index: int = 0,
    ) -> bool:
        nodes = self.find_nodes(text=text, desc=desc, contains=contains)
        if index >= len(nodes):
            return False
        x, y = center(nodes[index].attrib["bounds"])
        self.adb("shell", "input", "tap", str(x), str(y))
        return True

    def tap_any(self, *labels: str) -> bool:
        for label in labels:
            if self.tap(text=label) or self.tap(desc=label) or self.tap(contains=label):
                return True
        return False

    def back(self, times: int = 1, wait: float = 0.8) -> None:
        for _ in range(times):
            self.adb("shell", "input", "keyevent", "KEYCODE_BACK")
            time.sleep(wait)

    def swipe_up(self, duration_ms: int = 350) -> None:
        width, height = self.screen_size()
        x = width // 2
        self.adb(
            "shell",
            "input",
            "swipe",
            str(x),
            str(int(height * 0.72)),
            str(x),
            str(int(height * 0.28)),
            str(duration_ms),
        )

    def screen_size(self) -> tuple[int, int]:
        out = self.adb("shell", "wm", "size")
        override = re.search(r"Override size:\s*(\d+)x(\d+)", out)
        physical = re.search(r"Physical size:\s*(\d+)x(\d+)", out)
        match = override or physical or re.search(r"(\d+)x(\d+)", out)
        if not match:
            return 1080, 1920
        return int(match[1]), int(match[2])

    def wait_for(self, predicate, timeout: float = 20.0, interval: float = 1.2) -> bool:
        end = time.time() + timeout
        while time.time() < end:
            try:
                if predicate():
                    return True
            except Exception:
                pass
            time.sleep(interval)
        return False

    def top_activity(self) -> str:
        out = self.adb("shell", "dumpsys", "activity", "activities")
        for line in out.splitlines():
            if "topResumedActivity" in line or "mResumedActivity" in line:
                return line.strip()
        return ""

    def visible_blob(self) -> str:
        root = self.dump()
        parts = self.all_texts(root) + self.all_descs(root)
        return " | ".join(part for part in parts if part)


def center(bounds: str) -> tuple[int, int]:
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    if not match:
        raise ValueError(f"bad bounds: {bounds}")
    return (int(match[1]) + int(match[3])) // 2, (int(match[2]) + int(match[4])) // 2


def sdk_tool(name: str) -> str | None:
    found = subprocess.run(["which", name], text=True, capture_output=True)
    if found.returncode == 0:
        return found.stdout.strip()

    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or ""
    if not sdk:
        return None

    candidates = [
        Path(sdk) / "platform-tools" / name,
        Path(sdk) / "emulator" / name,
    ]
    build_tools = Path(sdk) / "build-tools"
    if build_tools.is_dir():
        for version in sorted(build_tools.iterdir(), reverse=True):
            candidates.append(version / name)

    for candidate in candidates:
        if candidate.exists():
            return str(candidate)
    return None
