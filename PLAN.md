# Projektplan: Sudoku Android App (APK)

## 1. Projektübersicht & Zielsetzung
Entwicklung einer schlanken, nativen Android-Applikation (**APK**) zum Spielen von Sudoku im klassischen **Papier- & Zeitungs-Look**. Der Fokus liegt auf einem ablenkungsfreien, authentischen Spielerlebnis mit unendlich vielen, mathematisch eindeutig lösbaren Rätseln.

---

## 2. Technologie-Stack & Build-Umgebung
- **Plattform:** Native Android (Mindestversion: Android 8.0 / API 26, Ziel: Android 14/15 / API 35)
- **Sprache:** Kotlin
- **UI-Framework:** Jetpack Compose (deklaratives UI, ideal für das 9×9-Raster und flüssige Papier-Ästhetik)
- **Architektur:** MVVM (Model-View-ViewModel) mit `StateFlow` für reaktive UI-Updates
- **Persistenz:** `SharedPreferences` / `DataStore` (zum automatischen Zwischenspeichern des aktuellen Spielstands beim Schließen der App)
- **Build-System:** Gradle (Kotlin DSL) + Android SDK (`assembleDebug` / `assembleRelease` erzeugt die direkt installierbare `.apk`-Datei)

---

## 3. Design & Visueller Stil: „Klassisch / Papier-Optik“
Das Interface orientiert sich an einem hochwertigen Rätselheft oder einer Tageszeitung:
- **Farbpalette:**
  - **Hintergrund (Papier):** Warmes Creme / Elfenbein (`#F6F1E7` bzw. `#EFE8D8` für hervorgehobene Blöcke)
  - **Drucktinte (Vorgegebene Zahlen):** Tiefes Anthrazit / Druckschwarz (`#1E1C1A`)
  - **Spieler-Einträge (Handschrift/Stift):** Klassisches Dunkelblau (`#1F4E79`) oder Bleistift-Grau (`#3A3A3A`)
  - **Ausgewähltes Feld:** Sanfte Ocker-/Bernstein-Hervorhebung (`#E6D2B5`)
  - **Konflikte / Fehler (optional bei Prüfung):** Dezentes Stempel-Rot (`#A83232`)
- **Typografie:**
  - Vorgegebene Zahlen und Überschriften in einer klassischen **Serifenschrift** (`FontFamily.Serif`), passend zum Zeitungsdruck.
  - Klare Kontraste zwischen den dicken 3×3-Blockrahmen (`2.5.dp`) und den feinen inneren Zellenlinien (`0.75.dp`).

---

## 4. Kernfunktionen (Scope)

### 4.1 Sudoku-Engine (Generator & Solver)
- **Backtracking-Generator:** Erzeugt in Millisekunden ein vollständig ausgefülltes, valides 9×9-Gitter durch zufällige Permutation.
- **Eindeutigkeits-Prüfung (Unique Solution Check):** Beim schrittweisen Entfernen von Zahlen prüft der integrierte Solver nach jedem Schritt, ob **exakt eine** gültige Lösung existiert. Rätsel müssen niemals geraten werden.
- **4 Schwierigkeitsgrade** (gesteuert über die Anzahl der Startzahlen / freien Felder):
  1. **Leicht:** ~42–45 vorgegebene Zahlen (36–39 freie Felder)
  2. **Mittel:** ~34–38 vorgegebene Zahlen (43–47 freie Felder)
  3. **Schwer:** ~28–32 vorgegebene Zahlen (49–53 freie Felder)
  4. **Experte:** ~23–26 vorgegebene Zahlen (55–58 freie Felder)

### 4.2 Spielfeld, Bedienung & Standard-Komfortfunktionen
- **9×9 Interaktives Spielfeld:**
  - Antippen einer Zelle wählt diese aus; Zeile, Spalte und der 3×3-Block werden dezent schattiert.
  - **Zahlen-Hervorhebung:** Tippt man auf eine Zelle mit einer Zahl (z. B. `7`), werden alle anderen `7`er auf dem Spielfeld optisch hervorgehoben.
- **Zahlenleiste (1–9):** Am unteren Bildschirmrand zum schnellen Eintragen; bereits vollständig platzierte Zahlen (9× vorhanden) werden ausgegraut.
- **Typische Standard-Werkzeuge:**
  - **Notiz-Modus (Bleistift):** Umschalter für kleine Kandidaten-Zahlen (1–9 im 3×3-Miniraster innerhalb einer Zelle). Beim Eintragen einer finalen Zahl werden passende Notizen in derselben Zeile/Spalte/Block automatisch bereinigt.
  - **Undo (Rückgängig):** Macht die letzten Züge Schritt für Schritt rückgängig.
  - **Radiergummi (Löschen):** Entfernt die Zahl oder Notizen im ausgewählten Feld.
  - **Tipp (Hint):** Füllt auf Wunsch das aktuell ausgewählte (oder ein zufälliges) leeres Feld mit der korrekten Zahl.
