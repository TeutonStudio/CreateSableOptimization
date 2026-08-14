#!/usr/bin/env python3
"""Synchronise exact TerrArchitecture Create/Sable/Simulated binaries for development.

Usage:
  python3 scripts/sync_terrarchitecture_mods.py /path/to/TerrArchitecture/mods

The script identifies top-level mods by metadata inside each JAR rather than relying on
filenames.  Simulated 1.3.0 is JarJar-embedded in Create Aeronautics.  Its original nested
JAR is copied to ``dependencies/compile`` for compilation; at runtime only the Aeronautics
bundle is copied so NeoForge does not discover Simulated twice.
"""
from __future__ import annotations

import shutil
import sys
import tomllib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COMPILE = ROOT / "dependencies" / "compile"
RUNTIME = ROOT / "dependencies" / "runtime"
TARGETS = {"create", "sable", "aeronautics_bundled"}
EXPECTED = {"create": "6.0.10", "sable": "2.0.1", "aeronautics_bundled": "1.3.0"}
SIMULATED_ENTRY = "META-INF/jarjar/dev.simulated_team.simulated.simulated-neoforge-1.21.1-1.3.0.jar"
META_NAMES = ("META-INF/neoforge.mods.toml", "META-INF/mods.toml")
def inspect(jar: Path) -> tuple[set[str], str | None]:
    ids: set[str] = set()
    version = None
    try:
        with zipfile.ZipFile(jar) as zf:
            for name in META_NAMES:
                if name not in zf.namelist():
                    continue
                text = zf.read(name).decode("utf-8", errors="replace")
                metadata = tomllib.loads(text)
                for mod in metadata.get("mods", []):
                    modid = mod.get("modId")
                    if isinstance(modid, str):
                        ids.add(modid)
                        if version is None and isinstance(mod.get("version"), str):
                            version = mod["version"]
    except (zipfile.BadZipFile, OSError, tomllib.TOMLDecodeError):
        pass
    return ids, version


def clean_previous_sync() -> None:
    for directory in (COMPILE, RUNTIME):
        for jar in directory.glob("*.jar"):
            jar.unlink()


def extract_compile_jarjars(bundle: Path) -> None:
    """Expose JarJar libraries to javac without adding duplicate runtime mods."""
    with zipfile.ZipFile(bundle) as zf:
        for entry in zf.namelist():
            if not entry.startswith("META-INF/jarjar/") or not entry.endswith(".jar"):
                continue
            extracted = COMPILE / Path(entry).name
            extracted.write_bytes(zf.read(entry))


def bundled_simulated(bundle: Path) -> str | None:
    extracted = COMPILE / Path(SIMULATED_ENTRY).name
    if not extracted.is_file():
        raise RuntimeError(f"Kein eingebettetes Simulated in {bundle.name}")
    ids, version = inspect(extracted)
    if "simulated" not in ids:
        raise RuntimeError(f"Ungültige eingebettete Simulated-JAR in {bundle.name}")
    return version


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__.strip(), file=sys.stderr)
        return 2
    mods = Path(sys.argv[1]).expanduser().resolve()
    if not mods.is_dir():
        print(f"Kein Mods-Verzeichnis: {mods}", file=sys.stderr)
        return 2

    COMPILE.mkdir(parents=True, exist_ok=True)
    RUNTIME.mkdir(parents=True, exist_ok=True)
    found: dict[str, tuple[Path, str | None]] = {}

    for jar in sorted(mods.glob("*.jar")):
        ids, version = inspect(jar)
        for modid in TARGETS & ids:
            found[modid] = (jar, version)

    missing = TARGETS - found.keys()
    if missing:
        print("Fehlende Mod-IDs: " + ", ".join(sorted(missing)), file=sys.stderr)
        return 1

    clean_previous_sync()
    for modid, (jar, version) in sorted(found.items()):
        shutil.copy2(jar, COMPILE / jar.name)
        shutil.copy2(jar, RUNTIME / jar.name)
        expected = EXPECTED.get(modid)
        marker = ""
        if expected and version and expected not in version:
            marker = f"  WARNUNG: erwartet {expected}"
        print(f"{modid:10s} {version or 'unbekannt':18s} <- {jar.name}{marker}")

    for jar, _ in found.values():
        extract_compile_jarjars(jar)

    simulated_version = bundled_simulated(found["aeronautics_bundled"][0])
    if simulated_version != "1.3.0":
        print(f"Simulated hat unerwartete Version: {simulated_version or 'unbekannt'}", file=sys.stderr)
        return 1
    print(f"{'simulated':10s} {simulated_version:18s} <- eingebettet in {found['aeronautics_bundled'][0].name} (nur Compile)")

    print("\nJARs nach dependencies/compile und dependencies/runtime kopiert.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
