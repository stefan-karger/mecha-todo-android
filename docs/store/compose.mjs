// Builds the Google Play graphics from the raw captures in docs/store/raw (ticket 18):
// six 1080 × 1920 phone screenshots per language in the approved style (text on top, the real
// screenshot offset in front of a violet block, alternating light and dark) and the 1024 × 500
// feature graphic. Renders with headless Edge or Chrome; no npm dependencies.
//
//   node docs/store/compose.mjs
//
// Writes docs/store/out/<lang>/NN-<motif>.png and feature-graphic*.png.
import { execFileSync } from "node:child_process"
import { existsSync, mkdirSync, writeFileSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { fileURLToPath, pathToFileURL } from "node:url"

const here = dirname(fileURLToPath(import.meta.url))
const browser = [
  "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
  "C:/Program Files/Google/Chrome/Application/chrome.exe",
  "/usr/bin/google-chrome",
  "/usr/bin/chromium",
].find(existsSync)
if (!browser) throw new Error("No Edge or Chrome found for rendering")

// Draft copy: the owner approves it in ticket 18 before upload.
export const copy = {
  en: {
    tagline: ["Tasks that level you up.", "XP, ranks, streaks. Offline."],
    motifs: [
      { label: "FOCUS", head: ["A short list.", "On purpose."], body: "Active starts with 8 slots and grows as you level up." },
      { label: "XP", head: ["Every task", "counts."], body: "Complete tasks, earn XP. Combos add bonus XP on busy days." },
      { label: "RANK", head: ["Earn your", "rank."], body: "Rise from Cadet to Marshal, then through 26 designations." },
      { label: "STANDBY", head: ["Nothing gets", "lost."], body: "When Active is full, new tasks wait in Standby and move up as slots free." },
      { label: "LINK", head: ["Keep the", "chain going."], body: "Finished a task yesterday? Your first one today earns a LINK bonus." },
      { label: "PRIVACY", head: ["Your tasks", "stay yours."], body: "Offline. No account, no ads, no tracking. Everything stays on this device." },
    ],
  },
  de: {
    tagline: ["Aufgaben, mit denen", "du aufsteigst.", "XP, Ränge, Serien. Offline."],
    motifs: [
      { label: "FOKUS", head: ["Kurze Liste.", "Mit Absicht."], body: "Aktiv startet mit 8 Plätzen und wächst mit deinem Level." },
      { label: "XP", head: ["Jede Aufgabe", "zählt."], body: "Erledige Aufgaben, sammle XP. Combos bringen Bonus-XP an vollen Tagen." },
      { label: "RANG", head: ["Verdien dir", "deinen Rang."], body: "Vom Kadett zum Marschall, danach durch 26 Kennungen." },
      { label: "STANDBY", head: ["Nichts geht", "verloren."], body: "Ist Aktiv voll, warten neue Aufgaben in Standby und rücken nach, sobald Platz frei wird." },
      { label: "LINK", head: ["Halte die", "Kette."], body: "Gestern etwas erledigt? Deine erste Aufgabe heute bringt einen LINK-Bonus." },
      { label: "PRIVAT", head: ["Deine Aufgaben", "bleiben deine."], body: "Offline. Kein Konto, keine Werbung, kein Tracking. Alles bleibt auf diesem Gerät." },
    ],
  },
}

// Raw capture, appearance and visible part per motif, in store order; light and dark alternate.
// "bottom" shows the lower part of the screenshot, where the completion feedback and Standby are.
const shots = [
  ["01-focus", "dark", "top"],
  ["02-xp", "light", "bottom"],
  ["03-rank", "dark", "top"],
  ["04-standby", "light", "bottom"],
  ["05-streak", "dark", "bottom"],
  ["06-privacy", "light", "top"],
]

const themes = {
  light: { bg: "#F5F1F8", label: "#26742D", head: "#21152B", body: "#67546F", frame: "#21152B", block: "#7636A9" },
  dark: { bg: "#09070D", label: "#45FF63", head: "#F5F1F8", body: "#B7A9C2", frame: "#4A355B", block: "#7636A9" },
}

const fonts = (base) => `
@font-face { font-family: "JB"; src: url("${base}/jetbrains_mono_regular.ttf"); font-weight: 400; }
@font-face { font-family: "JB"; src: url("${base}/jetbrains_mono_bold.ttf"); font-weight: 700; }
* { margin: 0; padding: 0; box-sizing: border-box; }`

const escape = (text) => text.replace(/&/g, "&amp;").replace(/</g, "&lt;")

function screenshotPage(motif, theme, crop, image, base) {
  const t = themes[theme]
  return `<!doctype html><html><head><meta charset="utf-8"><style>${fonts(base)}
html, body { width: 1080px; height: 1920px; overflow: hidden; background: ${t.bg}; font-family: "JB", monospace; }
body { display: flex; flex-direction: column; }
.text { padding: 130px 90px 0; }
.label { color: ${t.label}; font-size: 30px; letter-spacing: 4px; font-weight: 700; margin-bottom: 26px; }
.head { color: ${t.head}; font-size: 76px; line-height: 1.12; font-weight: 700; letter-spacing: -1px; }
.body { color: ${t.body}; font-size: 34px; line-height: 1.45; margin-top: 26px; }
.shot { position: relative; flex: 1; margin: 110px 0 0 190px; width: 786px; }
.shot::before { content: ""; position: absolute; left: 60px; top: 60px; right: -60px; bottom: 0; background: ${t.block}; }
.clip { position: absolute; inset: 0; overflow: hidden; border: 3px solid ${t.frame}; border-bottom: none; background: ${t.bg}; }
.clip img { position: absolute; left: 0; ${crop === "bottom" ? "bottom: 0" : "top: 0"}; width: 780px; }
</style></head><body>
<div class="text"><div class="label">// ${escape(motif.label)}</div>
<div class="head">${motif.head.map(escape).join("<br>")}</div>
<div class="body">${escape(motif.body)}</div></div>
<div class="shot"><div class="clip"><img src="${image}"></div></div></body></html>`
}

function featurePage(tagline, image, base, line) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>${fonts(base)}
html, body { width: 1024px; height: 500px; overflow: hidden; background: #7636A9; position: relative; font-family: "JB", monospace; }
.t { position: absolute; left: 64px; top: 0; bottom: 0; width: 500px; display: flex; flex-direction: column; justify-content: center; }
.n { color: #FFFFFF; font-size: 60px; font-weight: 700; letter-spacing: -1px; }
.bar { width: 110px; height: 8px; background: #45FF63; margin-top: 24px; }
.s { color: #EDE5F2; font-size: 28px; line-height: 1.45; margin-top: 24px; }
.back { position: absolute; left: 630px; top: 70px; width: 380px; height: 845px; background: #09070D; }
.shot { position: absolute; left: 600px; top: 40px; width: 380px; border: 3px solid #09070D; }
</style></head><body><div class="t"><div class="n">MECHA//TODO</div>${line ? '<div class="bar"></div>' : ""}
<div class="s">${tagline.map(escape).join("<br>")}</div></div>
<div class="back"></div><img class="shot" src="${image}"></body></html>`
}

function render(html, out, width, height) {
  const page = out.replace(/\.png$/, ".html")
  writeFileSync(page, html)
  execFileSync(browser, [
    "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
    `--window-size=${width},${height}`, `--screenshot=${resolve(out)}`, pathToFileURL(page).href,
  ], { stdio: "ignore" })
  if (!existsSync(out)) throw new Error(`Rendering ${out} failed`)
  console.log(out)
}

const base = pathToFileURL(here).href
for (const [lang, text] of Object.entries(copy)) {
  const out = join(here, "out", lang)
  mkdirSync(out, { recursive: true })
  shots.forEach(([name, theme, crop], index) => {
    const image = pathToFileURL(join(here, "raw", lang, `${name}-${theme}.png`)).href
    render(screenshotPage(text.motifs[index], theme, crop, image, base), join(out, `${name}.png`), 1080, 1920)
  })
  const hero = pathToFileURL(join(here, "raw", lang, "01-focus-dark.png")).href
  render(featurePage(text.tagline, hero, base, true), join(out, "feature-graphic-line.png"), 1024, 500)
  render(featurePage(text.tagline, hero, base, false), join(out, "feature-graphic.png"), 1024, 500)
}
