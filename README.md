![CSO running with the TerrArchitecture Create, Sable and Aeronautics stack](docs/images/cso-v0-client.png)

# Mod auf einen Blick

**Create Sable Optimization (CSO)** verbindet sichtbar ineinandergreifende Create-Zahnräder über zwei starr gekoppelte Sable-/Create-Simulated-Sublevel hinweg zu einer echten Create-Kinetikverbindung.

- [Deutsch: vollständige Dokumentation](README_deutsch.md)
- [English: full documentation](README_anglisch.md)

## Zielumgebung

| Komponente | Unterstützte Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.234 |
| Create | 6.0.10 |
| Sable | 2.0.1 |
| Create Simulated / Aeronautics | 1.3.0 |

CSO lässt Create weiterhin Geschwindigkeit, Übersetzung, Stress und Überlastung berechnen. Es kopiert keine Drehzahl und ersetzt keine Create- oder Simulated-Logik.

## Schnellstart für Entwickler

```bash
python3 scripts/sync_terrarchitecture_mods.py /pfad/zu/TerrArchitecture/mods
./gradlew runClient
./gradlew build
```

Der Synchronisationsschritt verwendet die Original-JARs der installierten TerrArchitecture-Instanz. Sie sind absichtlich nicht im Repository enthalten.
