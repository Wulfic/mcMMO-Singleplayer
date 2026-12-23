# Bands

mcMMO Singleplayer ships one **band** per major Minecraft line. Each band is its own branch, with its own code and
releases. `master` holds documentation only: no mod code lives here.

| Band | Branch | Minecraft | Loaders | Release | Status |
|---|---|---|---|---|---|
| **26.x** | [`mc/26.x`](../../tree/mc/26.x) | 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 | Fabric, NeoForge, Forge; Quilt on 26.1 – 26.3 (no Quilt Loader runs 26.4 yet) | [`v2.1.0+26.1-26.4.1`](../../releases/tag/v2.1.0%2B26.1-26.4.1): one jar per Minecraft line, each carrying every loader it names | **current**: every fix and feature lands here |
| 1.21.11 | [`mc/1.21.11`](../../tree/mc/1.21.11) | 1.21.11 | Fabric | [`mc1.21.11-v1.5.2`](../../releases/tag/mc1.21.11-v1.5.2) | frozen |
| 1.21 – 1.21.10 | `mc/1.21.1`, `mc/1.21.3`, `mc/1.21.4`, `mc/1.21.5`, `mc/1.21.8`, `mc/1.21.10` | 1.21 – 1.21.10 | Fabric | `mc<version>-v1.4.0`, one per branch | frozen |
| 26.1 – 26.3, 1.x | `mc/26.1.2`, `mc/26.2`; tag `mc26.3-v1.5.2` | 26.1 – 26.3 | Fabric | superseded by the 26.x band; their 1.5.2 releases were removed, the tags kept | archived |

**Frozen** means kept and downloadable, with no fixes, features or back-ports unless the owner asks for one by name.
**Archived** means the code stays in git (branch or tag) and the 26.x band replaces it.

2.0 (and every 2.x since) is a clean break from 1.x: it does not read 1.x player profiles or configs. See the
[Installation](../../wiki/Installation) page for each loader's minimum versions.

## Working on the code

Clone the current band, not `master`:

```
git clone -b mc/26.x https://github.com/Wulfic/mcMMO-Singleplayer.git
```

Its `AGENTS.md`, `TODO.md` and the wiki's [Building from Source](../../wiki/Building-from-Source) page describe the
build. `master` is written only by the band's `scripts/master-docs.py`, and is never merged into a band or from one.
