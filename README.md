# Item-Sperre (Fabric, Minecraft Java 26.3)

Taste **J** öffnet ein Menü mit allen Items. Linksklick sperrt oder entsperrt ein Item
(roter Punkt = nicht wegwerfen). Gesperrte Items lassen sich nicht wegwerfen.

**Rechtsklick** sperrt das Aufsammeln (blauer Punkt). Ausgewählte Items stehen oben.
Das wirkt nur in Einzelspielerwelten und selbst geöffneten LAN-Welten.

## Bauen (einmalig)

1. Java-Entwicklerpaket (JDK) 25 installieren, z. B. von https://adoptium.net
2. Die Vorlage laden: https://github.com/FabricMC/fabric-example-mod/tree/26.3
   (grüner Knopf "Code" -> "Download ZIP") und entpacken.
3. In der Vorlage den Ordner `src` **löschen**.
4. Aus diesem Projekt `src`, `build.gradle`, `settings.gradle` und `gradle.properties`
   in den Vorlagen-Ordner kopieren (vorhandene Dateien ersetzen).
5. Im Vorlagen-Ordner ein Terminal öffnen:
   - Windows: `.\gradlew.bat build`
   - Mac/Linux: `chmod +x gradlew && ./gradlew build`
6. Die fertige Mod liegt in `build/libs/itemsperre-1.0.0.jar`.

## Installieren

1. Fabric Loader für 26.3 installieren: https://fabricmc.net/use/installer/
2. In den Ordner `.minecraft/mods` legen: **Fabric API** (für 26.3) und die `itemsperre`-jar.
3. Spiel mit dem Fabric-Profil starten.

## Grenzen

- Gesperrt wird die Item-Art (z. B. alle Diamantschwerter), nicht ein einzelnes Exemplar.
- Beim Tod fallen Items trotzdem zu Boden.
- Schließt du ein Inventar mit einem Item am Mauszeiger und ist kein Platz frei,
  kann es trotzdem herausfallen.
- In Truhen legen oder verbrauchen bleibt erlaubt.
- Die Liste steht in `config/itemsperre.json` und gilt für alle Welten und Server.
