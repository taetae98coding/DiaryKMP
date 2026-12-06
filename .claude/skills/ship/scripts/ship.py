#!/usr/bin/env python3
"""ship 스킬의 Git 절차 가운데 순서와 조건이 정해져 있는 부분을 맡는다. 컨플릭 해결과 커밋 분리처럼 판단이 필요한 일은 하지 않는다.

사용법
  ship.py sync <대상 브랜치>   원격을 갱신하고 대상 브랜치를 fast-forward한 뒤, 현재 브랜치를 그 위로 autostash 리베이스한다.
  ship.py merge [대상 브랜치]  현재 브랜치를 대상 브랜치에 fast-forward로 머지한다. 생략하면 마지막 sync의 대상 브랜치를 쓴다.
  ship.py info                 마지막 sync의 대상 브랜치와 리베이스 전 커밋(복구 지점)을 출력한다.

종료 코드
  0  끝났다.
  1  조건이 맞지 않거나 실패해 아무것도 바꾸지 않았다(리베이스가 컨플릭이 아닌 이유로 실패했으면 abort로 되돌렸다).
  3  리베이스 도중 컨플릭으로 멈췄다. 리베이스가 진행 중인 상태다.
  4  리베이스는 끝났고 autostash 복원 중 컨플릭이 났다. stash 항목이 남아 있다.

강제 push, 브랜치 삭제, 태그 생성, push는 하지 않는다.
"""

import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]


def git(*args: str, cwd: Path | str = ROOT) -> subprocess.CompletedProcess:
    return subprocess.run(["git", *args], capture_output=True, text=True, cwd=cwd)


def out(*args: str, cwd: Path | str = ROOT) -> str:
    return git(*args, cwd=cwd).stdout.strip()


GIT_DIR = Path(out("rev-parse", "--absolute-git-dir"))
STATE_FILE = GIT_DIR / "diary-ship.json"


