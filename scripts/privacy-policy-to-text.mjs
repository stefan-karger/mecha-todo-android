// Converts the MECHA//TODO privacy policy pages of the website into the plain text that Settings
// bundles for offline reading, so app and website stay word for word identical (IDEA section 11).
//
// Usage, from this repository's root:
//   node scripts/privacy-policy-to-text.mjs <astro-portfolio checkout>
//
// Reads  src/pages/en/apps/mecha-todo/privacy-policy.astro and src/pages/apps/mecha-todo/datenschutz.astro
// Writes app/src/main/res/raw/privacy_policy.txt and app/src/main/res/raw-de/privacy_policy.txt
// Format: "# " title, "## " heading, one paragraph per block, blank lines between blocks.
import { readFileSync, writeFileSync } from "node:fs"
import { join } from "node:path"

const website = process.argv[2]
if (!website) throw new Error("Pass the path of the astro-portfolio checkout")

const pages = [
  ["src/pages/en/apps/mecha-todo/privacy-policy.astro", "app/src/main/res/raw/privacy_policy.txt"],
  ["src/pages/apps/mecha-todo/datenschutz.astro", "app/src/main/res/raw-de/privacy_policy.txt"],
]

/** One block of text: tags removed, whitespace collapsed, no space before a following period or comma. */
function flatten(html) {
  return html
    .replace(/\{siteConfig\.name\.full\}/g, "Stefan Eideloth-Karger")
    .replace(/\{" "\}/g, " ")
    .replace(/<[^>]+>/g, "")
    .replace(/\s+/g, " ")
    .replace(/ ([.,])/g, "$1")
    .trim()
}

for (const [source, target] of pages) {
  const astro = readFileSync(join(website, source), "utf8")
  const start = astro.indexOf("<LegalArticle>") + "<LegalArticle>".length
  const article = astro.slice(start, astro.indexOf("</LegalArticle>"))
  const blocks = [...article.matchAll(/<(h1|h2|p)\b[^>]*>([\s\S]*?)<\/\1>/g)].map(([, tag, body]) => {
    const text = flatten(body)
    return tag === "h1" ? `# ${text}` : tag === "h2" ? `## ${text}` : text
  })
  writeFileSync(target, blocks.join("\n\n") + "\n")
  console.log(`${target}: ${blocks.length} blocks`)
}
