# Spawner ESP — Fabric 1.21

Adds a **tracer + ESP box overlay** for any spawner that was placed by a player (not naturally generated). No OP required.

## Features

| Feature | Detail |
|---|---|
| **ESP Boxes** | Orange-red outline + semi-transparent fill drawn around player-placed spawners, visible through walls |
| **Tracers** | Cyan lines drawn from your crosshair to every player-placed spawner in loaded chunks |
| **Toggle** | Press **G** to turn the overlay on/off (shown in action bar above hotbar) |
| **Rebindable** | Change the key in Options → Controls → *Spawner ESP* |
| **No OP needed** | Pure client-side rendering; works in multiplayer without any server permissions |

## How it works

- When **any player** places a spawner, the mod tags its block entity data with `PlayerPlaced: true` and `PlacedBy: <name>`
- Natural dungeon/fortress/mineshaft spawners are never tagged
- The tag is stored in the world save and synced to clients automatically by Minecraft's chunk system
- The ESP renderer scans loaded chunk block entities every frame and draws boxes + tracers for tagged ones

## Installation

1. Install [Fabric Loader 0.15.11+](https://fabricmc.net/use/) for Minecraft 1.21
2. Install [Fabric API 0.100.4+](https://modrinth.com/mod/fabric-api) for 1.21
3. Drop `spawner-esp-1.0.0.jar` into your `.minecraft/mods/` folder
4. Launch the game

**Multiplayer:** Install on your client only. The server also needs the mod installed to tag newly placed spawners. Spawners placed before installing the mod won't be tagged (they have no history).

## Building from source

Requires Java 21 and Git.

```bash
git clone <this repo>
cd spawner-esp
./gradlew build
# Output: build/libs/spawner-esp-1.0.0.jar
```

## Controls

| Key | Action |
|---|---|
| `G` | Toggle ESP + tracer overlay on/off |

Change it under **Options → Controls → Spawner ESP**.
