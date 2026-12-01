# ArrowClickFX 1.3 — Fabric 1.21.11

High-performance click visualizer + Action Points automation.

## Requirements
- Fabric Loader ≥ 0.18.2
- **Fabric API** ≥ 0.140.0+1.21.11
- Cloth Config (optional, for Mod Menu)
- Java 21

## Keybinds
| Key | Action |
|-----|--------|
| Right Shift | Open custom ClickGUI |
| Right Ctrl | Clear all FX & points |
| Right Alt | Next preset |
| Insert | Add Action Point |
| Delete | Toggle automation |
| F8 | Cinematic / Zen mode |

## Features in 1.3
- Custom ClickGUI (no external UI libs)
- Combo system + Overdrive visuals
- Ghost echo + improved trail
- 3D world markers for Action Points
- Cinematic mode (F8)
- Object pooling + low-FPS protection
- Safety: automation blocked on multiplayer by default

## Build
```bash
./gradlew build
```
Jar → `build/libs/`

Or use GitHub Actions workflow included.
