import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const HELP = `Usage: node tools/gametest/run.mjs --steam <steamapps> --work <folder> --report <file> [options]

Plays the gameplay tests of the Orison mod in Slay the Spire and prints the results.

The script runs the game from a test folder, not from the game folder in the Steam library. The
game writes its preferences, saves and run history into the test folder. ModTheSpire and the mods
write their settings into <folder>/localappdata. Each run starts from empty profiles. The game
runs in a 1280x720 window with a frame limit of 240 frames per second, without vertical sync.

Options:
  --steam <steamapps>  The steamapps folder of the Steam library that holds Slay the Spire,
                       ModTheSpire, BaseMod and StSLib. Required.
  --work <folder>      The test folder. The script creates it, or uses a folder that it created
                       before. It refuses another folder that is not empty. Required.
  --report <file>      The JSON report. The script writes it only after it checks that the game
                       loaded the Orison mod of --orison. Required.
  --orison <jar>       The Orison mod to test. Default: target/orison.jar.
  --harness <jar>      The test mod. Default: gametest/target/orison-gametest.jar.
  --suite <name>       classic: each Orison with the default settings of the build. custom: each
                       Orison with custom values, use types and use limits that the scenarios
                       save as the settings screen does, and some Orisons with the Balanced
                       preset. Default: classic.
  --only <orison>      Play only the scenarios of this Orison. Give the simple class name of the
                       Orison, as in the report, for example Bastion. Default: all scenarios.
  --timeout <seconds>  Stop the game after this time. Default: 1200.

Example, with steam_path set to the steamapps folder:
  node tools/gametest/run.mjs --steam "$steam_path" --work ../orison-gametest --report target/gametest.json

Each scenario has one outcome: pass, fail, error (the scenario threw an exception, its combat
ended before its last step, or the game did not get to its next step in 30 s, for example because a
screen stayed open) or absent (the Orison mod has no class for the Orison, for example an Orison
that a later version added).

The script deletes the report file first. When the game exits without a report, loads another
Orison mod, or plays another suite or other scenarios than the options give, the script leaves no
report. When the test mod stops the run before its end, for example because the --only Orison has
no scenario in the suite, the report has the status and the error, and the exit code is 1.

Exit codes:
  0  No scenario failed or had an error.
  1  A scenario failed or had an error, a scenario had an unknown outcome, or the run did not finish.
  2  Wrong input.
`;

// The file that marks a test folder that this script created.
const MARKER = '.orison-gametest';
// The folders that the game and ModTheSpire write. The script empties them before each run.
const PROFILE_DIRS = ['preferences', 'saves', 'runs', 'sendToDevs', 'localappdata'];
// The lines of info.displayconfig: width, height, frame limit, fullscreen, borderless fullscreen and vertical sync.
// The test mod waits a number of frames for each state, and the game defaults to a frame limit of 60 frames per second
// with vertical sync. A higher frame limit shortens each wait. The size is the default size of the game.
const DISPLAY_CONFIG = ['1280', '720', '240', 'false', 'false', 'false'].join('\n') + '\n';
const MOD_IDS = 'basemod,stslib,orison,orisongametest';

function fail(message, code) {
  console.error(message);
  process.exit(code);
}

function parseArgs(argv) {
  if (argv.length === 1 && (argv[0] === '--help' || argv[0] === '-h')) {
    process.stdout.write(HELP);
    process.exit(0);
  }
  const options = {
    orison: 'target/orison.jar',
    harness: 'gametest/target/orison-gametest.jar',
    suite: 'classic',
    timeout: '1200',
  };
  const names = new Set(['steam', 'work', 'report', 'orison', 'harness', 'suite', 'only', 'timeout']);
  for (let i = 0; i < argv.length; i += 2) {
    const name = argv[i].replace(/^--/, '');
    if (!argv[i].startsWith('--') || !names.has(name) || argv[i + 1] === undefined)
      fail(`Wrong argument: ${argv[i]}. Run the script with --help.`, 2);
    options[name] = argv[i + 1];
  }
  for (const name of ['steam', 'work', 'report'])
    if (!options[name]) fail(`--${name} is required. Run the script with --help.`, 2);
  const timeout = Number(options.timeout);
  if (!Number.isInteger(timeout) || timeout <= 0) fail('--timeout must be a positive integer.', 2);
  if (!['classic', 'custom'].includes(options.suite)) fail('--suite must be classic or custom.', 2);
  if (options.only === '') fail('--only must not be empty.', 2);
  return { ...options, timeout };
}

