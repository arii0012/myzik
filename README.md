# ArrowClickFX

High-quality click visualizer + multi-point automation for **Minecraft 1.21.11** (Fabric).

Significantly improved in visuals, performance, interface and capabilities.

## Features

### Visual
- Smooth animated arrows with glow and click ripples
- 6 presets: **Chaotic**, Clean, Neon, Rainbow, Minimal, Cyber
- Multiple arrow styles (Simple / Classic / Bold)
- Object pooling + automatic low-FPS reduction
- Fully configurable size, lifetime, opacity, glow strength

### Automation
- Create multiple **Action Points** (Insert)
- Smart targeting (prefers hostile mobs)
- Attack / Break / Place with range & delay control
- Point lifetime, max points limit
- Singleplayer protection by default

### Convenience
- Clean in-game config (Mod Menu + Cloth Config)
- HUD status line
- Useful keybinds with chat feedback
- Hotkeys for almost everything

### Controls
| Key              | Action                        |
|------------------|-------------------------------|
| Right Shift      | Toggle mod                    |
| Right Ctrl       | Clear all arrows & points     |
| Right Alt        | Next visual preset            |
| Insert           | Add Action Point              |
| Delete           | Toggle Automation             |

## Requirements
- Minecraft **1.21.11**
- Fabric Loader
- Fabric API
- Cloth Config
- Mod Menu (recommended)

## Building

### On GitHub (easiest)
1. Create a new repository
2. Upload all files from this folder
3. Go to the **Actions** tab
4. Download the built `.jar` from Artifacts

### Locally
```bash
# Generate wrapper if needed
gradle wrapper --gradle-version 8.12

./gradlew build
```
Output: `build/libs/`

> If build fails because of dependency versions, check the latest numbers for 1.21.11 on https://fabricmc.net/develop and update `gradle.properties`.

## Configuration
- In-game: Mod Menu → ArrowClickFX
- File: `.minecraft/config/arrowclickfx.json`

## Disclaimer
Automation is intended primarily for **singleplayer**.  
Using it on multiplayer servers may violate rules and result in a ban. Use responsibly.
