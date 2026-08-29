# Kick

Kick with your foot, just like a punch. Low damage, big shove. Default key: X.

- **Minecraft:** 1.21.11
- **Loader:** Fabric
- **Mod id:** `kickmod`

## Building

```bash
./gradlew build
```

The jar lands in `build/libs/`.

## Releasing

Push a tag (`v1.0.0`). The workflow in `.github/workflows/release.yml` builds it
and uploads to Modrinth. Set `MODRINTH_PROJECT_ID` as a repo variable first, or
the run goes green and publishes nothing.

## Other Minecraft versions

This mod exists for more than one Minecraft version. The main version is built
from the repo root; the others live in their own subdirectories:

- `kickmod26 /`

They are **not** yet merged into a single Stonecutter source tree, so the release
workflow only builds the root version. Merging them is follow-up work.
