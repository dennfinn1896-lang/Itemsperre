# Multi Keybinds (Fabric, Minecraft 26.3)

Jede Steuerung bekommt Zusatztasten. Unter Optionen → Steuerung erscheinen hinter jeder
Aktion zusätzliche Einträge, zum Beispiel "Springen (Zusatztaste 1)". Dort belegst du sie
wie normale Tasten. Sie werden in options.txt gespeichert.

- Anzahl der Zusatztasten pro Aktion: `EXTRA_COUNT` in `MultiKeybindsClient.java` (Standard 2).
- Tastatur und Maustasten, kurze Taps und Gedrückthalten.
- Für Steuerungen anderer Mods werden ebenfalls Zusatztasten angelegt, ohne übersetzten Namen.

## Bauen

Am einfachsten über GitHub Actions: Projektinhalt in ein Repository hochladen
(inklusive `.github`), im Reiter Actions den Lauf "build" abwarten und das Artefakt
`multi-keybinds-jar` herunterladen. Die Datei ohne `-sources` im Namen ist die Mod.

Lokal: JDK 25 und aktuelles Gradle, dann `gradle build`. JAR in `build/libs/`.

Zum Spielen wird die Fabric API für 26.3 im mods-Ordner benötigt.
