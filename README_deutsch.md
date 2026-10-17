# Create Sable Optimization

Create Sable Optimization (CSO) ergänzt Create um kinetische Verbindungen zwischen Zahnrädern, die sich über zwei starr gekoppelte Sable-/Create-Simulated-Sublevel hinweg sichtbar berühren.

[Zur Sprachübersicht](README.md) · [English documentation](README_anglisch.md)

## Was CSO macht

Ein stationärer Create-Antrieb und eine gedockte Konstruktion können über ein korrekt ausgerichtetes Zahnräderpaar verbunden werden. CSO fügt dafür ausschließlich virtuelle Nachbarn in Creates `RotationPropagator` ein. Create bleibt dadurch für Drehzahl, Übersetzungsverhältnis, Stresskapazität, Stressverbrauch, Kreiserkennung und Überlastung zuständig.

Unterstützt werden die von Create erkannten Zahnräder:

- kleines zu kleinem Zahnrad: 1:1, gegenläufig;
- großes zu kleinem Zahnrad: 2:1 beziehungsweise 1:2, gegenläufig;
- großes zu großem Zahnrad: Creates rechtwinklige Großzahnrad-Geometrie.

Nicht überbrückt werden Wellen, Riemen, Kettenantriebe, Getriebe, Pumpen oder beliebige andere kinetische Blöcke. Eine Verbindung entsteht erst, wenn beide Docking Connectors verriegelt sind und die Räder innerhalb der zulässigen Positions- und Achsentoleranz tatsächlich ineinandergreifen.

## Zielplattform

| Komponente | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.234 |
| Create | 6.0.10 |
| Sable | 2.0.5 |
| Create Simulated / Aeronautics | 1.3.2 |
| KotlinForForge | 5.11.0 |

Die Kompatibilitätsanalyse für die vorhandenen TerrArchitecture-Erweiterungen steht in [docs/TERRARCHITECTURE_COMPATIBILITY.md](docs/TERRARCHITECTURE_COMPATIBILITY.md).

## Installation im Modpack

1. Baue CSO mit `./gradlew build`.
2. Kopiere die erzeugte JAR aus `build/libs/` in den `mods`-Ordner derselben TerrArchitecture-Instanz.
3. Verwende Create 6.0.10, Sable 2.0.5 und das Aeronautics-/Simulated-Bundle 1.3.2. Entferne beim Aktualisieren die jeweiligen alten JARs.

CSO bringt keine Kopien dieser Mods mit.

## Entwicklungsumgebung

Sable, Create und Simulated werden nicht über angenommene Maven-Koordinaten bezogen. Stelle
stattdessen die tatsächlich installierten Pack-Binaries lokal in `dependencies/compile/` und
`dependencies/runtime/` bereit:

```bash
./gradlew runClient
./gradlew build
```

Neben Create 6.0.10 und Sable 2.0.5 werden das Aeronautics-Bundle mit Simulated 1.3.2 und
KotlinForForge 5.11.0 benötigt. Aeronautics enthält Simulated als JarJar-Abhängigkeit; zur
Laufzeit wird nur das Bundle geladen, wodurch keine doppelte Simulated-Mod-ID entsteht.
Diese Pack-Abhängigkeiten und lokale Hilfsskripte sind absichtlich nicht versioniert.

## In-World-Test

1. Baue einen stationären Create-Antrieb mit Zahnrad.
2. Baue auf einer Sable-Konstruktion ein passendes Zahnrad mit einer Create-Maschine, etwa einer mechanischen Pumpe.
3. Richte beide Räder aus und verriegele die Docking Connectors.
4. Prüfe Drehrichtung, Übersetzung und Stressverhalten.
5. Löse die Docking-Verbindung wieder: Das virtuelle Zahnradpaar muss verschwinden und beide Netze müssen neu berechnet werden.

## Technische Hinweise

Die vollständige Implementierung ist in Kotlin geschrieben und verwendet KotlinForForge als
NeoForge-Sprachloader. CSO verwendet additive Mixins und keine `@Overwrite`s. Besonders bei
`RotationPropagator` ergänzt CSO nur seine explizit registrierten Quer-Sublevel-Kanten;
reguläre Create- und Simulated-Verbindungen bleiben unverändert. Der Client rekonstruiert aktive
Docking-Kanten aus dem synchronisierten Simulated-Zustand und korrigiert ausschließlich für diese
Räder Creates lokalen Zahnphasenversatz in den globalen Sable-Raum.

## Lizenz

All Rights Reserved. Copyright (c) 2026 TeutonStudio.
