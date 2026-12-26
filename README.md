# BankPvP Mod

Fabric-Mod für Minecraft 1.21.11 (nur Client).

- **Blast Checker**: färbt Rüstung mit Explosionsschutz ein
- **Totem-Pops**: zählt, wer wie viele Totems poppt
- **Totem-Highlighter**: hebt Totems im Inventar, in Kisten und in der Hotbar hervor
- **Warnungen**: kein Totem in der Offhand, Rüstung fast kaputt
- **InvSee-Übersicht**: zählt die Items im Fenster, wenn der Server `/invsee` anbietet
- **Item Lock**: gesperrte Items können nicht gedroppt werden (Taste K)
- **Pop- und Kill-Effekte**: 82 eigene Effekte mit Live-Galerie (auch Pixel-Effekte, bei denen der Gegner in bunte Würfel zerfällt), Favoriten und Zufall
- **Cosmetics**: 260 eigene 3D-Modelle und Umhänge, Flaggen von über 230 Ländern mit Bewegung (Kopf, Gesicht, Flügel, Schulter, Rüstung, Schwanz, Schuhe, Fußspur, Begleiter, Waffen, Totem), auch mit dem Skin von Freunden
- **Gameplay**: Fullbright, kein Nebel, klares Wasser, Zoom (C halten), eigene Zeit und eigenes Wetter, realistischer Himmel oder eigene Himmel-Bilder, Nordlichter, Wolken, Partikel, niedriges Feuer, Farbfilter, Schlag-Animation. Alles nur Optik bei dir
- **Hitboxen**: Form, Farben, Dicke, Füllung, Augen- und Blicklinie mit Vorschau; wie F3+B nie durch Wände und nie bei Unsichtbaren
- **Wegpunkte**: eigene Markierungen in der Welt (Taste N, beim Schleichen auf den Block, den du anschaust), immer in der Block-Mitte. Durch Blöcke sichtbar oder nicht, Form, Farbe, Größe ab 1 Pixel, Text, Lichtstrahl und Sichtweite einstellbar, nur für dich sichtbar
- **Durability Guard**: stoppt Werkzeuge kurz vor dem Kaputtgehen (Prozent oder Haltbarkeit, Ausnahmen, Taste)
- **Pop-Animation**: Größe, Dauer, Höhe und Drehung vom Totem im Bild
- **Cape-Manager**: eigene Bilder als Umhang, andere mit der Mod sehen sie
- **Auto-Text**: bis zu 10 Texte oder Befehle auf eigene Tasten legen (auch Seitentasten der Maus)
- **Egap-Färber**: Goldäpfel in eigener Farbe, klappt mit jedem Texturen-Paket
- **Emotes**: 57 Tänze, Gesten und Akrobatik mit Emote-Rad (Taste B halten), andere mit der Mod sehen sie live
- **Neon-Ringe, Perlen-Spur, Item-Größen**: alles einstellbar
- **HUD-Editor und Menü**: Größe, Farben und Stil anpassen, Einstellungen als Code teilen
- **Auto-Update** über die Releases dieses Repositories

## Cosmetics von anderen sehen
Wer die Mod hat und sein Outfit teilt, bekommt bei anderen mit der Mod ein kleines Bank-Symbol am Namen (Symbol: Noto Color Emoji, SIL Open Font License).
Wer die Mod hat, sieht die Cosmetics und den Kill-Effekt von anderen, die sie auch haben. Dafür schickt die Mod die
eigene Spieler-ID (UUID) und das Outfit an einen kleinen Dienst (Ordner [`server`](server)). Namen von Freunden gehen nur
mit, wenn das Outfit ihren Skin zeigt. Trägst du einen eigenen Umhang aus dem
Cape-Manager, geht auch das verkleinerte Umhang-Bild (160x128) mit und ist für alle mit der Mod sichtbar. Chat oder der Server, auf dem man spielt, werden nicht gesendet.
Ausschalten: Effekte → Andere Spieler → „Mein Outfit teilen“, das Outfit wird dann beim Dienst gelöscht.

## Installation
Fabric Loader für 1.21.11 installieren und `pvp-utils-<version>.jar` aus den
[Releases](../../releases) in den `mods`-Ordner legen. Fabric API ist schon enthalten.

Menü: **Rechte Shift-Taste**.

## Bauen
```
./gradlew build
```
Die Jar liegt danach in `build/libs/`.

Discord: https://discord.gg/ffnhaKxzAT

## Jars ohne Auto-Update
`tools/mc26/jar.sh` baut nach `build/jars/` die Fassungen ohne Auto-Update für Minecraft 1.21.11 und 26.4.x (gleicher Stand wie die normale Version). Unterschiede zwischen den Minecraft-Versionen stehen in `tools/mc26/port.py`.
