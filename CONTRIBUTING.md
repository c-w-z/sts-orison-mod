# Contributing to Orison

See [Development](docs/development.md) for local checks and [Doc rules](docs/doc-rules.md) for documentation. Use the [README](README.md#聯絡方式問題回報-contact--issue-reporting) to report a problem.

## Text for outside readers

Write for a reader who cannot see the conversation. Explain the facts that the reader needs. Use the [glossary](docs/design/GLOSSARY.md) for shared terms.

## Issues

For a bug, give the mod version, the steps to reproduce it, and the expected and actual behavior. For a proposal, state the player problem and the result you want.

## Pull requests

- Start a feature branch from `master`. Open a PR into `master` instead of pushing directly to it.
- Keep one group of related decisions per PR. A reviewer must be able to assess the group on its own.
- Explain the decision when you make it.
- List the checks you ran and their results for reviewers. Include a screenshot for a visual change when available. Keep the check report separate from the decision when it is not evidence for the decision.

## Landing commit message

The landing commit is the commit that introduces the PR into `master`. The subject holds the PR title and the body holds the PR description.

### Message format

Use `<type>[!]: <imperative summary>` for the PR title. Use a type such as `feat`, `fix`, `docs`, `refactor`, `test`, `ci`, or `chore`. Use `!` for a breaking change.

Use these sections in the PR body:

| Section | What to write |
|---|---|
| `## Why` | Why the change is needed or why you chose this approach. Omit it if the diff shows the reason. |
| `## Rejected` | A viable option you rejected and why. Include it when it helps explain the main decision. |
| `## Cost` | A downside you accept for the main decision, if relevant. |
| `## Evidence` | A fact not visible in the diff or CI that supports the decision, if relevant. |
| `## Summary` | The change a reader needs to know about. Always include this section. |
| `## Breaking change` | What breaks and what affected users must do. Include it when the title uses `!`. |

### Sources of the reason

Link the source for a reason that depends on facts outside the repo. If the source is a private conversation, get approval for the statement and credit the decision maker. Do not copy private messages into the PR. Do not attribute a reason that the source does not state.

## Merging

The maintainer uses squash merge. Check that the PR description matches the final diff. In the merge dialog, check that the subject contains the PR title and number. Copy the PR description into the message if GitHub does not fill it in. A list of commit messages is not a substitute for the PR description.

## Before you commit

- Check that the branch and changed files match the task. Do not include build output, local settings, or game logs.
- Run the smallest checks that cover the change. For game UI changes, check the result in the game or say what you could not check.
- Update the docs affected by the change. Keep the earlier decision and its reason in Git history.
