#!/usr/bin/env python3
"""검증과 종료 단계에서 기계적으로 판정할 수 있는 일을 모두 맡는다.

무엇을 검증해야 하는지, 어떤 검사를 실행하는지, 통과했는지를 스킬이 글로 판단하지 않고 이 스크립트가 정한다.
스킬에는 검토 결과를 어떻게 반영할지처럼 판단이 필요한 일만 남긴다.

지문
  기준 커밋(기준 브랜치와 갈라진 지점) 이후 바뀐 파일마다, 그 파일의 -U0 diff에서 줄 번호와 blob ID를 뺀 내용의 해시를 지문으로 삼는다.
  staged, unstaged, untracked, 이미 커밋한 변경을 구분하지 않는다. 줄 번호를 보지 않으므로 같은 변경을 여러 커밋으로 나누거나
  컨플릭 없이 리베이스해도 지문이 유지되고, 컨플릭을 해결해 내용이 달라진 파일은 지문이 달라져 다시 검증 대상이 된다.

기록 (worktree마다 `git rev-parse --absolute-git-dir` 아래 diary-gate.json)
  verify  gate 스킬을 통과한 파일별 지문. 지문이 기록과 다른 파일이 `미검증 파일`이고, 검토와 정적 검사는 미검증 파일만 본다.
  static  check가 통과한 시점의 전체 지문. record verify는 지금 상태가 이것과 같을 때만 기록한다.
  test    test가 통과한 시점의 테스트 입력 전체(작업 트리에서 테스트 입력이 아닌 경로를 뺀 것)의 해시.
          새 base의 파일이 들어오는 리베이스 뒤에는 무효가 되고, 같은 작업 트리를 여러 커밋으로 나누면 유지된다.

기준 브랜치는 origin/HEAD가 가리키는 브랜치(없으면 develop)다. 그 브랜치에서 작업 중이면 upstream을 기준으로 삼는다.

사용법
  gate.py status           지금 상태와 다음에 할 일을 출력한다.
  gate.py plan             포맷을 적용한 뒤(spotlessApply) 검토 대상과 실행할 정적 검사를 출력한다.
  gate.py check            미검증 파일에 해당하는 정적 검사를 실행한다. 포맷, detekt, 의존성 baseline, 모듈 의존 규칙,
                           바뀐 모듈의 테스트, Supabase PL/pgSQL 검사, TC ID 추적 검사.
  gate.py record verify    check가 지금 상태에서 통과했을 때만 verify 통과를 기록한다. 검토 반영까지 끝난 뒤 실행한다.
  gate.py test             verify가 통과한 상태에서 저장소 전체 테스트, 의존성 baseline, 모듈 의존 규칙, class 파일 이름 검사를
                           실행하고, 통과하면 기록한다.
  gate.py tasks <태스크>…  미검증 .kt 파일이 속한 모듈의 Gradle 태스크 경로를 출력한다. 예: gate.py tasks jvmTest testAndroidHostTest
  gate.py guard-commit     커밋 hook용. 검증이 필요한 미커밋 변경이 있는데 verify나 test 기록이 맞지 않으면 이유를 출력하고 1로 끝난다.
"""

import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SELF = ".claude/scripts/gate.py"
CHUNK = 200

