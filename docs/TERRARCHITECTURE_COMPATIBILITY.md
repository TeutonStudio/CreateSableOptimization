# TerrArchitecture compatibility audit

## CSO 0.1.3: Simulated 1.3.2 update (2026-10-17)

The current build targets Minecraft 1.21.1, NeoForge 21.1.234, Create 6.0.10,
Sable 2.0.5, Create Simulated / Aeronautics 1.3.2, and KotlinForForge 5.11.0.
The historical TerrArchitecture audit below describes the previous platform, not a
revalidation of every add-on against the updated dependencies.

### Binary verification

The original Aeronautics bundle and Sable binaries were available locally. Simulated
was extracted from the bundle for compilation; runtime still loads only the bundle.
Old 1.3.0/2.0.1 binaries and the old embedded Veil dependency were replaced rather
than left beside the new versions on the compile classpath.

- `DockingConnectorBlockEntity` retains public instance methods `tick()V`, `unDock()V`,
  `getOtherConnector()LDockingConnectorBlockEntity;` (full original package), and
  `isLocked()Z`. The existing docking mixin and reflection boundary remain valid.
- `javap -c -p` output for Simulated's `extra_kinetics.RotationPropagatorMixin` is
  identical between 1.3.0 and 1.3.2. CSO's existing additive integration is retained.
- All direct Sable calls compile against Sable 2.0.5.
- Three JUnit tests inspect the actual compile dependency bytecode with ASM. They
  check the public docking API, Create kinetic mixin targets, and the client phase
  mixin target. Missing classes, duplicate target classes, changed signatures, or
  changed static/instance method kinds fail the build.
- CSO metadata permits Simulated `[1.3.2,1.3.3)` and Sable `[2.0.5,2.0.6)`.
  Older versions and unverified future versions are not declared supported.

Original dependency SHA-256 hashes:

| Binary | SHA-256 |
| --- | --- |
| `create-aeronautics-bundled-1.21.1-1.3.2.jar` | `a3f330d4757640f8715d991a43eedb826e4d0e51558d859c843ae6693bd35f1e` |
| `sable-neoforge-1.21.1-2.0.5.jar` | `c8710f85bc780bbf523e6726ceaaf76dd0b8c61479db497b382c6bb34317e7ab` |

### Validation and limits

`./gradlew build` passed with Java 21, including all three binary compatibility tests.
The development client discovered CSO 0.1.3, Simulated/Aeronautics/Offroad 1.3.2,
Sable 2.0.5 and Veil 4.3.2. CSO initialized successfully, the local world loaded,
and the integrated server initialized Rapier physics for all three vanilla dimensions.
The world and its sublevels were subsequently saved successfully. No CSO mixin,
reflection, or linkage error appeared during this launch and world-load check.

The first client attempt failed in NeoForge's early-window handoff. Disabling
`earlyWindowControl` in the ignored local `run/client/config/fml.toml` allowed the
client to start; this is a development-environment setting, not part of the shipped mod.

This check does not establish gear ratios, stress propagation, undocking behaviour,
or full-pack compatibility through a controlled gameplay test. Follow the in-world
steps in the READMEs for those checks. A separate dedicated-server launch has not
been verified in this update.

## Historical audit: Simulated 1.3.0

Target snapshot taken from `TeutonStudio/TerrArchitecture` master on 2026-08-14.

## Pinned platform

- Minecraft 1.21.1
- NeoForge 21.1.234
- Create 6.0.10
- Sable 2.0.1
- Create Simulated / Aeronautics: 1.3.0
- KotlinForForge 5.11.0

## Relevant installed integrations

TerrArchitecture contains a large Create/Sable surface including Create Aeronautics 1.3.0,
Create Propulsion: Simulated 1.1.4, Create: Simulated Additions 0.2.2, Simulated Addition 1.0.2,
Simulated Extra 0.2.5-beta, Create: Connected 1.2.0, Create Big Cannons 5.11.3 and many Sable
compatibility add-ons.

