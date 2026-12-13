# Development

Install, settings and general use are in the [README](../README.md). The rules for commits, PRs and issues are in [CONTRIBUTING.md](../CONTRIBUTING.md). Design docs are in [design/](design/). How to write docs is in [Doc rules](doc-rules.md). Run the commands below in the repo root.

## First setup

1. Install Git, Node.js 22 or later, a JDK that supports the Java 8 target, and Maven. Use Java 8 to run ModTheSpire.
2. Install Slay the Spire and subscribe to ModTheSpire, BaseMod, and StSLib. See the links in the README.
3. Clone the repo with its image submodule:

   ```sh
   git clone --recurse-submodules https://github.com/c-w-z/sts-orison-mod.git
   cd sts-orison-mod
   ```

4. Use the commands in [Build and test](#build-and-test).

AI assistants use Node.js to run the scripts of the `trace-decision` and `review-design` skills. The `trace-decision` script also reads GitHub with an authenticated GitHub CLI (`gh`). Without it, the script reads only Git.

## Build and test

Run these commands from the repo root in PowerShell. Set `$steamApps` to the `steamapps` path on your machine. The path below is an example.

```powershell
$steamApps = 'C:/Program Files (x86)/Steam/steamapps'
mvn.cmd -ntp "-DSteam.path=$steamApps" test jar:jar
```

This command compiles the mod, runs the Maven tests that exist on the branch, and writes `target/orison.jar`. It does not copy the JAR into the game directory.

To build and install the JAR into your game directory, run:

```powershell
mvn.cmd -ntp "-DSteam.path=$steamApps" package
```

`package` can replace the existing `mods/orison.jar` under the game directory. Back up that JAR first if you need to keep it. Use ModTheSpire to run the mod with its dependencies. Do not load both the local JAR and the Workshop copy in the same session.

The build needs the game and dependency JARs listed in [`pom.xml`](../pom.xml). Check gameplay and UI changes in the game. A Maven build does not verify the rendered UI.

## Folders

| Folder | Content |
|---|---|
| `docs/design/` | Design docs |
| `tools/markdown-links/` | Markdown link check (see [CI](#ci)) |
| `.agents/skills/trace-decision/scripts/` | The script that the `trace-decision` skill runs to collect the commits of code lines (see [CI](#ci)) |
| `.agents/skills/review-design/scripts/` | The script that the `review-design` skill runs to list the landing commits that changed a path (see [CI](#ci)) |
| `tools/pr-description/` | The optional check of the PR body (see [CI](#ci)) |

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs the checks on PRs and on pushes to `master`. The `changes` job decides from the changed files which other jobs run. A skipped job counts as passed. The comments in `ci.yml` and the scripts that the jobs run say what each job checks.

`.github/workflows/pr-description.yml` checks the PR body. The comments in the file say when it runs.

Run the Maven build and tests locally. The game and Workshop JARs in [`pom.xml`](../pom.xml) are not available on GitHub-hosted runners.

When a job fails, reproduce and fix it on your computer:

- `markdown-links`: A relative link points to a missing file, or an anchor matches no heading. Run the link check below, and fix the links that it shows.
- `trace-decision-tool`: A test of `.agents/skills/trace-decision/scripts/` fails on one OS. The failed `trace-decision-tool-os` job names the OS. Run the tests below, and fix the script or the test.
- `review-design-tool`: A test of `.agents/skills/review-design/scripts/` fails on one OS. The failed `review-design-tool-os` job names the OS. Run the tests below, and fix the script or the test.
- `pr-description`: The PR body has no `## Summary` section with text, or a test of `tools/pr-description/` fails. To check a PR body on your computer, set `pr` to the PR number and run `body="$(gh pr view "$pr" --json body --jq .body)" && PR_BODY="$body" node tools/pr-description/check.mjs`. The `&&` stops the check if `gh` fails. Its `--help` text gives the rule. A test can fail after a change to `.github/pull_request_template.md`, because a test reads the template. Run the tests below, and fix the template, the script or the test.

The link check tool is in `tools/markdown-links/`. To run it on your computer, install [Node.js](https://nodejs.org/). Then run:

```sh
npm ci --prefix tools/markdown-links
git ls-files -z '*.md' | xargs -0 tools/markdown-links/node_modules/.bin/remark --use ./tools/markdown-links/check-links.mjs --frail --quiet --no-stdout
```

Without an `origin` remote, the command still checks relative file links and heading anchors, but not links to files of this repo on GitHub. With `origin`, it also checks links to files of this repo on GitHub.

To upgrade the tool, change the versions in `tools/markdown-links/package.json`. Run `npm install --prefix tools/markdown-links`. Commit `package.json` and `package-lock.json` together.

The tests of `trace-decision` need Node.js and Git, and no packages. Run them after a change to the script:

```sh
node --test .agents/skills/trace-decision/scripts/collect.test.mjs
```

The parameters of the script are in its `--help` text.

The tests of `review-design` need Node.js and Git, and no packages. Run them after a change to the script:

```sh
node --test .agents/skills/review-design/scripts/fix-history.test.mjs
```

The parameters and the exit codes of the script are in its `--help` text.

The tests of `tools/pr-description/` need Node.js and no packages:

```sh
node --test tools/pr-description/check.test.mjs
```

The input and the exit codes of the script are in its `--help` text.

## Merge settings

The repo setting for merges applies to the pull requests into every branch. It allows squash merge and merge commits, and turns off rebase merge. With both methods, the PR title becomes the subject and the PR body becomes the message of the commit that goes into the base branch (see [Landing commit message in CONTRIBUTING.md](../CONTRIBUTING.md#landing-commit-message)). A rebase merge puts each commit of the PR on the base branch without the PR body.

The maintainer applies the setting once, and again if it changes. Run the commands in the clone. `gh` fills in `{owner}` and `{repo}` from the clone:

```sh
gh api -X PATCH 'repos/{owner}/{repo}' -F allow_squash_merge=true -F allow_merge_commit=true -F allow_rebase_merge=false -f squash_merge_commit_title=PR_TITLE -f squash_merge_commit_message=PR_BODY -f merge_commit_title=PR_TITLE -f merge_commit_message=PR_BODY
```

To check the setting, for example before a merge from the command line:

```sh
gh api 'repos/{owner}/{repo}' --jq '{squash: .allow_squash_merge, squash_title: .squash_merge_commit_title, squash_message: .squash_merge_commit_message, merge: .allow_merge_commit, merge_title: .merge_commit_title, merge_message: .merge_commit_message, rebase: .allow_rebase_merge}'
```

For each merge method that shows `true`, its title must be `PR_TITLE` and its message must be `PR_BODY`. `rebase` must be `false`. With another title setting, for example `MERGE_MESSAGE`, the subject does not end with the PR number.

Optional: keep only squash merge, because of the merge commit of a stack (see [Merging in CONTRIBUTING.md](../CONTRIBUTING.md#merging)). To turn merge commits off, use `-F allow_merge_commit=false` in the command, and `"allowed_merge_methods": ["squash"]` in `.github/rulesets/master.json`.

Optional: enable **Automatically delete head branches** in **Settings** → **General** → **Pull Requests**. GitHub attempts to delete an eligible head branch after its pull request merges. See [Managing the automatic deletion of branches](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/managing-the-automatic-deletion-of-branches).

## Branch protection

`master` accepts changes only through a PR (see [Pull requests in CONTRIBUTING.md](../CONTRIBUTING.md#pull-requests)). Use the GitHub ruleset on this public repository. The local hook is an alternative when the ruleset is unavailable.

### Ruleset

GitHub enforces `.github/rulesets/master.json` on the default branch. The file gives the rules. Contributors do not have to set up anything.

Apply the file only after the required checks report on a PR. Copying the file into the repository does not activate it. The maintainer applies the file once:

```sh
gh api -X POST 'repos/{owner}/{repo}/rulesets' --input .github/rulesets/master.json
```

When you add or rename a CI job, change `required_status_checks` in the file. After each change to the file, the maintainer applies it again:

```sh
id=$(gh api 'repos/{owner}/{repo}/rulesets' --jq '.[] | select(.name == "master") | .id')
gh api -X PUT "repos/{owner}/{repo}/rulesets/$id" --input .github/rulesets/master.json
```

### Git hook

`.githooks/pre-push` blocks a direct push to `master`. The hook runs only on the computer of the contributor, and GitHub does not enforce it. Enable the hook once in each clone:

```sh
chmod +x .githooks/pre-push
git config core.hooksPath .githooks
```

If the maintainer must push directly to `master`, set these options in their clone. The hook still blocks a push that deletes or rewrites `master`. It also blocks a push that adds to the first-parent line of `master` a commit whose message has no line that starts with `## `. This check needs Git 2.38 or later. The options go only into the local `.git/config`:

```sh
git config --bool workflow.allowMainPush true
git config commit.cleanup scissors
```

When `git commit` opens an editor, its default cleanup removes every line that starts with `#`, and so the `##` sections of [Message format](../CONTRIBUTING.md#message-format). With `scissors`, it removes only the text below the scissors line that Git adds.
