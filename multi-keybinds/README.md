# Multi Keybinds (Fabric, Minecraft 1.21.11)

Jede Steuerung bekommt Zusatztasten. Im Menü unter Optionen → Steuerung erscheinen
hinter jeder Aktion zusätzliche Einträge, zum Beispiel "Angreifen/Zerstören (Zusatztaste 1)".
Dort belegst du sie wie normale Tasten. Sie werden in options.txt gespeichert.

- Anzahl der Zusatztasten pro Aktion: `EXTRA_COUNT` in `MultiKeybindsClient.java` (Standard 2).
- Funktioniert mit Tastatur und Maustasten, auch bei kurzen Taps und Gedrückthalten.
- Zusatztasten für Mod-Steuerungen werden ebenfalls angelegt, haben aber keinen übersetzten Namen.

## Bauen

1. JDK 21 installieren.
2. Versionen in `gradle.properties` prüfen (am besten aus deinem Auktions-Mod-Projekt kopieren).
3. `gradle build` (oder `./gradlew build`, falls du den Wrapper aus deinem anderen Projekt kopierst).
4. Die JAR liegt danach in `build/libs/multi-keybinds-1.0.0.jar` (nicht die `-sources`-Datei).

Benötigt Fabric API im mods-Ordner.
