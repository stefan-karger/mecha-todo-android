// Talks to the Google Play Developer API for the release workflow (ticket 17). No dependencies: the
// service account's JSON key signs a token with Node's crypto, and every call is a plain fetch.
//
//   node scripts/play.mjs upload <bundle.aab> <notes.md> [track]
//       Uploads the App Bundle and rolls it out to the track (default "internal") with the notes.
//   node scripts/play.mjs check-production-refused <versionCode>
//       Proves the service account cannot release to production: committing a production draft
//       with an existing versionCode must be refused with HTTP 403. Should it ever succeed, the
//       draft is removed again and the command fails.
//
// The key comes from the PLAY_SERVICE_ACCOUNT_JSON environment variable and is never printed.
import { createSign } from "node:crypto"
import { readFileSync } from "node:fs"

const PACKAGE = "stefankarger.mechatodo"
const API = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE}`
const UPLOAD_API = `https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/${PACKAGE}`

class PlayError extends Error {
  constructor(action, status, body) {
    super(`${action} failed with HTTP ${status}: ${body?.error?.message ?? JSON.stringify(body)}`)
    this.status = status
  }
}

async function accessToken() {
  const key = JSON.parse(process.env.PLAY_SERVICE_ACCOUNT_JSON ?? "{}")
  if (!key.client_email || !key.private_key) throw new Error("PLAY_SERVICE_ACCOUNT_JSON is missing or not a service account key")
  const now = Math.floor(Date.now() / 1000)
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString("base64url")
  const unsigned = `${encode({ alg: "RS256", typ: "JWT" })}.${encode({
    iss: key.client_email,
    scope: "https://www.googleapis.com/auth/androidpublisher",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 600,
  })}`
  const signature = createSign("RSA-SHA256").update(unsigned).sign(key.private_key, "base64url")
  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: `${unsigned}.${signature}` }),
  })
  const body = await response.json()
  if (!response.ok) throw new PlayError("Sign-in", response.status, body)
  return body.access_token
}

async function call(token, action, url, options = {}) {
  // Google answers with 429 or 5xx when it is briefly unavailable; those calls are retried.
  for (let attempt = 1; ; attempt++) {
    const response = await fetch(url, { ...options, headers: { authorization: `Bearer ${token}`, ...options.headers } })
    const text = await response.text()
    const body = text ? JSON.parse(text) : {}
    if (response.ok) return body
    const transient = response.status === 429 || response.status >= 500
    if (!transient || attempt === 3) throw new PlayError(action, response.status, body)
    console.log(`${action}: HTTP ${response.status}, retrying in ${attempt * 20} s`)
    await new Promise((resolve) => setTimeout(resolve, attempt * 20_000))
  }
}

const json = (value) => ({ method: "PUT", headers: { "content-type": "application/json" }, body: JSON.stringify(value) })

/** Play allows 500 characters of release notes; the changelog's commit prefixes are dropped. */
export function releaseNotes(markdown) {
  const lines = markdown
    .split("\n")
    .filter((line) => line.trim() && !line.startsWith("#"))
    .map((line) => line.replace(/^- [0-9a-f]{7,40}: /, "- "))
  const text = lines.join("\n").trim()
  return text.length <= 500 ? text : `${text.slice(0, 497).trimEnd()}…`
}

async function upload(bundlePath, notesPath, track = "internal") {
  const token = await accessToken()
  const edit = await call(token, "Creating an edit", `${API}/edits`, { method: "POST" })
  try {
    const bundle = await call(token, "Uploading the App Bundle", `${UPLOAD_API}/edits/${edit.id}/bundles?uploadType=media`, {
      method: "POST",
      headers: { "content-type": "application/octet-stream" },
      body: readFileSync(bundlePath),
    })
    const notes = releaseNotes(readFileSync(notesPath, "utf8"))
    await call(token, `Assigning versionCode ${bundle.versionCode} to the ${track} track`, `${API}/edits/${edit.id}/tracks/${track}`, json({
      track,
      releases: [{
        // Same naming as the Console's own uploads, for example "1002 (0.1.2)"; VERSION comes from the workflow.
        name: process.env.VERSION ? `${bundle.versionCode} (${process.env.VERSION})` : undefined,
        versionCodes: [String(bundle.versionCode)],
        status: "completed",
        releaseNotes: [{ language: "en-US", text: notes }],
      }],
    }))
    await call(token, "Committing the edit", `${API}/edits/${edit.id}:commit`, { method: "POST" })
    console.log(`Uploaded versionCode ${bundle.versionCode} to the ${track} track.`)
  } catch (error) {
    await call(token, "Discarding the edit", `${API}/edits/${edit.id}`, { method: "DELETE" }).catch(() => {})
    throw error
  }
}

async function checkProductionRefused(versionCode) {
  const token = await accessToken()
  const edit = await call(token, "Creating an edit", `${API}/edits`, { method: "POST" })
  try {
    // Reading the internal track must work; otherwise a 403 below would only mean "no access at all".
    await call(token, "Reading the internal track", `${API}/edits/${edit.id}/tracks/internal`)
    // Google checks the production permission when an edit is committed, not when a track is
    // assigned, so the attempt has to go as far as the commit. A draft never goes live by itself.
    await call(token, "Assigning to production", `${API}/edits/${edit.id}/tracks/production`, json({
      track: "production",
      releases: [{ versionCodes: [String(versionCode)], status: "draft" }],
    }))
    await call(token, "Committing a production draft", `${API}/edits/${edit.id}:commit`, { method: "POST" })
  } catch (error) {
    await call(token, "Discarding the edit", `${API}/edits/${edit.id}`, { method: "DELETE" }).catch(() => {})
    if (!(error instanceof PlayError) || error.status !== 403) throw error
    console.log(`Production refused as expected (HTTP 403): ${error.message}`)
    return
  }
  // The commit went through: remove the production draft again, then fail loudly.
  const cleanup = await call(token, "Creating a cleanup edit", `${API}/edits`, { method: "POST" })
  await call(token, "Removing the production draft", `${API}/edits/${cleanup.id}/tracks/production`, json({ track: "production", releases: [] }))
  await call(token, "Committing the cleanup", `${API}/edits/${cleanup.id}:commit`, { method: "POST" })
  throw new Error("The service account could commit a production release; the draft was removed again. Remove its production permission now.")
}

if (import.meta.url === `file://${process.argv[1]}` || process.argv[1]?.endsWith("play.mjs")) {
  const [command, ...args] = process.argv.slice(2)
  const run = command === "upload" ? upload(...args) : command === "check-production-refused" ? checkProductionRefused(...args) : null
  if (!run) {
    console.error("Usage: play.mjs upload <bundle.aab> <notes.md> [track] | check-production-refused <versionCode>")
    process.exit(2)
  }
  run.catch((error) => {
    console.error(`::error::${error.message}`)
    process.exit(1)
  })
}
