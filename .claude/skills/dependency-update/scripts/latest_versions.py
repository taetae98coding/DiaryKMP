#!/usr/bin/env python3
"""버전 카탈로그와 Gradle wrapper, iOS SwiftPM 패키지의 최신 버전을 조회해 표로 출력한다.

조회만 하고 파일은 바꾸지 않는다. 어떤 버전으로 올릴지는 dependency-update 스킬의 우선순위가 정한다.
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
import tomllib
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
CATALOG = ROOT / "gradle/libs.versions.toml"
WRAPPER = ROOT / "gradle/wrapper/gradle-wrapper.properties"

REPOSITORIES = (
    ("google", "https://dl.google.com/dl/android/maven2"),
    ("central", "https://repo1.maven.org/maven2"),
    ("plugins", "https://plugins.gradle.org/m2"),
)
SETTINGS_MAVEN = re.compile(r'maven\("(?P<url>https://[^"]+)"\)')
PRERELEASE = re.compile(r"(?i)(alpha|beta|rc|cr|dev|eap|snapshot|pre|preview|milestone|-m\d|\.m\d)")
QUALIFIER_ORDER = {"dev": 0, "snapshot": 0, "eap": 1, "alpha": 2, "a": 2, "beta": 3, "b": 3, "m": 3, "rc": 4, "cr": 4}
SWIFT_PACKAGE = re.compile(
    r'url\s*=\s*url\("(?P<url>[^"]+)"\)\s*,\s*version\s*=\s*exact\(libs\.versions\.(?P<alias>\w+)\.get\(\)\)',
)


def version_key(version: str) -> tuple:
    """숫자는 숫자로, 한정어는 dev < alpha < beta < rc < 정식 순서로 비교한다."""
    parts = re.split(r"[.\-+_]", version.lower())
    key: list[tuple[int, int, str]] = []
    for part in parts:
        for token in re.findall(r"\d+|[a-z]+", part):
            if token.isdigit():
                key.append((2, int(token), ""))
            else:
                key.append((0, QUALIFIER_ORDER.get(token, 1), token))
    # 한정어가 없는 정식 버전이 같은 숫자의 한정어 버전보다 뒤에 오게 한다.
    key.append((1, 0, ""))
    return tuple(key)


def is_prerelease(version: str) -> bool:
    return bool(PRERELEASE.search(version))


def fetch(url: str) -> bytes | None:
    request = urllib.request.Request(url, headers={"User-Agent": "dependency-update-script"})
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            return response.read()
    except (urllib.error.URLError, TimeoutError):
        return None


def repositories() -> list[tuple[str, str]]:
    """기본 저장소에 settings.gradle.kts가 더한 maven 저장소를 붙인다."""
    found = list(REPOSITORIES)
    for match in SETTINGS_MAVEN.finditer((ROOT / "settings.gradle.kts").read_text()):
        found.append((match["url"].split("/")[2], match["url"].rstrip("/")))
    return found


def maven_versions(group: str, artifact: str) -> tuple[str, list[str]]:
    """저장소마다 metadata가 남아 있을 수 있으므로(예: 옮겨 간 KSP) 모든 저장소의 버전을 합친다."""
    path = f"{group.replace('.', '/')}/{artifact}/maven-metadata.xml"
    names: list[str] = []
    versions: set[str] = set()
    for name, base in repositories():
        body = fetch(f"{base}/{path}")
        if body is None:
            continue
        try:
            root = ET.fromstring(body)
        except ET.ParseError:
            continue
        found = {node.text for node in root.iter("version") if node.text}
        if found:
            names.append(name)
            versions |= found
    return ",".join(names), sorted(versions)


def git_tag_versions(url: str) -> tuple[str, list[str]]:
    try:
        output = subprocess.run(
            ["git", "ls-remote", "--tags", "--refs", url],
            capture_output=True,
            text=True,
            timeout=60,
            check=True,
        ).stdout
    except (subprocess.SubprocessError, OSError):
        return "", []
    tags = [line.rsplit("refs/tags/", 1)[-1] for line in output.splitlines()]
    return "git tags", [tag.removeprefix("v") for tag in tags if re.match(r"v?\d", tag)]


def gradle_versions() -> tuple[str, list[str]]:
    import json

    body = fetch("https://services.gradle.org/versions/all")
    if body is None:
        return "", []
    entries = json.loads(body)
    versions = [
        entry["version"]
        for entry in entries
        if not entry.get("snapshot") and not entry.get("nightly") and not entry.get("broken")
        and not entry.get("releaseNightly")
    ]
    return "services.gradle.org", versions


def coordinates(catalog: dict) -> dict[str, tuple[str, str]]:
    """[versions] alias마다 그 버전을 쓰는 첫 library나 plugin의 좌표를 찾는다."""
    found: dict[str, tuple[str, str]] = {}
    for entry in catalog.get("libraries", {}).values():
        if not isinstance(entry, dict):
            continue
        ref = entry.get("version", {}).get("ref") if isinstance(entry.get("version"), dict) else None
        if ref is None or ref in found:
            continue
        if "module" in entry:
            group, artifact = entry["module"].split(":")
        else:
            group, artifact = entry["group"], entry["name"]
        found[ref] = (group, artifact)
    for entry in catalog.get("plugins", {}).values():
        if not isinstance(entry, dict):
            continue
        ref = entry.get("version", {}).get("ref") if isinstance(entry.get("version"), dict) else None
        if ref is None or ref in found:
            continue
        found[ref] = (entry["id"], f"{entry['id']}.gradle.plugin")
    return found


def swift_packages() -> dict[str, str]:
    packages: dict[str, str] = {}
    for script in ROOT.glob("**/build.gradle.kts"):
        if "/build/" in str(script):
            continue
        for match in SWIFT_PACKAGE.finditer(script.read_text()):
            packages.setdefault(match["alias"], match["url"])
    return packages


def is_variant(version: str) -> bool:
    """`0.8.0-0.6.x-compat`, `33.0-jre`처럼 사전 출시가 아닌 한정어가 붙은 별도 배포판이다."""
    return not is_prerelease(version) and bool(re.search(r"[a-zA-Z]", version))


def summarize(current: str, versions: list[str]) -> tuple[str, str]:
    # 지금 쓰는 배포판과 같은 갈래만 비교한다.
    versions = [v for v in versions if is_variant(v) == is_variant(current)]
    stable = [v for v in versions if not is_prerelease(v)]
    latest_stable = max(stable, key=version_key, default="")
    latest_any = max(versions, key=version_key, default="")
    prerelease = latest_any if latest_any and latest_any != latest_stable else ""
    return latest_stable, prerelease


def candidate(current: str, stable: str, prerelease: str) -> str:
    """안정 버전을 쓰면 최신 안정, 사전 출시를 쓰면 더 새 안정 버전이나 없을 때 최신 사전 출시를 고른다.

    Kotlin·Compose Multiplatform 제약은 반영하지 않는다. 그 판단은 스킬의 우선순위가 한다.
    """
    newer_stable = stable if stable and version_key(stable) > version_key(current) else ""
    if not is_prerelease(current):
        return newer_stable
    return newer_stable or prerelease


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--all", action="store_true", help="후보가 없는 항목도 출력한다")
    args = parser.parse_args()

    catalog = tomllib.loads(CATALOG.read_text())
    versions: dict[str, str] = catalog.get("versions", {})
    maven = coordinates(catalog)
    swift = swift_packages()

    jobs: dict[str, object] = {}
    with ThreadPoolExecutor(max_workers=16) as pool:
        wrapper = re.search(r"gradle-([\d.]+(?:-[\w.]+)?)-(?:bin|all)\.zip", WRAPPER.read_text())
        if wrapper:
            jobs["(gradle wrapper)"] = (wrapper[1], "gradle", pool.submit(gradle_versions))
        for alias, current in versions.items():
            if alias in maven:
                group, artifact = maven[alias]
                jobs[alias] = (current, f"{group}:{artifact}", pool.submit(maven_versions, group, artifact))
            elif alias in swift:
                jobs[alias] = (current, swift[alias], pool.submit(git_tag_versions, swift[alias]))
            else:
                jobs[alias] = (current, "", None)
        # Android와 iOS가 같은 alias를 쓰면 SwiftPM 패키지도 따로 조회한다.
        for alias, url in swift.items():
            if alias in maven:
                jobs[f"{alias} (SwiftPM)"] = (versions[alias], url, pool.submit(git_tag_versions, url))

        rows = []
        for alias, (current, source, future) in jobs.items():
            if future is None:
                rows.append((alias, current, "-", "-", "-", "조회 대상 없음"))
                continue
            repository, found = future.result()
            if not found:
                rows.append((alias, current, "?", "?", "?", f"조회 실패: {source}"))
                continue
            stable, prerelease = summarize(current, found)
            if prerelease and version_key(prerelease) <= version_key(current):
                prerelease = ""
            target = candidate(current, stable, prerelease)
            if target or args.all:
                rows.append((alias, current, target or "-", stable or "-", prerelease or "-", f"{repository} {source}"))

    header = ("alias", "현재", "후보", "최신 안정", "더 새 사전 출시", "출처")
    widths = [max(len(str(row[i])) for row in [header, *rows]) for i in range(len(header))]
    for row in [header, *rows]:
        print("  ".join(str(cell).ljust(width) for cell, width in zip(row, widths)).rstrip())
    return 0


if __name__ == "__main__":
    sys.exit(main())