# 검증이 필요 없는 경로. 하네스, CI 설정, 사이트, 그리고 스펙·디자인·테스트 케이스가 아닌 문서다.
HARNESS = re.compile(r"^(\.claude/|\.github/|site/)|^CLAUDE\.md$")
PRODUCT_DOC = re.compile(r"^docs/(spec|design|testcase)/")
# test가 실행하는 검사의 입력이 아닌 경로. 여기에 없는 경로는 테스트 입력으로 본다.
TEST_EXCLUDE = re.compile(r"^(docs|site|supabase|iosApp|config/detekt|\.github|\.claude)/|\.md$")
TEST_SOURCE = re.compile(r"/src/[A-Za-z]*[Tt]est[A-Za-z]*/")
RULE_REVIEW = re.compile(r"\.kts?$|^supabase/(migrations|functions)/")
DEPENDENCY_INPUT = re.compile(r"^(gradle/libs\.versions\.toml|settings\.gradle\.kts|build-logic/.*|(.*/)?build\.gradle\.kts)$")
PROJECT_GUARD_BASELINE = "projectguard-baseline.yml"
DETEKT_ALL = re.compile(r"^(config/detekt|build-logic)/")
TC_ID = re.compile(r"TC-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
TEST_TASK_SOURCE_SET = {"jvmTest": "jvmTest", "testAndroidHostTest": "androidHostTest"}
# 뒤의 네 갈래는 ProjectGuard다. 위반마다 나오는 모듈·의존·이유 줄과 위반 수, 루트 build.gradle.kts가 내는 baseline·대상 경로 오류를 고른다.
FAILURE_LINE = re.compile(r" FAILED$|^e: |^FAILURE:|What went wrong|^> .*[Ff]ailed|^\S+ - .* at .*\.kt:\d+|^\s*(Module|Match) -> |^\s*Reason: |Found \d+ fatal match|^(> )?projectGuard ")


def git(*args: str, env: dict | None = None, check: bool = True) -> str:
    result = subprocess.run(["git", *args], capture_output=True, text=True, env=env)
    if check and result.returncode != 0:
        raise SystemExit(f"git {' '.join(args)} 실패: {result.stderr.strip()}")
    return result.stdout


os.chdir(ROOT)
GIT_DIR = Path(git("rev-parse", "--absolute-git-dir").strip())
STATE_FILE = GIT_DIR / "diary-gate.json"
LOG_DIR = GIT_DIR / "diary-gate-logs"


def needs_verify(path: str) -> bool:
    if HARNESS.search(path):
        return False
    return not path.endswith(".md") or PRODUCT_DOC.match(path) is not None


def sha(text: str) -> str:
    return hashlib.sha1(text.encode("utf-8", errors="surrogateescape")).hexdigest()


def base_commit() -> tuple[str, str]:
    branch = git("symbolic-ref", "--quiet", "--short", "refs/remotes/origin/HEAD", check=False).strip() or "origin/develop"
    branch = branch.removeprefix("origin/")
    current = git("symbolic-ref", "--quiet", "--short", "HEAD", check=False).strip()
    if current == branch:
        upstream = git("rev-parse", "--abbrev-ref", "@{u}", check=False).strip()
        commit = git("merge-base", "HEAD", upstream, check=False).strip() if upstream else ""
        return branch, commit or git("rev-parse", "HEAD").strip()
    for candidate in (branch, f"origin/{branch}"):
        commit = git("merge-base", "HEAD", candidate, check=False).strip()
        if commit:
            return branch, commit
    return branch, git("rev-parse", "HEAD").strip()


class Snapshot:
    """untracked 파일까지 담은 임시 index로 본 지금 작업 트리."""

    def __init__(self) -> None:
        self.branch, self.base = base_commit()
        handle, index = tempfile.mkstemp(prefix="diary-gate-index-")
        os.close(handle)
        try:
            source = GIT_DIR / "index"
            if source.exists():
                Path(index).write_bytes(source.read_bytes())
            else:
                os.unlink(index)
            self.env = {**os.environ, "GIT_INDEX_FILE": index}
            git("add", "-A", env=self.env)
            self.changed = [
                path for path in git("-c", "core.quotePath=false", "diff", "--cached", "--name-only", "--no-renames", self.base, env=self.env).splitlines() if path
            ]
            self.fingerprints = self._fingerprints([path for path in self.changed if needs_verify(path)])
            self.test_hash = self._test_hash()
        finally:
            if os.path.exists(index):
                os.unlink(index)

    def _fingerprints(self, paths: list[str]) -> dict[str, str]:
        result: dict[str, str] = {}
        for start in range(0, len(paths), CHUNK):
            chunk = paths[start : start + CHUNK]
            diff = subprocess.run(
                ["git", "-c", "core.quotePath=false", "diff", "--cached", "-U0", "--no-renames", "--no-color", "--no-ext-diff", self.base, "--", *chunk],
                capture_output=True,
                env=self.env,
            ).stdout.decode("utf-8", errors="surrogateescape")
            blobs = {}
            for line in git("-c", "core.quotePath=false", "ls-files", "-s", "--", *chunk, env=self.env).splitlines():
                meta, _, path = line.partition("\t")
                blobs[path] = meta.split()[1]
            for block in re.split(r"(?m)^(?=diff --git a/)", diff):
                if not block.startswith("diff --git a/"):
                    continue
                header, _, body = block.partition("\n")
                names = header[len("diff --git a/") :]
                path = names[: (len(names) - 3) // 2]
                lines = ["@@" if line.startswith("@@") else line for line in body.split("\n") if not line.startswith("index ")]
                # 바이너리는 diff에 내용이 없으므로 새 blob ID로 가른다.
                if any(line.startswith("Binary files ") for line in lines):
                    lines.append(blobs.get(path, "deleted"))
                result[path] = sha("\n".join(lines))
        return result

    def _test_hash(self) -> str:
        tree = git("write-tree", env=self.env).strip()
        entries = [line for line in git("-c", "core.quotePath=false", "ls-tree", "-r", "--full-tree", tree).splitlines() if not TEST_EXCLUDE.search(line.partition("\t")[2])]
        return sha("\n".join(entries))

    @property
    def digest(self) -> str:
        return sha(json.dumps(self.fingerprints, sort_keys=True))

    def stale(self, state: dict) -> list[str]:
        verified = state.get("verify", {})
        return sorted(path for path, fingerprint in self.fingerprints.items() if verified.get(path) != fingerprint)

    def test_targets(self) -> list[str]:
        return [path for path in self.changed if not TEST_EXCLUDE.search(path)]

    def test_passed(self, state: dict) -> bool:
        return not self.test_targets() or state.get("test") == self.test_hash


def load_state() -> dict:
    try:
        return json.loads(STATE_FILE.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return {}


def save_state(state: dict) -> None:
    STATE_FILE.write_text(json.dumps(state, ensure_ascii=False, indent=1, sort_keys=True), encoding="utf-8")


def exists(path: str) -> bool:
    return (ROOT / path).is_file()


def module_of(path: str) -> str | None:
    """파일에서 가장 가까운 상위의 build.gradle.kts 디렉터리. 디렉터리 경로가 곧 Gradle 경로다. 루트와 build-logic은 모듈이 아니다."""
    if path.startswith("build-logic/"):
        return None
    directory = os.path.dirname(path)
    while directory:
        if (ROOT / directory / "build.gradle.kts").is_file():
            return directory
        directory = os.path.dirname(directory)
    return None


def module_tasks(stale: list[str], task: str) -> list[str]:
    modules = sorted({module for path in stale if path.endswith(".kt") and exists(path) and (module := module_of(path))})
    source_set = TEST_TASK_SOURCE_SET.get(task)
    return [f":{module.replace('/', ':')}:{task}" for module in modules if source_set is None or (ROOT / module / "src" / source_set).is_dir()]


def gradle_plan(stale: list[str]) -> dict[str, list[str]]:
    plan: dict[str, list[str]] = {}
    if any(DETEKT_ALL.match(path) for path in stale):
        plan["detekt"] = ["detekt"]
    elif tasks := module_tasks(stale, "detekt"):
        plan["detekt"] = tasks
    if any(DEPENDENCY_INPUT.match(path) for path in stale):
        plan["의존성 baseline"] = ["dependencyGuard"]
    if any(DEPENDENCY_INPUT.match(path) or path == PROJECT_GUARD_BASELINE for path in stale):
        plan["모듈 의존 규칙"] = ["projectGuardAggregateCheck"]
    if tasks := module_tasks(stale, "jvmTest") + module_tasks(stale, "testAndroidHostTest"):
        plan["바뀐 모듈의 테스트"] = tasks
    return plan


def needs_format(stale: list[str]) -> bool:
    return any(path.endswith((".kt", ".kts")) and exists(path) for path in stale)


def needs_supabase(stale: list[str]) -> bool:
    return any(path.startswith("supabase/migrations/") for path in stale)


def needs_trace(stale: list[str]) -> bool:
    return any(path.startswith("docs/testcase/") or (path.endswith(".kt") and TEST_SOURCE.search(f"/{path}")) for path in stale)


def run_logged(name: str, command: list[str]) -> tuple[bool, Path]:
    LOG_DIR.mkdir(exist_ok=True)
    log = LOG_DIR / f"{name}.log"
    with log.open("w", encoding="utf-8") as output:
        result = subprocess.run(command, stdout=output, stderr=subprocess.STDOUT)
    return result.returncode == 0, log


def failure_excerpt(log: Path, limit: int = 40) -> str:
    lines = log.read_text(encoding="utf-8", errors="replace").splitlines()
    picked = [line for line in lines if FAILURE_LINE.search(line)]
    if not picked:
        picked = lines[-limit:]
    return "\n".join(f"    {line}" for line in picked[:limit])


def report(label: str, passed: bool, log: Path | None = None) -> bool:
    print(f"{'통과' if passed else '실패'}: {label}")
    if not passed and log is not None:
        print(failure_excerpt(log))
        print(f"    전체 로그: {log}")
    return passed


def trace_slugs(stale: list[str]) -> list[str]:
    """미검증 문서의 slug와, 미검증 테스트 코드가 참조하는 TC ID가 있는 테스트 케이스 문서의 slug."""
    slugs = {Path(path).stem for path in stale if PRODUCT_DOC.match(path) and Path(path).stem != "README"}
    ids = set()
    for path in stale:
        if path.endswith(".kt") and TEST_SOURCE.search(f"/{path}") and exists(path):
            ids.update(TC_ID.findall((ROOT / path).read_text(encoding="utf-8", errors="ignore")))
    if ids:
        for document in sorted((ROOT / "docs" / "testcase").glob("*.md")):
            if ids.intersection(TC_ID.findall(document.read_text(encoding="utf-8", errors="ignore"))):
                slugs.add(document.stem)
    return sorted(slugs)


def print_list(title: str, paths: list[str]) -> None:
    if paths:
        print(f"  {title}:")
        for path in paths:
            print(f"    {path}")


def command_status() -> int:
    snapshot, state = Snapshot(), load_state()
    stale = snapshot.stale(state)
    print(f"기준: {snapshot.branch} ({snapshot.base[:9]})")
    print(f"검증 대상 변경: {len(snapshot.fingerprints)}개 파일, 미검증 {len(stale)}개")
    if stale:
        print("verify: 필요")
        for path in stale[:10]:
            print(f"    {path}")
        if len(stale) > 10:
            print(f"    … 외 {len(stale) - 10}개")
    else:
        print("verify: 통과")
    if not snapshot.test_targets():
        print("test:   건너뜀 (기준 브랜치 이후 테스트 입력이 바뀌지 않았다)")
    elif snapshot.test_passed(state):
        print("test:   통과")
    else:
        print("test:   필요")
    if stale:
        print("다음: gate 스킬로 검증")
    elif not snapshot.test_passed(state):
        print("다음: 커밋하려면 ship 스킬의 전체 테스트")
    else:
        print("다음: 커밋할 수 있다")
    return 0


def command_plan() -> int:
    snapshot, state = Snapshot(), load_state()
    if needs_format(snapshot.stale(state)):
        passed, log = run_logged("spotlessApply", ["./gradlew", "spotlessApply", "-q", "--console=plain"])
        if not report("포맷 적용 (spotlessApply)", passed, log):
            return 1
        snapshot = Snapshot()
    stale = snapshot.stale(state)
    if not stale:
        print("미검증 파일이 없다. 검증할 것이 없다.")
        return 0

    present = [path for path in stale if exists(path)]
    deleted = [path for path in stale if not exists(path)]
    rule = [path for path in present if RULE_REVIEW.search(path)]
    documents = [path for path in present if PRODUCT_DOC.match(path)]
    tests = [path for path in present if path.endswith(".kt") and TEST_SOURCE.search(f"/{path}")]
    product = [path for path in present if path.endswith(".kt") and path not in tests and module_of(path)]

    print(f"기준 커밋: {snapshot.base}")
    print(f"변경 확인: git diff {snapshot.base[:12]} -- <경로>   (untracked 파일은 전체가 변경이다)")
    print()
    print("[규칙 검토] rule-reviewer" if rule else "[규칙 검토] 대상 없음")
    print_list("대상 파일", rule)
    print()
    if documents or tests or product:
        print("[추적 검토] trace-reviewer")
        print_list("문서", documents)
        print_list("테스트 코드", tests)
        print_list("제품 코드 (사용자가 관찰하는 동작을 바꾼 파일만 대상이다)", product)
        slugs = trace_slugs(stale)
        print(f"  slug: {', '.join(slugs) if slugs else '없음'}   (제품 코드의 slug는 docs/spec/README.md에서 기능 이름으로 찾아 더한다)")
    else:
        print("[추적 검토] 대상 없음")
    print()
    print(f"[정적 검사] {SELF} check")
    checks = (["포맷"] if needs_format(stale) else []) + [f"{label}: {' '.join(tasks)}" for label, tasks in gradle_plan(stale).items()]
    checks += ["Supabase PL/pgSQL 검사"] if needs_supabase(stale) else []
    checks += ["TC ID 추적 검사"] if needs_trace(stale) else []
    for line in checks or ["실행할 검사 없음"]:
        print(f"  {line}")
    if deleted:
        print()
        print(f"[삭제된 파일] {len(deleted)}개. 검토하지 않는다")
        for path in deleted[:5]:
            print(f"    {path}")
        if len(deleted) > 5:
            print(f"    … 외 {len(deleted) - 5}개")
    return 0


def command_check() -> int:
    snapshot, state = Snapshot(), load_state()
    stale = snapshot.stale(state)
    passed = True
    if needs_format(stale):
        ok, log = run_logged("spotlessApply", ["./gradlew", "spotlessApply", "-q", "--console=plain"])
        if not report("포맷 적용 (spotlessApply)", ok, log):
            return 1
        snapshot = Snapshot()
        stale = snapshot.stale(state)
    plan = gradle_plan(stale)
    if plan:
        tasks = [task for group in plan.values() for task in group]
        ok, log = run_logged("check", ["./gradlew", *tasks, "--continue", "--console=plain"])
        passed &= report(" + ".join(plan), ok, log)
    if needs_supabase(stale):
        ok, log = run_logged("supabase", ["supabase/scripts/plpgsql-check.sh"])
        passed &= report("Supabase PL/pgSQL 검사", ok, log)
    if needs_trace(stale):
        ok, log = run_logged("trace", [".claude/scripts/check-testcase-trace.py"])
        passed &= report("TC ID 추적 검사", ok, log)
    if not stale:
        print("미검증 파일이 없어 실행할 검사가 없다.")
    elif not plan and not needs_supabase(stale) and not needs_trace(stale) and not needs_format(stale):
        print("미검증 파일에 해당하는 정적 검사가 없다.")
    if not passed:
        print("정적 검사 실패. 고친 뒤 check를 다시 실행한다.")
        return 1
    snapshot = Snapshot()
    state["static"] = snapshot.digest
    save_state(state)
    print(f"정적 검사 통과. 검토 반영이 끝났으면 `{SELF} record verify`를 실행한다.")
    return 0


def command_record(arguments: list[str]) -> int:
    if arguments != ["verify"]:
        print(f"사용법: {SELF} record verify", file=sys.stderr)
        return 2
    snapshot, state = Snapshot(), load_state()
    if snapshot.stale(state) and state.get("static") != snapshot.digest:
        print(f"정적 검사가 지금 상태에서 통과하지 않았다. `{SELF} check`를 다시 실행한 뒤 기록한다.")
        return 1
    state["verify"] = snapshot.fingerprints
    save_state(state)
    print(f"verify 통과를 기록했다. 검증한 파일 {len(snapshot.fingerprints)}개.")
    return 0


def command_test() -> int:
    snapshot, state = Snapshot(), load_state()
    stale = snapshot.stale(state)
    if stale:
        print(f"verify를 통과하지 않은 파일이 {len(stale)}개 있다. 테스트를 실행하지 않는다. gate 스킬로 검증부터 마친다.")
        return 1
    if not snapshot.test_targets():
        print("건너뜀: 기준 브랜치 이후 테스트 입력이 바뀌지 않았다.")
        return 0
    if snapshot.test_passed(state):
        print("건너뜀: 마지막 통과 뒤 테스트 입력이 바뀌지 않았다.")
        return 0
    ok, log = run_logged("test", ["./gradlew", "jvmTest", "testAndroidHostTest", "dependencyGuard", "projectGuardAggregateCheck", "--continue", "--console=plain"])
    passed = report("저장소 전체 테스트 + 의존성 baseline + 모듈 의존 규칙 (jvmTest, testAndroidHostTest, dependencyGuard, projectGuardAggregateCheck)", ok, log)
    ok, log = run_logged("class-file-name", [".claude/skills/ship/scripts/check-class-file-name.py"])
    passed &= report("class 파일 이름 검사", ok, log)
    if not passed:
        return 1
    after = Snapshot()
    if after.test_hash != snapshot.test_hash:
        print("테스트를 실행하는 동안 테스트 입력이 바뀌었다. 기록하지 않는다. 다시 실행한다.")
        return 1
    state["test"] = after.test_hash
    save_state(state)
    print("test 통과를 기록했다.")
    return 0


def command_tasks(arguments: list[str]) -> int:
    snapshot, state = Snapshot(), load_state()
    stale = snapshot.stale(state)
    for task in arguments or ["detekt"]:
        for path in module_tasks(stale, task):
            print(path)
    return 0


def command_guard_commit() -> int:
    uncommitted = git("-c", "core.quotePath=false", "diff", "HEAD", "--name-only", check=False).splitlines()
    uncommitted += git("-c", "core.quotePath=false", "ls-files", "--others", "--exclude-standard").splitlines()
    targets = sorted({path for path in uncommitted if path and needs_verify(path)})
    if not targets:
        return 0
    snapshot, state = Snapshot(), load_state()
    reasons = []
    if stale := snapshot.stale(state):
        reasons.append(f"verify를 통과하지 않은 파일이 {len(stale)}개 있다. gate 스킬로 검증부터 마친다. 예: {', '.join(stale[:5])}")
    if not snapshot.test_passed(state):
        reasons.append("전체 테스트 통과 기록이 없거나, 기록한 뒤 테스트 입력이 바뀌었다. ship 스킬의 전체 테스트(gate.py test)를 마친다.")
    if not reasons:
        return 0
    print("\n".join(reasons))
    print(f"지금 상태는 `{SELF} status`로 확인한다.")
    return 1


def main(arguments: list[str]) -> int:
    command, rest = (arguments[0], arguments[1:]) if arguments else ("", [])
    if command == "status":
        return command_status()
    if command == "plan":
        return command_plan()
    if command == "check":
        return command_check()
    if command == "record":
        return command_record(rest)
    if command == "test":
        return command_test()
    if command == "tasks":
        return command_tasks(rest)
    if command == "guard-commit":
        return command_guard_commit()
    print(f"사용법: {SELF} status | plan | check | record verify | test | tasks <태스크>… | guard-commit", file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
