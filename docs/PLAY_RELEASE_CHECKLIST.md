# Checkliste: MECHA//TODO in Google Play veröffentlichen

Status: Arbeitsliste für den Herausgeber, erstellt am 2026-11-30. Google-Angaben wurden an diesem Tag in der Play-Console-Hilfe geprüft. Prüfe sie beim Einreichen erneut in der Console. Technische Details stehen in [IDEA.md Abschnitt 14](IDEA.md#14-google-play-and-launch-preparation) und im [Implementierungsplan, Abschnitt 12](IMPLEMENTATION_PLAN.md#12-owner-controlled-release-prerequisites).

Die Liste ist nach Vorlaufzeit sortiert. Punkte mit "(ich)" bereitet die Implementierung vor; du prüfst und gibst frei.

## 1. Jetzt starten, wegen langer Vorlaufzeit

- [ ] **D-U-N-S-Nummer beantragen.** Direkt und kostenlos bei Dun & Bradstreet. Laut Google kann das bis zu 30 Tage dauern. Keine Drittanbieter bezahlen, Google warnt ausdrücklich vor hohen Gebühren solcher Dienste. Ohne D-U-N-S-Nummer lässt sich kein Organisationskonto anlegen.
- [ ] **Name und Adresse im D&B-Eintrag prüfen.** Sie müssen später exakt mit dem Google-Zahlungsprofil übereinstimmen, einschließlich Schreibweise, Rechtsform und Straße. Abweichungen blockieren die Verifizierung.
- [ ] **Kontotyp klären.** Google beschreibt Organisationskonten für Unternehmen mit "commercial, industrial, professional, or governmental activities". Ob ein Einzelunternehmen dazu zählt, sagen die Hilfeseiten nicht ausdrücklich. Kläre das vor Zahlung der Gebühr, denn der Kontotyp muss zum tatsächlichen Herausgeber passen.
- [ ] **Öffentliche Angaben festlegen.** Bei Organisationskonten zeigt Google im Store den rechtlichen Namen, die D-U-N-S-Nummer, die Geschäftsadresse, die Entwickler-E-Mail und die Entwickler-Telefonnummer. Verwende dafür Firmennummer, Firmen-E-Mail und Geschäftsadresse, keine privaten Daten.
  - [x] Firmen-Telefonnummer vorhanden
  - [x] Firmen-E-Mail vorhanden

## 2. Website stefan-karger.de

- [x] Website ist online.
- [ ] **Datenschutzseite** unter `https://stefan-karger.de/mecha-todo/privacy`. Wenn du eine andere URL willst, sag es mir, damit App und Docs passen. Anforderungen: öffentlich, ohne Login, als normale Webseite statt PDF, auf Englisch, mit der Überschrift "MECHA//TODO privacy policy". Sie nennt den Herausgeber mit rechtlichem Namen und einen Kontakt.
- [ ] **Text der Datenschutzerklärung (ich).** Ich schreibe ihn aus dem tatsächlichen Verhalten der fertigen App. Die Webseite muss wörtlich mit dem Text in den App-Einstellungen übereinstimmen. Stelle ihn erst online, wenn die Release-Version feststeht.
- [ ] **Impressum und allgemeine Datenschutzerklärung der Website.** Für geschäftsmäßige Websites in Deutschland sind sie in der Regel Pflicht. Lass das rechtlich prüfen; es ist nicht Teil der App-Policy.
- [ ] **Support-E-Mail festlegen.** Entweder der vereinbarte Alias `mecha-todo@stefan-karger.de` oder deine Firmen-E-Mail. Sie erscheint öffentlich im Store und in der App. Schicke eine Testmail und prüfe, dass sie ankommt.

## 3. Play-Console-Organisationskonto (nach Eingang der D-U-N-S-Nummer)

- [ ] Google-Konto für die Console mit aktivierter 2-Schritt-Bestätigung vorbereiten.
- [ ] Konto vom Typ "Organisation" anlegen und die einmalige Gebühr zahlen (am 2026-09-23 waren es 25 USD; den Betrag zeigt die Console).
- [ ] Zahlungsprofil vom Typ Organisation mit Name und Adresse exakt wie bei D&B anlegen.
- [ ] Offizielle Firmen-Telefonnummer, Website `https://stefan-karger.de`, Kontaktperson sowie Entwickler-E-Mail und -Telefon eintragen.
- [ ] **Händlerstatus (Trader) nach dem EU Digital Services Act** direkt bei der Kontoerstellung erklären. Bei einem Unternehmen ist das in der Regel "Händler"; im Zweifel rechtlich prüfen.
- [ ] Verifizierung durch Google abwarten.
- Entfällt beim Organisationskonto: der geschlossene Test mit 12 Testern über 14 Tage und die Verifizierung eines physischen Android-Geräts. Beides gilt nur für neue persönliche Konten.

## 4. App anlegen und Signatur

- [ ] App in der Console anlegen: Name "Mecha Todo", Standardsprache Englisch (USA), Typ App (kein Spiel), kostenlos.
  - Achtung: Eine einmal kostenlos veröffentlichte App lässt sich nicht mehr auf kostenpflichtig umstellen. Das passt zur Entscheidung "kostenlos, ohne Käufe".
- [ ] Paketname `stefankarger.mechatodo` bestätigen. Er wird mit dem ersten Upload dauerhaft festgelegt.
- [ ] Play App Signing aktiviert lassen.
- [ ] **Upload-Schlüssel (ich, mit dir).** Ich erzeuge die Keystore-Datei mit dir. Keystore und Passwörter gehören in deinen Passwortmanager plus ein Offline-Backup, niemals ins Repository.

## 5. Store-Eintrag (Inhalte liefere ich, du prüfst)

- [ ] Titel `Mecha Todo` (höchstens 30 Zeichen), Kurzbeschreibung (höchstens 80), Beschreibung (höchstens 4.000).
- [ ] App-Symbol 512 × 512 (liegt bereits vor: `docs/assets/appicon/google-play-icon.png`).
- [ ] Feature-Grafik 1024 × 500 (ich).
- [ ] Sechs Smartphone-Screenshots, hell und dunkel, aus der echten App (ich). Tablet-Screenshots, falls die App für Tablets beworben wird.
- [ ] Kategorie "Productivity", Kontakt-E-Mail, Website, Datenschutz-URL.

## 6. App-Inhalte (Erklärungen in der Console)

- [ ] Datenschutzerklärung: URL aus Abschnitt 2.
- [ ] Datensicherheit (Data safety): voraussichtlich "keine Daten erhoben oder geteilt". Ich bestätige das erst nach dem Audit der fertigen Release-Version.
- [ ] Werbung: "enthält keine Werbung".
- [ ] App-Zugriff: keine Anmeldung nötig, alle Funktionen frei zugänglich.
- [ ] Inhaltsbewertung: IARC-Fragebogen ausfüllen.
- [ ] Zielgruppe: 13–15, 16–17 und 18+.
- [ ] Gesundheit, Finanzfunktionen, Regierungs-App und News: jeweils "nein".
- [ ] Werbe-ID: wird nicht verwendet.
- [ ] Länder: alle, die das Konto zulässt.

## 7. Vor dem Live-Schalten

- [ ] **Release-Kandidat (ich).** Alle Prüfungen aus Phase 08 bestanden, mit Nachweisen in `docs/release-checklist.md`.
- [ ] Ziel-API: Google verlangt seit 2026-08-31 mindestens API 36. Die App zielt auf API 37 und erfüllt das.
- [ ] **Interner Test.** Das signierte App Bundle in den internen Test-Track laden. Installiere es auf 2 bis 3 echten Geräten über den Play Store und teste den Kernablauf: Aufgabe anlegen, abschließen, XP, Löschen mit Undo, Einstellungen, Erase, Neustart und Flugmodus. Freiwillig, aber dringend empfohlen.
- [ ] Den Pre-Launch-Bericht der Console auf Abstürze und Barrierefreiheitshinweise prüfen.

## 8. Live schalten

- [ ] Produktions-Release mit Version 1.0 und den Release Notes anlegen.
- [ ] Optional "Verwaltete Veröffentlichung" aktivieren. Dann geht die App nach der Freigabe erst live, wenn du auf "Veröffentlichen" klickst.
- [ ] Zur Prüfung einreichen. Die Prüfung neuer Apps kann mehrere Tage dauern.
- [ ] Nach der Freigabe den Store-Eintrag kontrollieren: Name, Entwicklerangaben und Datenschutzlink. Die App einmal frisch aus dem Store installieren.

## 9. Danach

- [ ] Jedes Update braucht einen höheren `versionCode`.
- [ ] Die Anforderung an die Ziel-API steigt jährlich, meist Ende August. Plane das Update rechtzeitig.
- [ ] E-Mails und Hinweise der Play Console beachten, etwa neue Erklärungen und Fristen.
