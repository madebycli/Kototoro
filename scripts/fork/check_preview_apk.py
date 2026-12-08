#!/usr/bin/env python3
"""Checks a fork preview APK before it is handed out.

usage: python3 scripts/fork/check_preview_apk.py [--app-id ID] <preview.apk>

ID is the expected application id, org.skepsun.kototoro.preview by default (the release builds made in the
Clio repository use io.github.madebycli.clionext).

- the package is ID and the app is not debuggable
- every content provider authority the app declares starts with ID (resource references resolved), so the
  preview installs beside a normal Kototoro; entries inside <queries> are lookups, not declarations
- the sync account type is the preview's own
Exits with 1 and lists the problems otherwise.
"""
import glob
import os
import re
import subprocess
import sys


def aapt2() -> str:
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or "/opt/android-sdk"
    tools = sorted(glob.glob(os.path.join(sdk, "build-tools", "*", "aapt2")))
    if not tools:
        sys.exit("aapt2 not found under " + sdk)
    return tools[-1]


def run(*args: str) -> str:
    return subprocess.run(args, check=True, capture_output=True, text=True).stdout


def main() -> int:
    args = sys.argv[1:]
    app_id = "org.skepsun.kototoro.preview"
    if len(args) == 3 and args[0] == "--app-id":
        app_id = args[1]
        args = args[2:]
    if len(args) != 1:
        print(__doc__)
        return 2
    apk = args[0]
    tool = aapt2()
    tree = run(tool, "dump", "xmltree", "--file", "AndroidManifest.xml", apk)
    resources = run(tool, "dump", "resources", apk)

    values = {}
    names = {}
    current = None
    for line in resources.splitlines():
        m = re.match(r"\s*resource (0x[0-9a-f]+) (\S+)", line)
        if m:
            current = m.group(1)
            names[m.group(2)] = current
            continue
        m = re.match(r'\s*\(\) "(.*)"$', line)
        if m and current and current not in values:
            values[current] = m.group(1)

    problems = []
    package = re.search(r'package="([^"]+)"', tree)
    if not package or package.group(1) != app_id:
        problems.append("package is not " + app_id + ": " + (package.group(1) if package else "?"))
    if re.search(r"debuggable\(0x0101000f\)=\(type 0x12\)0xffffffff", tree):
        problems.append("app is debuggable")

    stack = []
    for line in tree.splitlines():
        m = re.match(r"(\s*)E: (\S+)", line)
        if m:
            depth = len(m.group(1))
            while stack and stack[-1][0] >= depth:
                stack.pop()
            stack.append((depth, m.group(2)))
            continue
        m = re.search(r"authorities\(0x01010018\)=(?:\"([^\"]*)\"|@(0x[0-9a-f]+))", line)
        if not m or any(name == "queries" for _, name in stack):
            continue
        authority = m.group(1) if m.group(1) is not None else values.get(m.group(2), m.group(2))
        for part in authority.split(";"):
            if not part.startswith(app_id + "."):
                problems.append("provider authority not unique to the preview: " + part)

    account_id = names.get("string/account_type_sync")
    account = values.get(account_id) if account_id else None
    if account is None:
        problems.append("sync account type not found")
    elif account in ("org.kototoro.sync", "org.kototoro.debug.sync", "org.kototoro.nightly.sync"):
        problems.append("sync account type not unique to the preview: " + account)

    if problems:
        print("\n".join("FAIL " + p for p in problems))
        return 1
    print("OK " + package.group(1))
    return 0


if __name__ == "__main__":
    sys.exit(main())