- **Fehler-Feedback & Spielsteuerung:**
  - **Sofortige Regel-Konflikt-Anzeige:** Doppelte Zahlen in derselben Zeile, Spalte oder im 3×3-Block (sowie auf Wunsch Abweichungen von der Lösung) werden sofort in dezentem Stempel-Rot (`#A83232`) markiert.
  - **Timer & Neues Spiel:** Dezente Zeitanzeige oben sowie Dialog für *Neues Spiel* (Leicht, Mittel, Schwer, Experte). Beim ersten App-Start (oder wenn kein laufendes Spiel gespeichert ist) fragt die App zuerst nach dem gewünschten Schwierigkeitsgrad, statt ungefragt ein Spiel zu starten.
  - **Auto-Save & Sieg-Erkennung:** Das laufende Spiel (inkl. Notizen und Timer) wird automatisch gespeichert; bei vollständigem, fehlerfreiem Gitter erscheint eine Glückwunsch-Ansicht (inkl. Hinweis bei neuer Bestzeit und direkter Schwierigkeitsauswahl für das nächste Spiel).
- **Lokale Nutzer-Statistik (`SharedPreferences`):**
  - Eigener **„Statistik“-Button** in der Zeitungs-Kopfzeile mit Auswertungs-Tabs für *Leicht*, *Mittel*, *Schwer* und *Experte*.
  - Erfasst pro Schwierigkeitsgrad: **Begonnene Spiele**, **Gelöste Rätsel** (inkl. Gewinnquote in `%`), **Fehlerfrei gelöste Spiele** (0 Fehler, 0 Tipps), **Beste Zeit (Rekord)** und **Durchschnittszeit**.
  - Übergreifende **Siegesserie (Aktuelle & Beste Streak)** sowie eine Reset-Funktion mit Sicherheitsabfrage.

---

## 5. Kompakte, Token-sparende Projektstruktur (`d:\Sudoku`)

Um den Build schlank zu halten und beim Erstellen möglichst wenige Tokens zu verbrauchen, bündeln wir den Kotlin-Code in **3 klar strukturierte Kerndateien**:

```text
d:\Sudoku\
├── PLAN.md
├── README.md
├── sudoku.apk                  # Fertig gebaute, direkt installierbare Android-APK
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/                     # Adaptives App-Icon im Papier-/Zeitungs-Stil
        └── java/com/example/sudoku/
            ├── SudokuEngine.kt      # Generator, Backtracking-Solver, 4 Schwierigkeitsgrade
            ├── GameViewModel.kt     # GameUiState, Undo-Stack, Notizen, Auto-Save, Timer & Statistik
            └── MainActivity.kt      # Papier-Theme, 9x9 Zeitungs-Grid, Statistik-Dialog, Toolbar & Zahlenpad
```

---

## 6. Umsetzungs-Phasen (Roadmap – Abgeschlossen)

1. **Phase 1 – Android-Projekt-Setup (erledigt):** Gradle-Konfiguration (Android SDK 35) und `AndroidManifest.xml` eingerichtet.
2. **Phase 2 – Sudoku-Engine (`SudokuEngine.kt`) (erledigt):** Backtracking-Generator & eindeutiger Lösungs-Prüfer für *Leicht*, *Mittel*, *Schwer* und *Experte*.
3. **Phase 3 – Spiellogik & Statistik (`GameViewModel.kt`) (erledigt):** `GameUiState` (`StateFlow`), Notiz-Modus mit automatischer Kandidaten-Bereinigung, Undo-Verlauf, Konflikt-Erkennung, Timer, Auto-Save und lokale Spieler-Statistik pro Schwierigkeitsgrad.
4. **Phase 4 – Papier-UI (`MainActivity.kt`) (erledigt):** Zeitungs-Design mit Serifenschrift, 9×9-Raster, Zahlen-Hervorhebung, Statistik-Dialog, Werkzeugleiste (Undo, Löschen, Notizen, Tipp) und Ziffernblock.
5. **Phase 5 – APK-Build & GitHub-Release (erledigt):** Kompilierte `.apk` unter `d:\Sudoku\sudoku.apk` bereitgestellt und samt `README.md` auf GitHub gepusht.

---

## 7. Festgelegte Standards (Entscheidungen)
- **Notizen & Undo:** Aktiviert (Branchenstandard bei Sudoku-Apps, inkl. automatischem Entfernen von Notizen in Zeile/Spalte/Block nach Zahleneingabe).
- **Fehler-Anzeige:** Sofortiges visuelles Feedback bei Regelkonflikten (Stempel-Rot) + Hervorhebung gleicher Zahlen auf dem Brett.
- **Lokale Statistik:** Dauerhaft lokal gespeichert pro Schwierigkeitsgrad (Spiele, Siegrate, fehlerfreie Siege, Bestzeit, Durchschnittszeit, Siegesserie).
- **Architektur:** Kompakte 3-Dateien-Struktur für minimalen Token-Verbrauch und schnelle Wartbarkeit.
