# Claude Code 하네스

이 저장소의 지침, 규칙, 스킬, 서브에이전트, hook의 구성이다. 하네스를 고칠 때만 읽는다. 작업 지침은 [CLAUDE.md](../CLAUDE.md)가 소유한다.

## 계층

계층마다 맡는 일이 다르다. 같은 내용을 두 계층에 적지 않고, 소유한 쪽을 링크한다.

| 계층 | 맡는 일 | 불러오는 시점 |
| --- | --- | --- |
| `CLAUDE.md` | 모든 세션이 알아야 하는 판단 기준과 라우팅. 200줄을 넘기지 않는다 | 항상 |
| 규칙 (`rules/`) | 코드 영역별 규칙 | `paths`에 맞는 파일을 다룰 때 |
| 스킬 (`skills/`) | 여러 단계로 이뤄진 절차 | 그 절차를 수행할 때 |
| 서브에이전트 (`agents/`) | 별도 세션에서 하는 읽기 전용 검토 | 스킬이 위임할 때 |
| hook (`hooks/`) | 어기면 안 되는 금지와 자동 실행. 지침으로 부탁하지 않고 막는다 | 도구 호출 전, 세션 시작 |

## 구성

```text
CLAUDE.md                  지침
.claude/
  settings.json            hook 등록, 플러그인 설정
  rules/<영역>.md          코드 규칙. frontmatter의 `paths`가 적용 대상이다
  skills/<이름>/           스킬. SKILL.md, 단계별 문서, scripts/, assets/
  skills/android-*         vendor/android-skills에서 골라 건 링크
  agents/<이름>.md         검토 서브에이전트. 지시문과 보고 형식을 소유한다
  hooks/                   hook이 실행하는 스크립트
  scripts/                 여러 스킬과 hook이 함께 쓰는 스크립트
  references/              여러 스킬과 지침이 함께 참조하는 문서
  vendor/android-skills/   android/skills 저장소의 미러. 고치지 않는다
```

## 고치는 방법

### 지침

`CLAUDE.md`에는 코드에서 유추할 수 없고 모든 작업에 걸리는 내용만 둔다. 절차는 스킬로, 영역별 규칙은 규칙 문서로, 반드시 지켜야 하는 금지는 hook으로 옮긴다.

### 규칙

- 규칙 문서를 더하면 frontmatter에 `paths`를 적고 `CLAUDE.md`의 `코드 규칙` 표에 한 줄을 더한다. `paths`는 저장소 루트 기준 glob의 YAML 목록이며, 맞는 파일을 읽거나 고칠 때 문서를 불러온다. `paths`가 없는 문서는 모든 세션에 항상 불러오므로 두지 않는다.
- 어노테이션이나 API 사용처럼 경로로 가릴 수 없는 대상은 가장 가까운 경로를 `paths`에 적고, 정확한 대상은 표에 적는다.
- 규칙에는 이유를 함께 적는다. 다른 문서가 소유한 규칙은 반복하지 않고 링크한다.

### 스킬

- 디렉터리 이름과 `name`을 같게 한다. `description`은 무엇을 하는지와 언제 쓰는지를 앞쪽에 적고, 세션마다 스킬 목록으로 불러오므로 200자 안팎으로 유지한다. 인자를 받는 스킬에는 `argument-hint`를 적는다.
- `SKILL.md`는 500줄을 넘기지 않는다. 일부 경우에만 읽는 내용은 스킬 안의 별도 파일로 나누고 언제 읽는지를 `SKILL.md`에 적는다.
- 스킬 하나만 쓰는 스크립트는 그 스킬의 `scripts/`에, 둘 이상이 쓰는 스크립트는 `.claude/scripts/`에 둔다.
- 스킬 이름은 하는 일의 종류를 드러낸다. 제1원칙의 산출물을 만드는 단계는 `<산출물>-wave`, 통과를 판정하는 스킬은 `gate`와 `audit`, 내보내는 스킬은 `ship`, 의존성 버전을 올리는 스킬은 `dependency-update`다.
- 스킬을 더하거나 이름을 바꾸면 `CLAUDE.md`의 단계 순서를 함께 맞춘다.
- Android 참고 스킬은 `vendor/android-skills`를 새 버전으로 통째로 바꾼 뒤, 쓸 스킬만 `skills/android-<분류>-<이름>`으로 링크한다.

### 서브에이전트

- 검토 지시문과 보고 형식은 `agents/<이름>.md`의 본문이 소유한다. 스킬은 `subagent_type`과 넘길 입력만 적고 지시문을 반복하지 않는다.
- 검토 에이전트는 `tools`를 읽기 도구로 제한하고 `model`을 정의에 고정한다.
- 에이전트 정의를 더하거나 고치면 세션을 다시 시작해야 반영된다.

### hook

- 스크립트는 `hooks/`에 두고 `settings.json`에 등록한다. 도구 호출을 막을 때는 `hookSpecificOutput.permissionDecision: deny` JSON을 출력한다.
- 지침에 같은 금지를 반복해 강조하고 있다면 hook으로 옮길 신호다. 반대로 선호 수준의 내용은 hook으로 만들지 않는다.

### 검증과 종료

기계가 판정할 수 있는 일은 스크립트가 맡고, 스킬에는 판단이 필요한 일만 적는다. 통과 판정은 [scripts/gate.py](scripts/gate.py)가, 리베이스와 머지의 정해진 절차는 [skills/ship/scripts/ship.py](skills/ship/scripts/ship.py)가 맡는다. 무엇이 미검증인지, 어떤 정적 검사를 실행하는지, 통과 기록이 유효한지를 스킬에 글로 다시 적지 않는다.

- 검증 대상 경로, 테스트 입력 경로, 검사별 실행 조건을 바꾸려면 `gate.py`의 상수를 고친다. 하네스 경로(`.claude/`, `CLAUDE.md`)는 검증 대상이 아니므로, 하네스 경로를 옮기면 그 목록을 함께 고친다.
- 새 검사를 더하면 `gate.py check`에 넣고 `gate` 스킬의 `정적 검사` 표에 한 줄을 더한다.
- 통과 기록은 worktree마다 Git 디렉터리의 `diary-gate.json`에, 검사 로그는 `diary-gate-logs/`에 남는다. 기록을 지우면 모든 변경이 다시 미검증이 된다.

## 참고

- [memory와 rules](https://code.claude.com/docs/en/memory)
- [skills](https://code.claude.com/docs/en/skills)
- [subagents](https://code.claude.com/docs/en/sub-agents)
- [hooks](https://code.claude.com/docs/en/hooks)
- [best practices](https://code.claude.com/docs/en/best-practices)
