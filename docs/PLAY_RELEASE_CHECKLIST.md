# Checkliste: MECHA//TODO in Google Play veröffentlichen

Status: Arbeitsliste für den Herausgeber, erstellt am 2026-11-30. Google-Angaben wurden an diesem Tag in der Play-Console-Hilfe geprüft. Prüfe sie beim Einreichen erneut in der Console. Technische Details stehen in [IDEA.md Abschnitt 14](IDEA.md#14-google-play-and-launch-preparation) und im [Implementierungsplan, Abschnitt 12](IMPLEMENTATION_PLAN.md#12-owner-controlled-release-prerequisites).

Die Liste ist nach Vorlaufzeit sortiert. Punkte mit "(ich)" bereitet die Implementierung vor; du prüfst und gibst frei.

## 1. Jetzt starten, wegen langer Vorlaufzeit

- [x] **D-U-N-S-Nummer beantragt am 2026-11-30.** D&B hat den Eingang bestätigt, Bearbeitungszeit bis zu 5–6 Werktage, also etwa bis 2026-12-08. Antwort kommt an `kontakt@`. Direkt und kostenlos bei Dun & Bradstreet. Laut Google kann das bis zu 30 Tage dauern. Keine Drittanbieter bezahlen, Google warnt ausdrücklich vor hohen Gebühren solcher Dienste. Ohne D-U-N-S-Nummer lässt sich kein Organisationskonto anlegen.
- [x] **Name und Adresse im Antrag:** Rechtlicher Name `Stefan Eideloth-Karger`, genau so wie auf der Gewerbeanmeldung. Name und Adresse müssen später exakt mit dem Google-Zahlungsprofil übereinstimmen, einschließlich Schreibweise, Bindestrich und Straße. Abweichungen blockieren die Verifizierung. "Stefan Karger" ist nur der Anzeigename im Store.
- [x] **D-U-N-S-Nummer erhalten am 2026-12-03** (Mail von D&B an `kontakt@`, Referenz im Postfach; die Nummer steht nicht im öffentlichen Repository). Eintrag in UPIK geprüft: Name `Stefan Eideloth-Karger`, Adresse mit der Schreibweise `Blumenstr. 1a`; im Zahlungsprofil genauso übernommen. Ursprüngliche Prüfpunkte: Name `Stefan Eideloth-Karger`, Adresse und Telefon genau wie später im Google-Zahlungsprofil. Abweichungen über das Digital Service Center von D&B korrigieren lassen.
- [x] **Kontotyp:** Organisationskonto für dein angemeldetes Kleinstgewerbe (Einzelunternehmen). Googles Beschreibung "commercial, industrial, professional, or governmental activities" passt auf ein angemeldetes Gewerbe; ausdrücklich genannt werden Einzelunternehmen aber nicht. Achte bei der Registrierung darauf, ob die Console etwas anderes verlangt, bevor du die Gebühr zahlst.
- [x] Firmen-Telefonnummer und Firmen-E-Mail vorhanden.
- [x] **E-Mail-Rollen festgelegt.** Bei Organisationskonten zeigt Google im Store den rechtlichen Namen, die D-U-N-S-Nummer, die Geschäftsadresse sowie Entwickler-E-Mail und -Telefon.

  | Adresse | Verwendung | Öffentlich |
  | --- | --- | --- |
  | `play@stefan-karger.de` (Alias von kontakt@) | Login des Google-Kontos für die Play Console | nein |
  | `kontakt@stefan-karger.de` | Kontakt-E-Mail des Kontos, über die Google dich erreicht; auch für den D-U-N-S-Antrag bei Dun & Bradstreet | nein |
  | `support@stefan-karger.de` | Entwickler-E-Mail im Store, Support-Adresse in der App und in der Datenschutzerklärung | ja |

## 2. Website stefan-karger.de

- [x] Website ist online, mit Deutsch unter `/` und Englisch unter `/en/`.
- [x] Impressum ist verlinkt (`/impressum/`, englisch `/en/legal-notice/`). Lass rechtlich prüfen, ob es für den App-Vertrieb ausreicht.
- [x] **Datenschutzseiten für MECHA//TODO** nach dem Muster deiner n8n-Seiten, eine pro Sprache. Vorbereitet im Website-PR https://github.com/stefan-karger/astro-portfolio/pull/8 (App-Seiten und Datenschutzerklärungen, Entwurfsstand 2026-11-30). Live seit 2026-12-03 (Website-PR #8 squash-gemergt); beide URLs mit HTTP 200 geprüft.
  - **Erinnerung:** Der PR bleibt offen, bis die finalen Daten feststehen: geprüfte Datenschutztexte, aktuelles Datum und der Google-Play-Link statt des Hinweises "in Entwicklung". Danach wird er per Squash-Merge zusammengeführt; Auto-Merge mit Squash ist dann erlaubt. Verfolgt in Ticket 18.
  - Ausnahme: Verlangt die Play Console die Datenschutz-URL schon früher, etwa beim ersten internen Upload, wird der Entwurf vorher gemergt und in einem Folge-PR finalisiert.
  - Englisch: `https://stefan-karger.de/en/apps/mecha-todo/privacy-policy/`, Überschrift "MECHA//TODO privacy policy". Diese URL kommt in die Play Console.
  - Deutsch: `https://stefan-karger.de/apps/mecha-todo/datenschutz/`, Überschrift "Datenschutzerklärung für MECHA//TODO".
  - Optional eine kurze App-Seite unter `/en/apps/mecha-todo/` und `/apps/mecha-todo/`, wie bei n8n.
  - Beide Seiten verlinken aufeinander.
  - Googles Anforderungen: HTTPS mit gültigem Zertifikat, weltweit ohne Login und ohne Geoblocking erreichbar, normale Webseite statt PDF, klar als Datenschutzerklärung betitelt, App oder Herausgeber genannt. Eine Sprache schreibt Google nicht vor. Weil die App standardmäßig englisch ist, brauchst du trotzdem beide Fassungen.
- [x] **Text beider Fassungen (ich).** Der Entwurf steht im Website-PR. Vor dem Release prüfe ich ihn gegen das tatsächliche Verhalten der fertigen App. Jede Webseite muss wörtlich mit dem Text in den App-Einstellungen derselben Sprache übereinstimmen. Stelle die Seiten erst online, wenn die Release-Version feststeht. Am 2026-12-03 gegen Release-Kandidat 0.1.2 geprüft, GitHub-Vertrieb ergänzt; `node scripts/check-privacy-policy.mjs` bestätigt, dass App und Live-Seiten absatzgenau übereinstimmen.
- [ ] **Support-E-Mail testen:** eine Testmail an `support@stefan-karger.de` schicken und den Empfang prüfen. Vermutlich schon durch den Bestätigungscode der Play Console bei der Kontoerstellung erledigt; noch vom Herausgeber zu bestätigen.

## 3. Play-Console-Organisationskonto (nach Eingang der D-U-N-S-Nummer)

- [x] Google-Konto mit `play@stefan-karger.de` angelegt (2026-12-01), noch ohne Play Console und ohne Zahlungsprofil.
- [x] Authenticator-App für dieses Konto hinzugefügt (2026-12-01).
- [x] 2-Schritt-Bestätigung aktiviert (2026-12-01), mit Authenticator-App und Telefonnummer.
- [x] Backup-Codes erzeugt und im Passwortmanager gesichert (2026-12-01).
- [x] Konto vom Typ "Organisation" ("Organisation oder Unternehmen") angelegt und die einmalige Gebühr gezahlt (2026-12-03). Prepaid-Karten lehnt Google ab (OR_CCR_61); bezahlt mit der Debit Mastercard des Geschäftskontos.
- [x] Zahlungsprofil vom Typ Organisation mit Name und Adresse exakt wie bei D&B angelegt (2026-12-03).
- [x] Eingetragen (2026-12-03): Entwicklername (Anzeige im Store) `Stefan Karger`, offizielle Firmen-Telefonnummer, Website `https://stefan-karger.de`, Kontaktperson und Kontakt-E-Mail `kontakt@`, Entwickler-E-Mail `support@` und Entwickler-Telefon. Den rechtlichen Namen `Stefan Eideloth-Karger` zeigt Google zusätzlich in den Entwicklerangaben.
- [x] **Händlerstatus (Trader) nach dem EU Digital Services Act** als "Händler" erklärt (2026-12-03). Bei einem Unternehmen ist das in der Regel "Händler"; im Zweifel rechtlich prüfen.
- [x] **Website bestätigt** (2026-12-03): Domain-Property `stefan-karger.de` in der Google Search Console per DNS-TXT-Eintrag bei Strato (`google-site-verification=…`, Präfix leer). Den TXT-Eintrag nicht löschen, sonst verfällt die Bestätigung. Die Play Console zeigt "Website bestätigt".
- [x] Dokumente für die Identitätsprüfung hochgeladen (2026-12-03).
- [x] Verifizierung durch Google abgeschlossen (2026-12-03).
- [x] Beide Telefonnummern bestätigt; "App erstellen" ist freigeschaltet (2026-12-03).
- Entfällt beim Organisationskonto: der geschlossene Test mit 12 Testern über 14 Tage und die Verifizierung eines physischen Android-Geräts. Beides gilt nur für neue persönliche Konten.

## 4. App anlegen und Signatur

- [x] App in der Console angelegt (2026-12-03): Name "Mecha Todo", Standardsprache Englisch (USA), Typ App (kein Spiel), kostenlos. "Automatischer Schutz" deaktiviert (Q42).
  - Achtung: Eine einmal kostenlos veröffentlichte App lässt sich nicht mehr auf kostenpflichtig umstellen. Das passt zur Entscheidung "kostenlos, ohne Käufe".
- [x] Übersetzung Deutsch (de-DE) für den Store-Eintrag hinzufügen.
- [x] Paketname `stefankarger.mechatodo` beim Anlegen festgelegt (2026-12-03).
- [x] **Signaturstrategie:** eigener App-Signaturschlüssel. Damit sind die GitHub-APK und die Play-Installation gegenseitig aktualisierbar (IDEA Abschnitt 14).
- [x] **App-Signaturschlüssel erzeugen (ich, mit dir).** Keystore und Passwörter gehören in deinen Passwortmanager plus ein Offline-Backup und sonst nur in die GitHub-Secrets, niemals ins Repository. Erledigt am 2026-12-01: `mecha-todo-release.jks`, Alias `mecha-todo`, SHA-256 des Zertifikats `16387d9fcb47ba29a44ea18838d6ccd6899ea3eef5e58ad2a3c49757bc21f764`.
- [x] Play App Signing mit dem eigenen Schlüssel eingerichtet (2026-12-03): mit `pepk.jar` und Googles `encryption_public_key.pem` verschlüsselt exportiert und hochgeladen. Die Console zeigt für den App-Signaturschlüssel denselben SHA-256-Fingerabdruck `16:38:7D:…:F7:64` wie der eigene Schlüssel.

## 5. GitHub-Automatisierung

- [x] **Signatur-Secrets** im GitHub-Repository unter Settings > Secrets and variables > Actions anlegen (ich sage dir die Namen): Keystore als Base64, Keystore-Passwort, Key-Alias, Key-Passwort. Erledigt am 2026-12-01: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_PASSWORD`. Der Alias steht direkt im Workflow; das Secret `ANDROID_KEY_ALIAS` wird nicht mehr gebraucht und kann gelöscht werden.
- [x] **Erstes App Bundle manuell hochgeladen** (2026-12-03): `mecha-todo-0.1.1.aab` (versionCode 1001) aus dem GitHub-Release in den internen Test-Track, Testerliste `Intern`. Über den Teilnahme-Link auf dem Pixel 10 Pro aus dem Play Store installiert.
- [x] **Dienstkonto für die automatische Übertragung** (2026-12-03): Projekt `mecha-todo-play`, Dienstkonto `github-play-upload@mecha-todo-play.iam.gserviceaccount.com`, nur App-Berechtigungen für Test-Tracks, Secret `PLAY_SERVICE_ACCOUNT_JSON`, lokale Datei gelöscht.
  - In der Google Cloud ein Projekt anlegen und die "Google Play Android Developer API" aktivieren.
  - Ein Dienstkonto erstellen und einen JSON-Schlüssel herunterladen.
  - In der Play Console unter "Nutzer und Berechtigungen" das Dienstkonto einladen. Gib ihm nur Rechte für Test-Tracks, keine für Produktions-Releases.
  - Den JSON-Schlüssel als GitHub-Secret hinterlegen und die lokale Datei danach löschen.

## 6. Store-Eintrag (Inhalte liefere ich, du prüfst)

- [x] Englisch und Deutsch jeweils: Titel `Mecha Todo` (höchstens 30 Zeichen), Kurzbeschreibung (höchstens 80), Beschreibung (höchstens 4.000). Freigegeben am 2026-12-03: `docs/store/listing.md`, Längen geprüft mit `node docs/store/check-listing.mjs`.
- [x] App-Symbol 512 × 512 (liegt bereits vor: `docs/assets/appicon/google-play-icon.png`).
- [x] Feature-Grafik 1024 × 500 in Englisch und Deutsch (ich). `docs/store/out/<lang>/<lang>_feature-graphic.png`, freigegeben am 2026-12-03 (Q43).
- [x] Sechs Smartphone-Screenshots je Sprache, hell und dunkel, aus der echten App in der jeweiligen Sprache (ich). Tablet-Screenshots, falls die App für Tablets beworben wird. `docs/store/out/<lang>/<lang>_01…06-*.png`, freigegeben am 2026-12-03 (Q43).
- [x] Kategorie "Productivity", Kontakt-E-Mail `support@stefan-karger.de`, Website, Datenschutz-URL (englisch).

## 7. App-Inhalte (Erklärungen in der Console)

Alle Antworten mit Begründung stehen in [store/declarations.md](store/declarations.md) (Entwurf vom 2026-12-04 aus dem Audit der Release-Version 0.1.3).

- [x] Datenschutzerklärung: englische URL aus Abschnitt 2.
- [x] Datensicherheit (Data safety): "keine Daten erhoben oder geteilt", bestätigt durch das Audit der Release-Version 0.1.3.
- [x] Werbung: "enthält keine Werbung".
- [x] App-Zugriff: keine Anmeldung nötig, alle Funktionen frei zugänglich.
- [x] Inhaltsbewertung: IARC-Fragebogen ausfüllen.
- [x] Zielgruppe: 13–15, 16–17 und 18+.
- [x] Gesundheit, Finanzfunktionen, Regierungs-App und News: jeweils "nein".
- [x] Werbe-ID: wird nicht verwendet.
- [x] Länder: alle, die das Konto zulässt.

## 8. Vor dem Live-Schalten

- [x] **Release-Kandidat (ich).** Er ist vom Release-Workflow gebaut und hat alle Prüfungen aus Phase 08 bestanden, mit Nachweisen in `docs/release-checklist.md`. Version 1.0.0 (versionCode 1000000) seit 2026-12-04 im internen Test; Hashes und Abgleich in [store/handoff-1.0.0.md](store/handoff-1.0.0.md).
- [x] Ziel-API: Google verlangt seit 2026-08-31 mindestens API 36. Die App zielt auf API 37 und erfüllt das (im Manifest von 0.1.3 geprüft, 2026-12-04).
- [x] **Interner Test** am 2026-12-04 vom Herausgeber auf dem Pixel 10 Pro erfolgreich abgeschlossen, ohne Befund. Ursprüngliche Vorgabe: Installiere die App aus dem internen Test-Track auf 2 bis 3 echten Geräten, mindestens eines auf Deutsch. Teste den Kernablauf: Aufgabe anlegen, abschließen, XP, Löschen mit Undo, Einstellungen, Erase, Neustart und Flugmodus. Freiwillig, aber dringend empfohlen.
- [ ] Den Pre-Launch-Bericht der Console auf Abstürze und Barrierefreiheitshinweise prüfen.

## 9. Live schalten

- [x] Produktions-Release 1.0.0 (1000000) mit Versionshinweisen angelegt (2026-12-07), noch nicht eingereicht. Vorgabe: Das geprüfte Release aus dem internen Test in die Produktion übernehmen, mit Release Notes in Englisch und Deutsch.
- [ ] Optional "Verwaltete Veröffentlichung" aktivieren. Dann geht die App nach der Freigabe erst live, wenn du auf "Veröffentlichen" klickst.
- [ ] Zur Prüfung einreichen. Die Prüfung neuer Apps kann mehrere Tage dauern.
- [ ] Nach der Freigabe den Store-Eintrag in beiden Sprachen kontrollieren: Name, Entwicklerangaben und Datenschutzlink. Die App einmal frisch aus dem Store installieren.

## 10. Jedes weitere Update

- [ ] Jede Änderung bekommt eine Changeset-Datei (`npx changeset`).
- [ ] Den "Version Packages"-Pull-Request mergen. Falls der Play-Upload am Ende scheitert (etwa wenn Google kurz nicht erreichbar ist), den Workflow "Play upload" mit der Version von Hand starten. Der Workflow baut daraus das signierte App Bundle und die APK, erstellt das GitHub-Release und lädt das App Bundle in den internen Test-Track.
- [ ] In der Console vom internen Test in die Produktion übernehmen.
- [ ] Die Anforderung an die Ziel-API steigt jährlich, meist Ende August. Plane das Update rechtzeitig.
- [ ] E-Mails und Hinweise der Play Console beachten, etwa neue Erklärungen und Fristen.
