---
name: pull-request
description: Use before you write a PR or an issue, and before you merge a PR.
---

# Pull request and issue

The rules are in `CONTRIBUTING.md`: Text for outside readers, Pull requests, Landing commit message and Issues. The reader has only the repo and your text. The reader did not see the conversation. This skill gives the procedure.

## Before you open

1. Make sure that the commits are done.
2. Check the scope. The PR must hold one group of decisions that a reviewer can judge alone. If it holds two groups, split it into two PRs.

## Write the text

- For a PR, follow Pull requests and Landing commit message in `CONTRIBUTING.md`. Run the cold-read check on any separate reviewer comment. Post that comment only with approval.
- For an issue, follow Issues in `CONTRIBUTING.md`.
- Write a commit hash as plain text. Do not put it in backticks. GitHub links a plain hash to its commit, but it does not link a hash in a code span.

## Sources of the reason

Do these steps before you publish a new or changed statement of the reason. This applies to a PR body, and to the Rejected and Costs of an issue that you drafted. You publish a statement when you open a PR, edit a PR body or post an issue.

1. Find the source of each statement, also of a statement with no source mark yet.
2. For each statement that only the conversation supports, check the words of the decision maker. Show the proposed statement to the user before publishing it.
3. If the conversation has no such words, delete the statement. You can ask an open question, for example "Why this choice?". Do not name an option or a reason that the decision maker did not name.

## Cold-read check

Run this check on the title and the body before you submit.

1. Read the text again. Use only the diff and the repo. Do not use the conversation.
2. Find each phrase that points to the conversation. Examples: "as you said", "earlier", "the above", "option B", "this time", "as discussed". Rewrite it with the fact that it points to, or link a commit, an issue or a doc section.
3. Find each name or abbreviation that you or the user made up in the conversation. Replace it with the term in `docs/design/GLOSSARY.md`. If no term exists, write the full description.
4. Check each claim. The diff, the repo or a linked source must support it. For a statement that ends with a GitHub account or `(agent)`, see Sources of the reason in `CONTRIBUTING.md`, and the steps above.

## Labels

If labels are appropriate, read their descriptions with `gh label list`. Use an existing label that matches the change.

## After you open

Report the PR or issue number and the branch.

## Before the merge

Follow Merging in `CONTRIBUTING.md`. Ask the user before you merge, and before you change a PR body.

- The final diff of a PR: `gh pr diff <number>`.
- To update a body, write it. Do the steps in Sources of the reason, and run the cold-read check on it. Then run `gh pr edit <number> --body-file <file>`.
- Use squash merge. If the repository defaults do not preserve the PR body, use the merge dialog to set the landing commit message.