def load_state() -> dict:
    try:
        return json.loads(STATE_FILE.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return {}


def fail(message: str, code: int = 1) -> int:
    print(message)
    return code


def current_branch() -> str:
    return out("symbolic-ref", "--quiet", "--short", "HEAD")


def branch_exists(name: str) -> bool:
    return git("rev-parse", "--verify", "--quiet", f"refs/heads/{name}").returncode == 0


def worktree_of(branch: str) -> str | None:
    """브랜치가 체크아웃된 worktree 경로."""
    path = None
    for line in out("worktree", "list", "--porcelain").splitlines():
        if line.startswith("worktree "):
            path = line[len("worktree ") :]
        elif line == f"branch refs/heads/{branch}":
            return path
    return None


def tracked_changes(cwd: Path | str = ROOT) -> list[str]:
    return [line for line in git("status", "--porcelain", cwd=cwd).stdout.splitlines() if line and not line.startswith("??")]


def untracked(cwd: Path | str = ROOT) -> list[str]:
    return [line[3:] for line in git("status", "--porcelain", cwd=cwd).stdout.splitlines() if line.startswith("??")]


def unmerged() -> list[str]:
    return [path for path in out("diff", "--name-only", "--diff-filter=U").splitlines() if path]


def stash_shas() -> list[str]:
    return [sha for sha in out("stash", "list", "--format=%H").splitlines() if sha]


def rebase_in_progress() -> bool:
    return (GIT_DIR / "rebase-merge").exists() or (GIT_DIR / "rebase-apply").exists()


def print_untracked() -> None:
    files = untracked()
    if files:
        print(f"untracked 파일 {len(files)}개는 그대로 둔다: {', '.join(files[:5])}{' …' if len(files) > 5 else ''}")


def fast_forward_target_from_origin(target: str) -> str | None:
    """대상 브랜치를 origin의 같은 브랜치로 fast-forward한다. 문제가 있으면 이유를 돌려준다."""
    remote = f"refs/remotes/origin/{target}"
    if git("rev-parse", "--verify", "--quiet", remote).returncode != 0:
        return None
    if out("rev-parse", target) == out("rev-parse", remote):
        return None
    if git("merge-base", "--is-ancestor", remote, target).returncode == 0:
        print(f"{target}이 origin/{target}보다 앞서 있다. 갱신하지 않는다.")
        return None
    if git("merge-base", "--is-ancestor", target, remote).returncode != 0:
        return f"{target}이 origin/{target}과 갈라져 fast-forward할 수 없다. 갱신하지 않았다."
    worktree = worktree_of(target)
    if worktree:
        result = git("merge", "--ff-only", remote, cwd=worktree)
        if result.returncode != 0:
            return f"{worktree}에서 {target}을 fast-forward하지 못했다: {result.stderr.strip()}"
    else:
        result = git("update-ref", "-m", "ship: fast-forward from origin", f"refs/heads/{target}", out("rev-parse", remote), out("rev-parse", target))
        if result.returncode != 0:
            return f"{target}을 fast-forward하지 못했다: {result.stderr.strip()}"
    print(f"{target}을 origin/{target}으로 fast-forward했다.")
    return None


def command_sync(arguments: list[str]) -> int:
    if len(arguments) != 1:
        return fail("사용법: ship.py sync <대상 브랜치>", 2)
    target = arguments[0]
    if rebase_in_progress():
        return fail("이미 리베이스가 진행 중이다. 먼저 그 리베이스를 끝내거나 중단한다.")
    current = current_branch()
    if not current:
        return fail("HEAD가 브랜치를 가리키지 않는다(detached). 리베이스하지 않았다.")
    if current == target:
        return fail(f"현재 브랜치가 대상 브랜치({target})와 같다. 리베이스할 것이 없다.")
    if not branch_exists(target):
        return fail(f"로컬에 {target} 브랜치가 없다. `git branch -a`로 후보를 확인한다.")

    print_untracked()
    if out("remote").split():
        fetched = git("fetch", "origin")
        if fetched.returncode != 0:
            return fail(f"git fetch origin 실패: {fetched.stderr.strip()}")
        if problem := fast_forward_target_from_origin(target):
            return fail(problem)

    before = out("rev-parse", "HEAD")
    stashes_before = stash_shas()
    state = {"target": target, "branch": current, "before": before}
    STATE_FILE.write_text(json.dumps(state, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"대상 브랜치: {target} ({out('rev-parse', '--short', target)})")
    print(f"현재 브랜치: {current}, 리베이스 전 {before[:9]} (복구 지점)")

    if git("merge-base", "--is-ancestor", target, "HEAD").returncode == 0:
        print("이미 대상 브랜치 위에 있다. 옮긴 커밋이 없다.")
        return 0

    result = git("rebase", "--autostash", target)
    new_stashes = [sha for sha in stash_shas() if sha not in stashes_before]
    if result.returncode != 0:
        conflicts = unmerged()
        if rebase_in_progress() and conflicts:
            print("리베이스 도중 컨플릭으로 멈췄다. sync.md의 `컨플릭 해결`을 따른다.")
            for path in conflicts:
                print(f"    {path}")
            return 3
        if rebase_in_progress():
            git("rebase", "--abort")
            return fail(f"리베이스가 컨플릭이 아닌 이유로 실패해 abort로 되돌렸다: {(result.stderr or result.stdout).strip()}")
        return fail(f"리베이스를 시작하지 못했다: {(result.stderr or result.stdout).strip()}")
    if new_stashes:
        state["autostash"] = new_stashes[0]
        STATE_FILE.write_text(json.dumps(state, ensure_ascii=False, indent=1), encoding="utf-8")
        print("리베이스는 끝났고 autostash 복원 중 컨플릭이 났다. sync.md의 `autostash 복원 컨플릭`을 따른다.")
        print(f"    남은 stash 항목: {new_stashes[0]}")
        for path in unmerged():
            print(f"    {path}")
        return 4
    print(f"컨플릭 없이 리베이스했다. 지금 {out('rev-parse', '--short', 'HEAD')}.")
    return 0


def command_merge(arguments: list[str]) -> int:
    if len(arguments) > 1:
        return fail("사용법: ship.py merge [대상 브랜치]", 2)
    target = arguments[0] if arguments else load_state().get("target")
    if not target:
        return fail("대상 브랜치가 정해지지 않았다. `ship.py merge <대상 브랜치>`로 지정한다.")
    current = current_branch()
    if not current:
        return fail("HEAD가 브랜치를 가리키지 않는다(detached). 머지하지 않았다.")
    if current == target:
        return fail(f"현재 브랜치가 대상 브랜치({target})와 같다. 머지할 것이 없다.")
    if not branch_exists(target):
        return fail(f"로컬에 {target} 브랜치가 없다. `git branch -a`로 후보를 확인한다.")
    if changes := tracked_changes():
        print("커밋되지 않은 변경이 있어 머지하지 않았다.")
        for line in changes[:10]:
            print(f"    {line}")
        return 1
    print_untracked()
    if git("merge-base", "--is-ancestor", target, "HEAD").returncode != 0:
        return fail(f"{target}이 현재 브랜치의 조상이 아니다. 리베이스되지 않았거나 그 뒤에 {target}이 움직였다. 동기화부터 다시 한다.")
    old, new = out("rev-parse", target), out("rev-parse", "HEAD")
    if old == new:
        print(f"{target}이 이미 현재 브랜치와 같은 커밋이다. 머지할 것이 없다.")
        return 0

    worktree = worktree_of(target)
    if worktree:
        if changes := tracked_changes(worktree):
            print(f"{target}이 체크아웃된 {worktree}에 커밋되지 않은 변경이 있어 머지하지 않았다.")
            for line in changes[:10]:
                print(f"    {line}")
            return 1
        result = git("merge", "--ff-only", current, cwd=worktree)
    else:
        result = git("update-ref", "-m", f"ship: fast-forward to {current}", f"refs/heads/{target}", new, old)
    if result.returncode != 0:
        return fail(f"fast-forward 머지에 실패했다. {target}은 바뀌지 않았다: {result.stderr.strip()}")
    count = out("rev-list", "--count", f"{old}..{new}")
    print(f"{target}을 {old[:9]}에서 {new[:9]}로 fast-forward했다. 커밋 {count}개.")
    return 0


def command_info() -> int:
    state = load_state()
    if not state:
        print("기록된 sync가 없다.")
        return 0
    print(f"대상 브랜치: {state.get('target')}")
    print(f"리베이스 전 커밋(복구 지점): {state.get('before')} ({state.get('branch')})")
    if state.get("autostash"):
        print(f"autostash 항목: {state['autostash']}")
    return 0


def main(arguments: list[str]) -> int:
    command, rest = (arguments[0], arguments[1:]) if arguments else ("", [])
    if command == "sync":
        return command_sync(rest)
    if command == "merge":
        return command_merge(rest)
    if command == "info":
        return command_info()
    print("사용법: ship.py sync <대상 브랜치> | merge [대상 브랜치] | info", file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
