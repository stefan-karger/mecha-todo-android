// Generates app/src/test/resources/progression-v1.txt from the Web V1 progression formula.
// The formula mirrors _reference/mecha-todo/src/domain/progression.ts at revision d2c3f09
// (rules from src/config/rules-v1.ts). Run from the repository root:
//   node app/src/test/fixtures/progression-v1.mjs > app/src/test/resources/progression-v1.txt
const p = Math.log(500 - 1) / Math.log(100 - 1)
const T = (level) => (level === 0 ? 0 : Math.round(10 * (1 + Math.pow(level - 1, p))))
function levelFor(xp) {
  let lower = 0
  let upper = 1
  while (T(upper) <= xp) {
    lower = upper
    upper *= 2
  }
  while (lower + 1 < upper) {
    const candidate = lower + Math.floor((upper - lower) / 2)
    if (T(candidate) <= xp) lower = candidate
    else upper = candidate
  }
  return lower
}
const lines = [`# Web V1 progression fixture, node ${process.version}`, `exponent ${p}`]
const levels = new Set()
for (let level = 0; level <= 1000; level++) levels.add(level)
for (let k = 0; k <= 37; k++) for (const d of [-1, 0, 1]) if (2 ** k + d >= 0) levels.add(2 ** k + d)
const maxLevel = levelFor(Number.MAX_SAFE_INTEGER)
for (const level of [maxLevel - 1, maxLevel, maxLevel + 1, 2 ** 37]) levels.add(level)
for (const level of [...levels].sort((a, b) => a - b)) if (level <= 2 ** 37) lines.push(`threshold ${level} ${T(level)}`)
for (let level = 1; level <= 1000; level++) {
  lines.push(`level ${T(level) - 1} ${level - 1}`)
  lines.push(`level ${T(level)} ${level}`)
}
for (const xp of [0, 66, Number.MAX_SAFE_INTEGER, T(maxLevel), T(maxLevel) - 1]) lines.push(`level ${xp} ${levelFor(xp)}`)
console.log(lines.join("\n"))
