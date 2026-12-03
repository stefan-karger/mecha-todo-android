// Compares the privacy policy texts bundled in the app with the live website pages, block by block
// (ticket 18). Run after publishing a website change and regenerating the texts with
// scripts/privacy-policy-to-text.mjs:
//
//   node scripts/check-privacy-policy.mjs
import { readFileSync } from "node:fs"
const pairs = [["https://stefan-karger.de/en/apps/mecha-todo/privacy-policy/", new URL("../app/src/main/res/raw/privacy_policy.txt", import.meta.url)], ["https://stefan-karger.de/apps/mecha-todo/datenschutz/", new URL("../app/src/main/res/raw-de/privacy_policy.txt", import.meta.url)]]
const decode = (s) => s.replace(/&#(\d+);/g, (_, n) => String.fromCodePoint(+n)).replace(/&#x([0-9a-f]+);/gi, (_, n) => String.fromCodePoint(parseInt(n, 16))).replace(/&quot;/g, '"').replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&nbsp;/g, " ").replace(/&emsp;/g, " ").replace(/2060/g, "")
let failed = false
for (const [url, file] of pairs) {
  const html = await (await fetch(url)).text()
  const start = html.indexOf("<h1"); const article = html.slice(start, html.indexOf("</article>", start))
  const live = [...article.matchAll(/<(h1|h2|p)\b[^>]*>([\s\S]*?)<\/\1>/g)].map(([, tag, body]) => {
    const t = decode(body.replace(/<svg[\s\S]*?<\/svg>/g, "").replace(/<[^>]+>/g, "")).replace(/[⁠ ]/g, "").replace(/\s+/g, " ").replace(/ ([.,])/g, "$1").trim()
    return tag === "h1" ? `# ${t}` : tag === "h2" ? `## ${t}` : t
  })
  const app = readFileSync(file, "utf8").replace(/\r\n/g, "\n").split("\n\n").map((b) => b.trim()).filter(Boolean)
  const diffs = []
  for (let i = 0; i < Math.max(live.length, app.length); i++) if (live[i] !== app[i]) diffs.push(i)
  failed ||= diffs.length > 0
  console.log(`${file.pathname.split("/app/")[1]}: ${app.length} app blocks, ${live.length} live blocks, ${diffs.length === 0 ? "identical" : "DIFFERENT at " + diffs.join(",")}`)
  for (const i of diffs.slice(0, 3)) console.log("  live:", live[i], "\n  app: ", app[i])
}
process.exit(failed ? 1 : 0)
