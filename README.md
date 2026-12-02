# ArrowClickFX 1.4 — Swarm AI

Fabric 1.21.11 · Java 21 · Client-side

## Requirements
- Fabric Loader ≥ 0.18.2
- **Fabric API** ≥ 0.140.0+1.21.11
- Cloth Config (optional)
- Java 21

## Keybinds
| Key | Action |
|-----|--------|
| Right Shift | Custom ClickGUI |
| Right Ctrl | Clear all |
| Right Alt | Next preset |
| Insert | Add Action Point |
| Delete | Toggle automation |
| F8 | Cinematic mode |
| F9 | Toggle Swarm |
| F10 | Swarm Remote Work / Recall |

## Swarm AI (new in 1.4)
- 5 behaviors: Curious / Loyal / Lazy / Hyperactive / Tactical
- Aggression levels: Passive → PvP Hunter
- Difficulty: Arcade / Stamina / Hardcore (hunger)
- Remote expedition + auto-recall
- Kill FX + Death memorial halo
- HUD bars for stamina / hunger

## Quality-of-life updates

- Help tab with keyboard and mouse controls.
- Periodic autosave for settings and action points (30 seconds by default).
- Autosave when leaving a world.
- Autosave interval can be adjusted from 10 to 300 seconds in the Visual tab.

## Build
```bash
./gradlew build
```
Or push to GitHub — Actions workflow included.
