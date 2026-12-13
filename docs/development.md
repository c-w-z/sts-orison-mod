# Development

Use the [README](../README.md) for mod information and Steam Workshop links. Follow the [contribution rules](../CONTRIBUTING.md) for PRs.

## Setup

1. Install Git, a JDK that supports the Java 8 target, and Maven. Use Java 8 to run ModTheSpire.
2. Install Slay the Spire and subscribe to ModTheSpire, BaseMod, and StSLib. See the links in the README.
3. Run `git submodule update --init --recursive` from the clone. The `images` submodule supplies game art.
4. Set `Steam.path` to the `steamapps` directory that contains the game and the Workshop JARs. Pass it as a Maven property. Do not commit your local path.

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

## Decision tracing

Install Node.js 22 or later to run the [trace-decision](../.agents/skills/trace-decision/SKILL.md) and [review-design](../.agents/skills/review-design/SKILL.md) tools. The collector can use an authenticated GitHub CLI (`gh`) to read PRs and issues. Without it, the collector uses local Git history.

If you change a tool, run its tests:

```powershell
node --test .agents/skills/trace-decision/scripts/collect.test.mjs
node --test .agents/skills/review-design/scripts/fix-history.test.mjs
```
