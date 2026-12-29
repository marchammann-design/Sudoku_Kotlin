# Sudoku – Klassische Papier-Edition (Android / Kotlin)

Eine schlanke, werbefreie und komplett offline spielbare **Sudoku-App für Android** im klassischen **Zeitungs- & Papier-Design**, entwickelt mit **Kotlin** und **Jetpack Compose**.

---

## ✨ Features

- **Echter Sudoku-Generator mit Eindeutigkeits-Garantie:**
  - Erzeugt unendlich viele neue Rätsel per Backtracking & MRV-Heuristik.
  - Jedes generierte Rätsel wird mathematisch darauf geprüft, dass **exakt eine eindeutige Lösung** existiert (kein Raten notwendig).
- **4 Schwierigkeitsgrade:**
  - **Leicht** (45 Vorgaben)
  - **Mittel** (36 Vorgaben)
  - **Schwer** (30 Vorgaben)
  - **Experte** (26 Vorgaben)
- **Klassische Papier- & Zeitungs-Optik:**
  - Angenehmer, warmer Creme-/Elfenbein-Hintergrund (`#F6F1E7`) mit klassischer Serifenschrift (`FontFamily.Serif`).
  - Gedruckte Vorgabezahlen in tiefer Drucktinte, eigene Einträge in klassischem Füllfederhalter-Blau (`#1B4B78`).
- **Komfortable Bedienung & Werkzeuge:**
  - **Bleistift-Notizen (1–9):** Kandidaten-Modus mit automatischer Bereinigung in derselben Zeile, Spalte und im 3×3-Block, sobald eine Zahl gesetzt wird.
  - **Undo (Rückgängig):** Bis zu 60 Schritte rückgängig machen.
  - **Radiergummi & Tipp-Funktion (Hint):** Schnelles Löschen oder Aufdecken eines korrekten Feldes.
  - **Intelligente Hervorhebung:** Markiert automatisch Zeile, Spalte, 3×3-Block sowie identische Zahlen auf dem gesamten Spielfeld. Bereits vollständig platzierte Ziffern (9×) werden auf der Zahlenleiste ausgegraut.
  - **Sofortige Konflikt-Anzeige:** Regelverstöße und Fehler werden dezent in Stempel-Rot hervorgehoben.
- **Auto-Save & Lokale Spieler-Statistik:**
  - Laufende Spiele (inkl. Notizen und Timer) werden automatisch lokal gespeichert. Ist kein laufendes Spiel vorhanden, fragt die App beim Start zuerst nach dem gewünschten Schwierigkeitsgrad (kein ungewolltes Auto-Start-Spiel).
  - Im Gewinn-Dialog kann direkt der Schwierigkeitsgrad für die nächste Runde gewählt werden.
  - **Statistik pro Schwierigkeitsgrad:** Begonnene & gelöste Rätsel, Gewinnquote in `%`, fehlerfreie Siege, persönliche Bestzeit, Durchschnittszeit sowie aktuelle & beste Siegesserie (Streak).

---

## 📲 Installation (APK)

Die aktuelle APK kannst du über die **[GitHub Releases](https://github.com/marchammann-design/Sudoku_Kotlin/releases)** oder direkt hier im Repository herunterladen:

👉 **[`sudoku.apk`](sudoku.apk)** herunterladen und auf jedem Android-Gerät (ab **Android 8.0 / API 26**) installieren.

---

## 🗂️ Projektstruktur

Das Projekt ist bewusst kompakt und übersichtlich in **3 Kotlin-Kerndateien** aufgebaut:

```text
Sudoku_Kotlin/
├── sudoku.apk                  # Direkt installierbare Android-APK
├── PLAN.md                     # Architektur- & Projektplan
├── build.gradle.kts            # Root-Gradle-Konfiguration
├── settings.gradle.kts
└── app/
    ├── build.gradle.kts        # App-Abhängigkeiten (Jetpack Compose, Material 3, ViewModel)
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/                # Adaptives App-Icon im Papier- & Zeitungs-Design
        └── java/com/example/sudoku/
            ├── SudokuEngine.kt # Zufalls-Generator, Backtracking-Solver & Konfliktprüfung
            ├── GameViewModel.kt# UI-State (StateFlow), Undo-Stack, Notizen, Auto-Save & Statistik
            └── MainActivity.kt # Compose-UI im Papier-Stil, 9x9-Raster & Dialoge
```

---

## 🛠️ Selbst kompilieren (Build)

Voraussetzungen:
- **Android SDK** (API 35)
- **JDK 17 / 21**

Debug-APK über Gradle bauen:

```bash
./gradlew assembleDebug
```

Die erzeugte APK befindet sich anschließend unter `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📄 Lizenz

Dieses Projekt steht unter der **[MIT-Lizenz](LICENSE)**.
