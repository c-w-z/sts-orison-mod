# Doc rules

Keep docs about the current state. Record why a decision changes in the [PR body](../CONTRIBUTING.md#landing-commit-message). Git holds the earlier versions. Do not maintain a second decision history in the docs.

## Where to write

| Content | Location |
|---|---|
| What the mod does, its dependencies, and its asset permissions | [README](../README.md) |
| How to build, test, or run the project | [Development](development.md) |
| A current design decision and the constraints a change must preserve | [`docs/design/`](design/) |
| A local invariant or a reason that the code cannot show | Code comment near the relevant code |
| Rules that an agent must read before work | [AGENTS.md](../AGENTS.md) |
| Steps for a task that agents repeat | [Skills](../.agents/skills/) |

Write a doc only if it addresses a real question and has a clear update point. Keep each fact in one place. Link to that place instead of copying the fact. Let the code and tests describe details that a reader can check there.

## Precedence

The [design goals](design/goals.md) constrain the design docs. If the code and a design doc disagree, ask the maintainer which to change.

## Writing style

- Write new development docs, comments, commits, and PRs in English. Keep player-facing text in the languages it supports.
- Write one instruction per sentence. Name the actor, the action, and the result when they are not clear from context.
- Use relative links for repository files. Give runnable commands for procedures a contributor must perform.
- Do not write personal paths, account details, or secrets in docs or examples.

The workflow and tracing tools use the [commit-decision-record license notice](licenses/commit-decision-record.txt).
