# Play Console: App-Inhalte

Entwurf für Ticket 18, Stand 2026-12-04. Die Antworten stützen sich auf das Audit der Release-Version **0.1.3** (unten). Sie gelten auch für **1.0.0**: Deren APK hat dieselbe Dateiliste und, bis auf die Versionsangaben, dasselbe Manifest (geprüft 2026-12-04, siehe [handoff-1.0.0.md](handoff-1.0.0.md)).

Die Console fragt manche Punkte anders oder in anderer Reihenfolge, als sie hier stehen. Maßgeblich ist der Sinn der Antwort. Wenn eine Frage auftaucht, die hier fehlt, nicht raten, sondern nachfragen.

Ort in der Console: **App-Inhalte** (unter "Richtlinien und Programme" bzw. "Monitor and improve" → "Policy and programs" → "App content").

## Audit der Release-Version 0.1.3

Geprüft am 2026-12-04 mit `aapt2 dump` an `mecha-todo-0.1.3.apk` aus dem GitHub-Release (SHA-256 `47afc50b03e9732f7635edad1f2dcf30de88a94213f13126236c47e2f7455e65`), versionCode 1003, minSdk 26, targetSdk 37.

| Prüfpunkt | Ergebnis |
| --- | --- |
| Berechtigungen | Nur `stefankarger.mechatodo.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. AndroidX legt sie selbst an; sie schützt app-interne Broadcasts und ist keine Laufzeitberechtigung. Kein `INTERNET`, kein `AD_ID`, keine Standort-, Kamera-, Kontakt-, Speicher- oder Benachrichtigungsberechtigung. |
| Komponenten | `MainActivity` (Launcher). Aus AndroidX: App Startup, Room-Invalidierungsdienst (nicht exportiert), Profile Installer (nur mit der Systemberechtigung `DUMP` erreichbar). |
| Bibliotheken | 69 Einträge unter `META-INF/*.version`, ausschließlich `androidx.*` und `kotlinx.coroutines`. Kein Analyse-, Absturzbericht-, Werbe- oder Firebase-SDK, keine Google-Play-Dienste. |
| Native Bibliotheken | Nur `libandroidx.graphics.path.so` (Compose). |
| Sicherung | `allowBackup=false`, `fullBackupContent` und `dataExtractionRules` schließen alle Bereiche aus (Ticket 16: `bmgr backupnow` meldet "Backup is not allowed"). |
| Netzwerk | Die App selbst baut keine Verbindung auf. Zwei Schaltflächen in den Einstellungen übergeben auf Antippen an andere Apps: die Datenschutzerklärung an den Browser, `support@stefan-karger.de` an die E-Mail-App. Was danach passiert, liegt bei diesen Apps und beim Nutzer. |
| Protokolle | Bei Fehlern schreibt die App nur den Fehlertyp ins Systemprotokoll des Geräts, nie Aufgabentext (`TodoRepository`, `Log.w`). Im Audit von 0.1.0 stand in 116.679 Logcat-Zeilen kein Aufgabentext (Ticket 16). |

## Datenschutzerklärung

URL: `https://stefan-karger.de/en/apps/mecha-todo/privacy-policy/`

## Werbung

**Nein**, die App enthält keine Werbung.

## App-Zugriff

**Alle Funktionen sind ohne besonderen Zugriff verfügbar.** Es gibt keine Anmeldung, kein Konto, keinen Code und keine Bezahlschranke. Anleitung für Prüfer ist nicht nötig.

## Inhaltsbewertung (IARC-Fragebogen)

- **E-Mail-Adresse:** `kontakt@stefan-karger.de`. Die IARC verschickt dorthin die Bewertungsbestätigung; sie wird nicht im Store angezeigt.
- **Kategorie:** "Alle anderen App-Typen" bzw. "Dienstprogramm, Produktivität, Kommunikation oder Sonstiges". Nicht "Spiel": XP und Ränge belohnen erledigte Aufgaben, es gibt kein Spielgeschehen.
- **Alle Inhaltsfragen mit "Nein"** beantworten: Gewalt, Blut, Angst/Horror, Sexualität, Nacktheit, vulgäre Sprache, Drogen, Alkohol, Tabak, Glücksspiel, simuliertes Glücksspiel, diskriminierende Inhalte.
  - Die Rangbezeichnungen (Kadett bis Marschall, Alfa bis Zulu) sind nur Titel; es gibt keine Waffen, Kämpfe oder Gewaltdarstellung.
- **Interaktive Funktionen:**
  - Nutzer können miteinander kommunizieren oder Inhalte austauschen: **Nein**. Aufgaben bleiben auf dem Gerät.
  - Standort wird mit anderen geteilt: **Nein**.
  - Kauf digitaler Güter: **Nein**.
  - Uneingeschränkter Internetzugang oder Webbrowser in der App: **Nein**. Der Datenschutz-Link öffnet den Browser des Geräts außerhalb der App.
- **Erwartetes Ergebnis:** die niedrigste Altersstufe (etwa USK 0, PEGI 3, ESRB Everyone). Das Ergebnis vergibt die IARC; zeigt sie etwas anderes, bitte vor dem Speichern melden.

## Zielgruppe und Inhalte

- **Altersgruppen:** 13–15, 16–17 und 18 und älter (Entscheidung im Implementierungsplan). Keine Gruppe unter 13.
- **Könnte die App unbeabsichtigt Kinder ansprechen?** Vorschlag: **Nein**. Die App ist ein Werkzeug für Aufgabenlisten; Store-Texte und Grafiken zeigen Alltags- und Arbeitsaufgaben, keine Figuren, Spiele oder kindgerechte Gestaltung. Das ist deine Einschätzung; Google kann sie im Review anders sehen.
- Weil keine Gruppe unter 13 gewählt ist, gilt das Familienprogramm nicht.

## Datensicherheit (Data safety)

Google zählt nur Daten als **erhoben**, die die App vom Gerät überträgt. Daten, die nur auf dem Gerät verarbeitet und gespeichert werden, sind keine Erhebung. Übergaben an andere Apps, die der Nutzer selbst auslöst (Browser, E-Mail-App), sind keine Erhebung durch diese App.

- **Erhebt oder teilt deine App erforderliche Nutzerdatentypen?** → **Nein.**
- Damit entfallen die Fragen zu Verschlüsselung bei der Übertragung und zur Löschanfrage. Erscheinen sie trotzdem: Daten werden nicht übertragen; gelöscht werden sie in der App mit "Lokale Daten löschen" oder durch Deinstallieren.
- **Ergebnis im Store:** "Keine Daten erhoben" und "Keine Daten mit Drittanbietern geteilt".
- Absturzberichte, die Android und Google Play von sich aus sammeln (Android Vitals), gehören nicht in dieses Formular; die App sendet keine eigenen.

## Werbe-ID

**Nein**, die App verwendet keine Werbe-ID. Das Manifest enthält die Berechtigung `com.google.android.gms.permission.AD_ID` nicht.

## Gesundheits-Apps

**Keine Gesundheitsfunktionen.** In der Liste nichts ankreuzen. Die Store-Texte machen keine medizinischen Versprechen.

## Finanzfunktionen

**"Meine App bietet keine Finanzfunktionen."**

## Behörden-App

**Nein.**

## Nachrichten-App

**Nein.**

## KI-Assets (im Store-Eintrag, Schritt "Bewerten")

**"Assets nicht kennzeichnen"**, Entscheidung des Herausgebers vom 2026-12-07.

- Das App-Symbol stammt aus `docs/assets/appicon_logo.png`, erzeugt mit gpt-image 2.0 (C2PA-Nachweis in der Datei). Screenshots und Feature-Grafik sind echte App-Aufnahmen, per Skript gerahmt.
- Google verlangt die Kennzeichnung für Assets, die der Entwickler als von den Vorschriften erfasst ansieht ([Hilfe](https://support.google.com/googleplay/android-developer/answer/17262077?hl=en)). Ein stilisiertes Logo ist nach den geprüften Fachartikeln kein Deepfake im Sinne des EU AI Act. Andere Länder wurden nicht geprüft.

## Händlerstatus auf App-Ebene

**Ja**, der Händlerstatus gilt für diese App. Nutzungsbedingungen: leer, es gibt keine.

## Weitere Erklärungen

Fragt die Console nach Fotos und Videos, Vordergrunddiensten, Vollbild-Intents, exakten Weckern, Standort im Hintergrund oder Kontolöschung: Die App nutzt nichts davon. Diese Erklärungen erscheinen normalerweise nur, wenn das App Bundle die passende Berechtigung enthält oder die App Konten anbietet.

## Store-Einstellungen und Vertrieb

- **Preis:** kostenlos, ohne In-App-Käufe.
- **Länder und Regionen:** alle, die das Konto zulässt.
- **Kategorie, Kontakt, Website:** siehe [listing.md](listing.md), Abschnitt "Store settings".
- **Geräte:** Smartphones, Tablets und Foldables, wie von der Console vorgegeben. Dafür ist die App getestet (`docs/release-checklist.md`). Keine weiteren Formfaktoren wie Wear OS, Android TV, Android Auto oder XR hinzufügen.
