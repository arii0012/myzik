# ArrowClickFX

Advanced click visualizer + multi-point automation for **Minecraft 1.21.11** (Fabric).

## Features

### Visual
- Arrow cursors appear on clicks (style similar to popular videos)
- Presets: **Chaotic**, Clean, Neon, Rainbow, Minimal
- Configurable size, lifetime, max arrows, rotation, opacity

### Automation
- Create multiple **Action Points** with the Insert key
- Points can attack, break or place blocks in a configurable range
- Adjustable delay, max points, singleplayer-only protection
- Visual feedback when actions trigger

### Controls
| Key              | Action                        |
|------------------|-------------------------------|
| Right Shift      | Toggle mod                    |
| Right Ctrl       | Clear all arrows & points     |
| Right Alt        | Next visual preset            |
| Insert           | Add Action Point at crosshair |

## Requirements
- Minecraft **1.21.11**
- Fabric Loader
- Fabric API
- Cloth Config
- Mod Menu (recommended for in-game config)

## How to build

### On GitHub (recommended)
1. Create a new repository on GitHub
2. Upload **all files** from this folder
3. Go to the **Actions** tab
4. The workflow will automatically build the mod
5. Download the `.jar` from the Artifacts section of the successful run

### Locally
```bash
# If you don't have the Gradle Wrapper yet:
gradle wrapper --gradle-version 8.12

# Then build:
./gradlew build
```
The finished mod will be in `build/libs/`.

> **Note:** Exact dependency versions (Yarn mappings, Fabric API) for 1.21.11 may need updating.  
> Check the latest versions at https://fabricmc.net/develop and update `gradle.properties` if the build fails.

## Configuration
- In-game: Mod Menu → ArrowClickFX → Config
- Or edit the file: `.minecraft/config/arrowclickfx.json`

## Disclaimer
Automation features are intended mainly for **singleplayer**.  
Using them on multiplayer servers can violate rules and lead to bans. Use at your own risk.
