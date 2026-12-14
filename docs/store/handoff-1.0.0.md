# Übergabe: MECHA//TODO 1.0.0 an Google Play

Stand 2026-12-04 (Ticket 18). Diese Übergabe endet direkt vor der Veröffentlichung. In die Produktion übernimmt und einreicht nur der Herausgeber in der Play Console.

## Release-Kandidat

| | |
| --- | --- |
| Version | 1.0.0, versionCode 1000000 |
| Revision | Tag `v1.0.0`, Commit `6e2435b936bc87490d0321abd103162c947d4054` (main, "Version Packages (#35)") |
| Gebaut von | Release-Workflow auf GitHub Actions, R8-optimierter Release-Build |
| GitHub-Release | https://github.com/stefan-karger/mecha-todo-android/releases/tag/v1.0.0 |
| Play | Automatisch in den internen Test-Track hochgeladen (versionCode 1000000) |
| App Bundle | `mecha-todo-1.0.0.aab`, SHA-256 `387944f749a5118cdbc12225a9e293d2bef43189b80f87b5311995c539d893d4` |
| APK | `mecha-todo-1.0.0.apk`, SHA-256 `e6b5864f87fa2e6a4792ae592a344bceeb615ee57ebb5e607d183d53a4f91df3` |
| Signatur | CN=Stefan Eideloth-Karger, C=DE; Zertifikat SHA-256 `16387d9fcb47ba29a44ea18838d6ccd6899ea3eef5e58ad2a3c49757bc21f764`, derselbe Schlüssel wie bei Play App Signing |
| Paket | `stefankarger.mechatodo`, minSdk 26, targetSdk 37 |

**Abgleich mit der getesteten Version:** Zwischen `v0.1.3` und `v1.0.0` hat sich nichts unter `app/` und `gradle/` geändert. Die APK von 1.0.0 hat dieselbe Dateiliste und, bis auf die Versionsangaben, dasselbe Manifest wie 0.1.3 (geprüft mit `aapt2` und `apksigner`, 2026-12-04). Die Tests an 0.1.3 und den Vorgängerversionen gelten deshalb für 1.0.0.

## Testergebnisse

Die Nachweise mit Befehl, Gerät und Datum stehen in [release-checklist.md](../release-checklist.md). Zusammengefasst:

- **Automatisch:** Unit-Tests, Lint und Debug-Build bei jedem Push. Die Gerätetests liefen je nach Stand mit 101 bis 107 Tests auf API 26, API 30, Pixel 8 (API 36), API 37, Tablet, Fold und einem 16-KB-Gerät; alle bestanden.
- **Abnahme (Ticket 16):**
  - lange Historie mit 10.000 Aufgaben
  - App-Prozess beendet in 25 Fällen
  - Sicherung, Neuinstallation und Übertragung
  - Flugmodus
  - Update-Installation
  - Desktop-Fenster und Fold
  - Tastaturfokus
  - 16-KB-Seiten
- **Echtes Gerät:** Pixel 10 Pro mit Android 17. Getestet wurden Gboard, das themenabhängige Icon, TalkBack und Switch Access.
- **Interner Test:** Am 2026-12-04 hat der Herausgeber die App aus dem internen Track auf dem Pixel 10 Pro installiert und den Kernablauf getestet. Kein Befund, keine Korrektur nötig.
- **Play-Upload:** Ab 0.1.2 automatisch über die API. Ein Produktions-Release lehnt Google für das Dienstkonto mit HTTP 403 ab.

## Erklärungen

Alle Antworten für "App-Inhalte" stehen in [declarations.md](declarations.md). Sie stützen sich auf das Audit der APK von 0.1.3, und 1.0.0 hat dasselbe Manifest.

## Store-Material

| Material | Datei | Status |
| --- | --- | --- |
| Titel, Kurz- und Langbeschreibung en-US und de-DE | [listing.md](listing.md) | freigegeben 2026-12-03 |
| Versionshinweise 1.0.0 en-US und de-DE | [listing.md](listing.md) | freigegeben 2026-12-03 |
| Alt-Texte der Screenshots | [listing.md](listing.md) | Entwurf, Freigabe offen |
| App-Symbol 512 × 512 | `docs/assets/appicon/google-play-icon.png` | freigegeben |
| Feature-Grafik 1024 × 500 | `docs/store/out/<lang>/<lang>_feature-graphic.png` | freigegeben 2026-12-03 |
| Sechs Smartphone-Screenshots je Sprache | `docs/store/out/<lang>/<lang>_01…06-*.png` | freigegeben 2026-12-03 |
| Datenschutzerklärung | https://stefan-karger.de/en/apps/mecha-todo/privacy-policy/ | online, gleicht der App (`node scripts/check-privacy-policy.mjs`) |

## Verbleibende Schritte in der Console

Die abhakbare Reihenfolge steht in [PLAY_RELEASE_CHECKLIST.md](../PLAY_RELEASE_CHECKLIST.md), Abschnitte 4, 6, 7, 8 und 9:

1. Store-Eintrag mit deutscher Übersetzung, Texten und Grafiken befüllen.
2. Store-Einstellungen eintragen und alle Seiten unter "App-Inhalte" ausfüllen.
3. Länder festlegen.
4. Pre-Launch-Bericht für 1.0.0 prüfen.
5. 1.0.0 aus dem internen Test in die Produktion übernehmen, mit den Versionshinweisen in beiden Sprachen.
6. Zur Prüfung einreichen.

Nach der Freigabe kommt der Google-Play-Link auf die beiden App-Seiten der Website.
