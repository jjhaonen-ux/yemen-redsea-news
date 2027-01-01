#!/usr/bin/env python3
"""Tap an element by its visible text or description on the CI emulator."""
import re, subprocess, sys, time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.run(["adb", *args], capture_output=True, text=True, check=True).stdout


def tap(label):
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        for node in ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml")).iter("node"):
            if label in (node.get("text"), node.get("content-desc")):
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
                adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
                time.sleep(3)
                return
        time.sleep(3)
    sys.exit(f"not on screen: {label}")


tap(sys.argv[1])
