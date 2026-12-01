# ArrowClickFX — 1.21.11 Fabric

Beautiful high-performance click visualizer with multi-point automation.

Smooth arrows, glow, ripples, multiple presets, smart targeting and deep configuration.

## Features

- **Click Visualizer**: Real mouse click detection → beautiful animated arrows with glow + ripple
- **Presets**: Chaotic / Clean / Neon / Rainbow / Minimal / Cyber
- **Action Points**: Place points that can automatically attack, break or place blocks
- **Smart Targeting**: Prioritizes hostile mobs
- **Object Pooling**: High performance even with hundreds of arrows
- **Low-FPS mode**: Automatically reduces particles when FPS drops
- **Rich Config**: Cloth Config + Mod Menu integration
- **Keybinds**:
  - `Right Shift` — Toggle mod
  - `Right Ctrl` — Clear everything
  - `Right Alt` — Next preset
  - `Insert` — Add Action Point at crosshair
  - `Delete` — Toggle automation

## Build (GitHub Actions recommended)

1. Create a new repository on GitHub
2. Upload all files from this project
3. Go to **Actions** tab → run **Build ArrowClickFX**
4. Download the artifact `ArrowClickFX-1.21.11` (contains the .jar)

### Local build (requires JDK 21 + Gradle 9.2+)

```bash
gradle wrapper --gradle-version 9.2.0
./gradlew build
```

The mod jar will be in `build/libs/`.

## Requirements

- Minecraft 1.21.11
- Fabric Loader ≥ 0.18.2
- Fabric API
- Cloth Config (required)
- Mod Menu (optional, recommended)

## Safety / Disclaimer

Automation features are intended for **singleplayer** only.  
Using automation on multiplayer servers may violate rules and can result in bans.  
The mod has a built-in "Only in Singleplayer" option (enabled by default).

## What can be added next

- Persistent Action Points (save/load across sessions)
- Auto-crafting / auto-smelting at points
- Particle trails that follow the cursor
- Sound effects for clicks
- World-space markers for Action Points (3D)
- Profiles / multiple config presets
- Support for attack cooldown visualization
- Integration with REI / EMI for smarter crafting

## License

MIT
