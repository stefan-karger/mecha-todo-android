// Checks docs/store/listing.md against Google Play's length limits (ticket 18).
//   node docs/store/check-listing.mjs
import { readFileSync } from "node:fs"

const limits = {
  "App name": 30, "App-Name": 30,
  "Short description": 80, "Kurzbeschreibung": 80,
  "Full description": 4000, "Vollständige Beschreibung": 4000,
  "Release notes 1.0.0": 500, "Versionshinweise 1.0.0": 500,
}
const text = readFileSync(new URL("listing.md", import.meta.url), "utf8").replace(/\r\n/g, "\n")
let failed = false
for (const language of text.split(/^## /m).slice(1)) {
  const code = language.split("\n")[0].trim()
  for (const section of language.split(/^### /m).slice(1)) {
    const [title, ...rest] = section.split("\n")
    const limit = limits[title.trim()]
    if (!limit) continue
    // Play counts characters (code points); the field is the content of the section's code block.
    const length = [...rest.join("\n").split("```")[1].replace("text\n", "").trim()].length
    const ok = length <= limit
    failed ||= !ok
    console.log(`${ok ? "ok  " : "FAIL"} ${code} · ${title.trim()}: ${length} / ${limit}`)
  }
}
process.exit(failed ? 1 : 0)
