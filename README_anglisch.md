# Create Sable Optimization

Create Sable Optimization (CSO) adds kinetic connections between Create cogwheels that visibly mesh across two rigidly docked Sable/Create Simulated sublevels.

[Language overview](README.md) · [Deutsche Dokumentation](README_deutsch.md)

## What CSO does

A stationary Create power source and a docked contraption can be connected through a correctly aligned pair of cogwheels. CSO adds only virtual neighbours to Create's `RotationPropagator`; Create remains responsible for speed, ratios, stress capacity, stress consumption, cycle detection, and overstress.

The mod bridges Create-recognised cogwheel contacts only:

- small to small: 1:1, reversed;
- large to small: 2:1 or 1:2, reversed;
- large to large: Create's perpendicular large-cog geometry.

Shafts, belts, chain drives, gearboxes, pumps, and arbitrary kinetic blocks are not bridged. A connection exists only while both Docking Connectors are locked and the cogwheels meet the configured position and axis tolerances.

## Target platform

| Component | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.234 |
| Create | 6.0.10 |
| Sable | 2.0.1 |
| Create Simulated / Aeronautics | 1.3.0 |

See [the TerrArchitecture compatibility audit](docs/TERRARCHITECTURE_COMPATIBILITY.md) for the reviewed integrations.

## Installing in the modpack

1. Build CSO with `./gradlew build`.
2. Copy the generated JAR from `build/libs/` into the `mods` directory of the same TerrArchitecture installation.
3. Keep the pack's existing Create, Sable, and Aeronautics/Simulated JARs unchanged.

CSO does not bundle copies of those mods.

## Development setup

Sable, Create, and Simulated are not fetched from guessed Maven coordinates. Instead, synchronise the real binaries installed by TerrArchitecture:

```bash
python3 scripts/sync_terrarchitecture_mods.py /path/to/TerrArchitecture/mods
./gradlew runClient
./gradlew build
```

The Aeronautics bundle contains Simulated as a JarJar dependency. The synchronisation script exposes that original JAR and the embedded compile APIs locally. At runtime it loads only the bundle, avoiding a duplicate Simulated mod ID.

## In-world test

1. Build a stationary Create drive with a cogwheel.
2. Build a Sable contraption with a matching cogwheel and a Create machine, such as a mechanical pump.
3. Align the cogwheels and lock the Docking Connectors.
4. Check direction, ratio, and stress behaviour.
5. Undock: the virtual cogwheel edge must disappear and both networks must recalculate.

## Technical notes

CSO uses additive mixins and no `@Overwrite`s. In particular, it appends only its explicitly registered cross-sublevel edges to `RotationPropagator`; normal Create and Simulated connections are left intact. The client reconstructs active docking edges from Simulated's synchronised state and corrects Create's local tooth-phase offset in Sable global space only for those cogwheels.

## License

All Rights Reserved. Copyright (c) 2026 TeutonStudio.
