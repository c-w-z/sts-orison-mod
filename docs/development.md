# Development

Install, settings and general use are in the [README](../README.md). The rules for commits, PRs and issues are in [CONTRIBUTING.md](../CONTRIBUTING.md). Design docs are in [design/](design/). How to write docs is in [Doc rules](doc-rules.md). Run the commands below in the repo root.

## First setup

The tools of the project:

- JDK 9 or later. The build compiles for Java 8 with `--release 8`.
- [Maven](https://maven.apache.org/).
- Slay the Spire on Steam, and the Steam Workshop items [ModTheSpire](https://steamcommunity.com/workshop/filedetails/?id=1605060445), [BaseMod](https://steamcommunity.com/workshop/filedetails/?id=1605833019) and [StSLib](https://steamcommunity.com/workshop/filedetails/?id=1609158507). The build reads their jar files from the Steam library folder.

The commands below use the shell variable `steam_path`. Set it to the `steamapps` folder of the Steam library that holds Slay the Spire, for example:

```sh
steam_path='C:/Program Files (x86)/Steam/steamapps'
```

1. Install Git, [Node.js](https://nodejs.org/) and the tools of the project. AI assistants need Node.js to run the scripts of the `trace-decision`, `review-design` and `review-pr` skills. The script of `trace-decision` also reads GitHub with [GitHub CLI](https://cli.github.com/) (`gh`), logged in. Without `gh`, it reads only Git. The script of `review-pr` that collects the earlier reviews needs `gh`.
2. Clone the repo, then build and test:

   ```sh
   git clone --recurse-submodules https://github.com/c-w-z/sts-orison-mod.git
   cd sts-orison-mod
   mvn -q package "-DSteam.path=$steam_path"
   ```

3. If [Branch protection](#branch-protection) gives a setup for each clone, do it.

## Build and test

```sh
mvn -q package "-DSteam.path=$steam_path"
```

`-q` prints only errors. If Maven prints no `[ERROR]` line and exits with code 0, the build succeeded. Run without `-q` to see the warnings and each step of the build, for example after a change to `pom.xml` or to the JDK.

Quote the whole `-D` argument. Without the quotes, PowerShell splits it at the `.`, and Maven fails with `No plugin found for prefix '.path=...'`.

Run the build after each change to `src/` or `pom.xml`. Maven runs the JUnit tests and copies `target/orison.jar` into `$steam_path/common/SlayTheSpire/mods/`. Start the game with ModTheSpire to check the change, or run the [gameplay tests](#gameplay-tests).

To test settings migration, preset storage and the preset buttons without copying the mod into the game folder, run:

```sh
mvn test "-DSteam.path=$steam_path" "-Dtest=SettingsStoreTest,PresetMenuTest"
```

CI does not build the mod, because the build needs the jar files of the game and of the Steam Workshop items.

After a pull that changes the commit of the `images` submodule, run `git submodule update`.

## Gameplay tests

The gameplay tests play the scenarios of `gametest/` in the game and check the results. CI does not run them. Run them after a change to the behavior of an Orison. After a change to the settings of the Orisons, also run them with `--suite custom`.

When you add an Orison or change its English description, change its scenarios in the same change. A scenario checks each effect in the description of its Orison. If a scenario cannot check an effect, add a comment that names the effect and gives the reason.

Set `test_path` to a folder outside the Steam library, for example `../orison-gametest`.

1. Build the mod, then the test mod. The test mod compiles against `target/orison.jar`:

   ```sh
   mvn -q package "-DSteam.path=$steam_path"
   mvn -q -f gametest/pom.xml package "-DSteam.path=$steam_path"
   ```

2. Run the tests:

   ```sh
   node tools/gametest/run.mjs --steam "$steam_path" --work "$test_path" --report target/gametest.json
   ```

Exit code 0 means that no scenario failed or had an error. The game log is `$test_path/game.log`. The other parameters and the outcomes are in the `--help` text of the script.

To play only the scenarios of one Orison while you change it, add `--only` and the simple class name of the Orison, for example `--only Bastion`. Then run all scenarios once before you commit.

To compare two builds, run the tests with the jar of each build. Set `base_ref` and `other_ref` to the two tags, commits or branches, for example `v3.4.0` and `origin/<branch>`. Set `base_path` and `other_path` to two empty folders. `-Dmaven.antrun.skip=true` keeps the builds from copying their jars into the game. Run the commands from the root of this clone:

```sh
mvn -q package "-DSteam.path=$steam_path" -Dmaven.antrun.skip=true
mvn -q -f gametest/pom.xml package "-DSteam.path=$steam_path"
git worktree add --detach "$base_path" "$base_ref"
git worktree add --detach "$other_path" "$other_ref"
git -C "$base_path" submodule update --init
git -C "$other_path" submodule update --init
mvn -q -f "$base_path/pom.xml" package "-DSteam.path=$steam_path" -Dmaven.antrun.skip=true
mvn -q -f "$other_path/pom.xml" package "-DSteam.path=$steam_path" -Dmaven.antrun.skip=true
node tools/gametest/run.mjs --steam "$steam_path" --work "$test_path" --orison "$base_path/target/orison.jar" --report target/gametest-base.json
node tools/gametest/run.mjs --steam "$steam_path" --work "$test_path" --orison "$other_path/target/orison.jar" --report target/gametest-other.json
node tools/gametest/compare.mjs target/gametest-base.json target/gametest-other.json
```

To compare the custom settings, add `--suite custom` to both runs. The comparison prints each scenario with a different result. Decide for each difference if it is a fix or a regression.

## Folders

| Folder | Content |
|---|---|
| `src/main/java/orison/` | The Java code of the mod |
| `src/test/java/orison/` | The JUnit tests |
| `src/main/resources/orisonResources/` | The localization and images of the mod |
| `src/main/resources/orisonResources/images/` | A Git submodule of [c-w-z/sts-orison-mod-resources](https://github.com/c-w-z/sts-orison-mod-resources) |
| `docs/design/` | Design docs |
| `gametest/` | The test mod that plays the [gameplay tests](#gameplay-tests) |
| `tools/gametest/` | The scripts that run the gameplay tests and compare two reports |
| `tools/markdown-links/` | Markdown link check (see [CI](#ci)) |
| `.agents/skills/trace-decision/scripts/` | The script that the `trace-decision` skill runs to collect the commits of code lines (see [CI](#ci)) |
| `.agents/skills/review-design/scripts/` | The script that the `review-design` skill runs to list the landing commits that changed a path (see [CI](#ci)) |
| `.agents/skills/review-pr/scripts/` | The scripts that the `review-pr` skill runs to collect the earlier reviews of a PR and to print the rule docs that the skill links (see [CI](#ci)) |
| `tools/pr-description/` | The optional check of the PR body (see [CI](#ci)) |
| `tools/update-template/` | The script that merges the template changes into a repository from the template (see [Update from the template in template.md](template.md#update-from-the-template) and [CI](#ci)) |

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs the checks on PRs and on pushes to `main`. The `changes` job decides from the changed files which other jobs run. A skipped job counts as passed. The comments in `ci.yml` and the scripts that the jobs run say what each job checks.

`.github/workflows/pr-description.yml` is an optional check of the PR body. The comments in the file say when it runs.

When a job fails, reproduce and fix it on your computer:

- `markdown-links`: A relative link points to a missing file, or an anchor matches no heading. Run the link check below, and fix the links that it shows. The job also runs `node .agents/skills/review-pr/scripts/rule-docs.mjs`. If it fails, its stderr names each linked file or section that it does not find.
- `trace-decision-tool`: A test of `.agents/skills/trace-decision/scripts/` fails on one OS. The failed `trace-decision-tool-os` job names the OS. Run the tests below, and fix the script or the test.
- `review-design-tool`: A test of `.agents/skills/review-design/scripts/` fails on one OS. The failed `review-design-tool-os` job names the OS. Run the tests below, and fix the script or the test.
- `review-pr-tool`: A test of `.agents/skills/review-pr/scripts/` fails on one OS. The failed `review-pr-tool-os` job names the OS. Run the tests below, and fix the script or the test.
- `update-template-tool`: A test of `tools/update-template/` fails on one OS. The failed `update-template-tool-os` job names the OS. Run the tests below, and fix the script or the test.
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

The tests of `review-pr` need Node.js and Git, and no packages. They do not read GitHub. Run them after a change to a script:

```sh
node --test .agents/skills/review-pr/scripts/pr-history.test.mjs .agents/skills/review-pr/scripts/rule-docs.test.mjs
```

The parameters and the exit codes of the script are in its `--help` text.

The tests of the template update script need Node.js, Git 2.40 or later and `ssh-keygen` of OpenSSH on `PATH`, and no packages. Run them after a change to the script:

```sh
node --test tools/update-template/update.test.mjs
```

The parameters, the settings of `.template-source` and the exit codes of the script are in its `--help` text.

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

Optional: keep only squash merge, because of the merge commit of a stack (see [Merging in CONTRIBUTING.md](../CONTRIBUTING.md#merging)). To turn merge commits off, use `-F allow_merge_commit=false` in the command, and `"allowed_merge_methods": ["squash"]` in `.github/rulesets/main.json`.

Optional: enable **Automatically delete head branches** in **Settings** → **General** → **Pull Requests**. GitHub attempts to delete an eligible head branch after its pull request merges. See [Managing the automatic deletion of branches](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/managing-the-automatic-deletion-of-branches).

## Branch protection

`main` accepts changes only through a PR (see [Pull requests in CONTRIBUTING.md](../CONTRIBUTING.md#pull-requests)). The repo enforces this with the ruleset below.

### Ruleset

GitHub enforces `.github/rulesets/main.json` on the default branch. The file gives the rules. Contributors do not have to set up anything.

The maintainer applies the file once:

```sh
gh api -X POST 'repos/{owner}/{repo}/rulesets' --input .github/rulesets/main.json
```

When you add or rename a CI job, change `required_status_checks` in the file. After each change to the file, the maintainer applies it again:

```sh
id=$(gh api 'repos/{owner}/{repo}/rulesets' --jq '.[] | select(.name == "main") | .id')
gh api -X PUT "repos/{owner}/{repo}/rulesets/$id" --input .github/rulesets/main.json
```