function requireFile(file, what) {
  if (!fs.existsSync(file)) fail(`${what} does not exist: ${file}`, 2);
  return file;
}

function prepareWorkFolder(work, game) {
  const resolvedGame = path.resolve(game);
  const resolvedWork = path.resolve(work);
  if (resolvedWork === resolvedGame || resolvedWork.startsWith(resolvedGame + path.sep))
    fail(`--work must be outside the game folder: ${resolvedGame}`, 2);
  if (fs.existsSync(work) && fs.readdirSync(work).length > 0 && !fs.existsSync(path.join(work, MARKER)))
    fail(`--work is a folder that the script did not create, and it is not empty: ${resolvedWork}`, 2);
  fs.mkdirSync(work, { recursive: true });
  fs.writeFileSync(path.join(work, MARKER), 'A test folder of tools/gametest/run.mjs.\n');
  for (const dir of [...PROFILE_DIRS, 'mods']) {
    fs.rmSync(path.join(work, dir), { recursive: true, force: true });
  }
  fs.mkdirSync(path.join(work, 'mods'));
  fs.mkdirSync(path.join(work, 'localappdata'));
  fs.writeFileSync(path.join(work, 'info.displayconfig'), DISPLAY_CONFIG);
}

// desktop-1.0.jar is about 350 MB, so the script copies it only when it changed.
function copyIfChanged(source, target) {
  const s = fs.statSync(source);
  if (fs.existsSync(target)) {
    const t = fs.statSync(target);
    if (t.size === s.size && t.mtimeMs === s.mtimeMs) return;
  }
  fs.copyFileSync(source, target);
  fs.utimesSync(target, s.atime, s.mtime);
}

// After a crash, ModTheSpire shows the error in a window and does not exit.
const CRASH_LINE = 'Game crashed.';

function runGame(java, work, report, suite, only, timeout) {
  const logPath = path.join(work, 'game.log');
  const log = fs.openSync(logPath, 'w');
  const child = spawn(java, ['-jar', 'ModTheSpire.jar', '--skip-launcher', '--skip-intro', '--mods', MOD_IDS], {
    cwd: work,
    env: {
      ...process.env,
      LOCALAPPDATA: path.resolve(work, 'localappdata'),
      ORISON_GAMETEST_REPORT: report,
      ORISON_GAMETEST_SUITE: suite,
      ORISON_GAMETEST_ONLY: only ?? '',
    },
    stdio: ['ignore', log, log],
  });
  return new Promise((resolve) => {
    const stop = (message) => {
      clearTimeout(timer);
      clearInterval(crashCheck);
      child.kill();
      resolve(message);
    };
    const timer = setTimeout(() => stop(`The game did not exit in ${timeout} seconds.`), timeout * 1000);
    const crashCheck = setInterval(() => {
      if (fs.readFileSync(logPath, 'utf8').includes(CRASH_LINE)) stop('The game crashed.');
    }, 1000);
    child.on('error', (error) => stop(`Cannot start the game: ${error.message}`));
    child.on('exit', () => stop(null));
  });
}

