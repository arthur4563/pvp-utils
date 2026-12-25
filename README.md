# PvP Utils

Fabric-Mod für Minecraft 1.21.11 (nur Client).

- **Blast Checker**: färbt Rüstung mit Explosionsschutz ein
- **Totem-Pops**: zählt Pops und erkennt das Server-Totem automatisch
- **Totem-Highlighter**: hebt Totems im Inventar, in Kisten und in der Hotbar hervor
- **Warnungen**: kein Totem in der Offhand, Rüstung fast kaputt
- **InvSee-Übersicht**: zählt die Items im Fenster, wenn der Server `/invsee` anbietet
- **Item Lock**: gesperrte Items können nicht gedroppt werden (Taste K)
- **Pop- und Kill-Effekte**: 70 eigene Effekte mit Live-Galerie, Favoriten und Zufall
- **Cosmetics**: 62 eigene 3D-Modelle und Umhänge mit Bewegung (Kopf, Gesicht, Flügel, Begleiter, Waffen, Totem), auch mit dem Skin von Freunden
- **Neon-Ringe, Perlen-Spur, Item-Größen**: alles einstellbar
- **HUD-Editor und Menü**: Größe, Farben und Stil anpassen, Einstellungen als Code teilen
- **Auto-Update** über die Releases dieses Repositories

Alle Effekte und Anzeigen sieht nur der Spieler selbst.

## Installation
Fabric Loader für 1.21.11 installieren und `pvp-utils-<version>.jar` aus den
[Releases](../../releases) in den `mods`-Ordner legen. Fabric API ist schon enthalten.

Menü: **Rechte Shift-Taste**.

## Bauen
```
./gradlew build
```
Die Jar liegt danach in `build/libs/`.
