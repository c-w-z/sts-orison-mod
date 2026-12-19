import fs from 'node:fs';

const HELP = `Usage: node tools/gametest/compare.mjs <base report> <other report>

Compares the actual results of two reports of tools/gametest/run.mjs, for example a release and a
pull request. It prints each scenario whose actual result or outcome differs, and each scenario
that only one report has. A person decides if a difference is a fix or a regression.

A scenario is the same in both reports when the Orison, the variant and the setup are the same.
Both reports must have the same suite, and the same --only Orison or none. A report without a suite
comes from a test mod without suites: run the tests again with the current test mod.

Example:
  node tools/gametest/compare.mjs target/gametest-v3.4.0.json target/gametest.json

Exit codes:
  0  The two reports have the same scenarios with the same actual results and outcomes.
  1  A scenario differs or only one report has it.
  2  Wrong input.
`;

function fail(message) {
  console.error(message);
  process.exit(2);
}

const args = process.argv.slice(2);
if (args.length === 1 && (args[0] === '--help' || args[0] === '-h')) {
  process.stdout.write(HELP);
  process.exit(0);
}
if (args.length !== 2) fail('Give two reports. Run the script with --help.');

function load(file) {
  let report;
  try {
    report = JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch (error) {
    fail(`Cannot read the report ${file}: ${error.message}`);
  }
  if (!Array.isArray(report.results)) fail(`The report ${file} has no results.`);
  // A report of a run that did not finish has only some scenarios. The comparison would show the rest as missing.
  if (report.status !== 'done') fail(`The run of ${file} did not finish: ${report.status}.`);
  if (typeof report.suite !== 'string')
    fail(`The report ${file} has no suite. Run the tests again with the current test mod.`);
  const byKey = new Map();
  for (const r of report.results) byKey.set(`${r.orison} (${r.variant}): ${r.setup}`, r);
  return { report, byKey };
}

const base = load(args[0]);
const other = load(args[1]);
if (base.report.suite !== other.report.suite)
  fail(`The reports have different suites: ${base.report.suite} and ${other.report.suite}.`);
// The scenarios of the other Orisons would show as missing.
const onlyOf = (report) => (report.only == null ? 'all Orisons' : `the Orison ${report.only}`);
if ((base.report.only ?? null) !== (other.report.only ?? null))
  fail(`The reports have scenarios of different Orisons: ${onlyOf(base.report)} and ${onlyOf(other.report)}.`);
console.log(`Base:  Orison ${base.report.orisonVersion} (${args[0]})`);
console.log(`Other: Orison ${other.report.orisonVersion} (${args[1]})`);

const describe = (r) => (r.outcome === 'absent' ? 'absent' : `${r.actual} (${r.outcome})`);
let differences = 0;
for (const key of new Set([...base.byKey.keys(), ...other.byKey.keys()])) {
  const b = base.byKey.get(key);
  const o = other.byKey.get(key);
  if (b && o && b.actual === o.actual && b.outcome === o.outcome) continue;
  differences++;
  console.log(`\n${key}`);
  if (b || o) console.log(`  Expected: ${(o ?? b).expected}`);
  console.log(`  Base:     ${b ? describe(b) : 'not in the report'}`);
  console.log(`  Other:    ${o ? describe(o) : 'not in the report'}`);
}
console.log(`\n${differences === 0 ? 'No' : differences} ${differences === 1 ? 'difference' : 'differences'}.`);
process.exit(differences === 0 ? 0 : 1);