const options = parseArgs(process.argv.slice(2));
const report = path.resolve(options.report);
// Before any other check: compare.mjs must not read the report of an earlier run.
fs.rmSync(report, { force: true });
const steam = options.steam;
const game = path.join(steam, 'common', 'SlayTheSpire');
const workshop = path.join(steam, 'workshop', 'content', '646570');
const java = requireFile(path.join(game, 'jre', 'bin', process.platform === 'win32' ? 'java.exe' : 'java'), 'The Java of the game');
const inputs = {
  'desktop-1.0.jar': requireFile(path.join(game, 'desktop-1.0.jar'), 'The game jar'),
  'steam_appid.txt': requireFile(path.join(game, 'steam_appid.txt'), 'The Steam app ID file of the game'),
  'ModTheSpire.jar': requireFile(path.join(workshop, '1605060445', 'ModTheSpire.jar'), 'ModTheSpire'),
};
const mods = {
  'BaseMod.jar': requireFile(path.join(workshop, '1605833019', 'BaseMod.jar'), 'BaseMod'),
  'StSLib.jar': requireFile(path.join(workshop, '1609158507', 'StSLib.jar'), 'StSLib'),
  'orison.jar': requireFile(options.orison, 'The Orison mod'),
  'orison-gametest.jar': requireFile(options.harness, 'The test mod'),
};

const work = options.work;
prepareWorkFolder(work, game);
for (const [name, source] of Object.entries(inputs)) copyIfChanged(source, path.join(work, name));
for (const [name, source] of Object.entries(mods)) fs.copyFileSync(source, path.join(work, 'mods', name));
// The test mod writes into the test folder. The script copies the report to --report after its checks.
const gameReport = path.resolve(work, 'report.json');
fs.rmSync(gameReport, { force: true });

const runError = await runGame(java, work, gameReport, options.suite, options.only, options.timeout);
const log = path.resolve(work, 'game.log');
if (runError) fail(`${runError} The game log is ${log}.`, 1);
if (!fs.existsSync(gameReport)) fail(`The game exited without a report. The game log is ${log}.`, 1);

const result = JSON.parse(fs.readFileSync(gameReport, 'utf8'));
// ModTheSpire loads a Workshop copy of the Orison mod instead when the copy has a higher version.
// Windows paths do not depend on case, and Java and Node.js can write the drive letter differently.
const samePath = (a, b) => (process.platform === 'win32' ? a.toLowerCase() === b.toLowerCase() : a === b);
const loaded = result.orisonJar ? path.resolve(fileURLToPath(result.orisonJar)) : '';
const expected = path.resolve(work, 'mods', 'orison.jar');
if (!samePath(loaded, expected)) fail(`The game loaded another Orison mod: ${result.orisonJar}. Expected ${expected}.`, 1);
// A test mod from before the suites plays the classic suite and writes no suite.
if (result.suite !== options.suite) fail(`The test mod played the suite ${result.suite}, not ${options.suite}.`, 1);
// A test mod from before --only plays all scenarios and writes no only.
const onlyText = (only) => (only == null ? 'all Orisons' : `the Orison ${only}`);
if ((result.only ?? null) !== (options.only ?? null))
  fail(`The test mod played the scenarios of ${onlyText(result.only)}, not of ${onlyText(options.only)}.`, 1);

const counts = { pass: 0, fail: 0, error: 0, absent: 0 };
const unknown = result.results.find((r) => !Object.hasOwn(counts, r.outcome));
if (unknown) {
  fail(`Unknown outcome ${JSON.stringify(unknown.outcome)} for ${unknown.orison} (${unknown.variant}). Report: ${gameReport}`, 1);
}
fs.mkdirSync(path.dirname(report), { recursive: true });
fs.copyFileSync(gameReport, report);

console.log(
  `Orison ${result.orisonVersion}, suite ${result.suite}, scenarios of ${onlyText(result.only)}, ${result.character}, ` +
    `seed ${result.seed}, ${result.encounter}`,
);
for (const r of result.results) {
  counts[r.outcome]++;
  const line = `${r.outcome.toUpperCase().padEnd(6)}  ${r.orison} (${r.variant}): ${r.setup}.`;
  console.log(r.outcome === 'absent' ? line : `${line} Expected ${r.expected}, actual ${r.actual}.`);
}
if (result.status !== 'done') fail(`The run did not finish: ${result.status}. ${result.error ?? ''}`, 1);
console.log(
  `${counts.pass} passed, ${counts.fail} failed, ${counts.error} errors, ${counts.absent} absent. Report: ${report}`,
);
process.exit(counts.fail + counts.error === 0 ? 0 : 1);