CSO is implemented in Kotlin and declares KotlinForForge 5.11.0 as its required language
provider. The actual pack JAR is used locally for development and remains outside version control,
like the other proprietary/modpack-distributed dependency binaries.

## Conflict analysis

### Create Simulated extra kinetics: compatible by construction

Simulated already injects into `RotationPropagator#getConnectedNeighbours` and
`getPotentialNeighbourLocations`, and wraps the cog checks in `getRotationSpeedModifier`.
CSO does not overwrite any of those methods. It runs with a lower mixin priority and appends
to the final neighbour lists. For a CSO-owned cross-sublevel edge only, the speed modifier is
returned at method HEAD; normal Simulated connections continue through Simulated's original
wrappers.

### Create: Connected: low risk

Create: Connected also injects at RETURN of `getPotentialNeighbourLocations`, rewriting
forwarded positions. Its implementation explicitly preserves the list and only changes entries
whose target is an `IConnectionForwardingBlock`. A CSO edge points directly at a cogwheel, so it
is not forwarded. CSO's lower priority additionally means it sees the already-processed list.

### Create Big Cannons: low risk for ordinary cogwheels

CBC wraps `handleAdded`, `findConnectedNeighbour`, `handleRemoved`, and missing-source
propagation for block entities implementing its multiple-kinetic-interface API. CSO bypasses
`findConnectedNeighbour` only for its own explicitly registered virtual edge. Normal Create/CBC
connections are untouched. The cross-sublevel feature is intentionally limited to ordinary
`ICogWheel` block entities; CBC multiple-interface blocks are not registered as bridges unless
they are themselves reported by Create as cogwheels.

### Other Create add-ons

The registry accepts any block state recognized by Create's `ICogWheel` helpers, so compatible
addon cogwheels can participate without special-casing their classes. Shafts, chain drives,
belts, gearboxes and speed-controller links are intentionally excluded.

## Existing TerrArchitecture dev-profile caveat

TerrArchitecture already documents that its complete imported development profile can fail before
TerrArchitecture code is reached, notably around Easy Magic/Puzzles Lib registry restoration and
follow-on failures in Additional Structures / Veil. Those pre-existing failures are not treated as
CSO incompatibilities. For CSO acceptance, first use the minimal Create + Sable + Simulated profile,
then the full `runModpackClient` integration profile.

## Runtime safety choices

1. No `@Overwrite` mixins.
2. No modification of Sable constraints or physics bodies.
3. No direct RPM copying.
4. Create remains authoritative for speed propagation, ratios, stress and overstress.
5. Docking access is reflective and limited to the public `getOtherConnector()` / `isLocked()`
   methods, reducing hard binary coupling to Simulated internals.
6. Loaded cogwheels are registered on initialize/remove. CSO does not scan chunks every tick.
7. A docking pair is recalculated every 10 ticks; only gears belonging to the two docked grids
   are compared, and distance rejection occurs before full geometry checks.
8. Multiple docking connectors between the same structures are reference-safe: active virtual
   edges are rebuilt from the union of all locked dock pairs, so undocking one connector does not
   drop a gear edge still justified by another lock.
9. Client rendering reconstructs the same locked dock pairs from synced Simulated state. For an
   active CSO cog edge only, Create's local-coordinate tooth phase is adjusted to the equivalent
   Sable global-coordinate phase; normal cogwheels retain Create's renderer unchanged.

## Known limitations of v0.1.0

- This is a source-level compatibility audit. The full TerrArchitecture runtime was not executable
  in the artifact environment, so the final proof is a real pack launch plus an in-world stress test.
- The Simulated dependency range is pinned to the 1.3.x API generation. If the bundled Simulated
  mod reports a different version despite Aeronautics 1.3.0, adjust the metadata range only after
  checking `getOtherConnector()` and `isLocked()` still exist.
- Geometry assumes a rigidly locked docking pair. During approach/alignment, no bridge is created.
- Position tolerance is 0.14 blocks and axis tolerance is roughly 7 degrees. This deliberately
  rejects visibly misaligned gears instead of creating surprising power links.
