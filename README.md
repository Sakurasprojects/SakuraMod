# SakuraMod

Client-side Fabric mod for Minecraft **26.3**.

Built against Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Loom 1.19.6, Java 25.

## Install
1. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer for Minecraft 26.3.
2. Download the latest `sakuramod-x.y.z.jar` from the [Releases](../../releases) page.
3. Put it and [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3 into `.minecraft/mods`.

> **Use at your own risk.** Many servers ban hacked clients, and none of these modules hide from anti-cheat.
> Use it in singleplayer, on your own server, or where the rules allow it (e.g. anarchy servers).

## Menu
**Right Shift** opens the click GUI: a top bar with a module search, and one panel per category.
- Left-click a module to toggle it. Right-click it to show its settings.
- Settings: sliders for numbers. For choices, left-click picks the next option and right-click the previous one.
- Drag a panel header to move it. Right-click a header to collapse it. Positions are saved.

Modules without a default key are toggled from the menu, or you can bind keys in Options > Controls > SakuraMod.

## Modules
| Tab | Module | Key | What it does |
|---|---|---|---|
| Combat | KillAura | R | Hits the nearest target in range (3-6) when the cooldown is full. **Crits**: Off / Wait (only hits that will crit) / Jump (auto-jumps, hits on the way down) |
| Combat | TriggerBot | - | Attacks whatever is under your crosshair when the cooldown is full |
| Combat | AutoArmor | - | Equips the best armor from your inventory (never replaces an elytra) |
| Combat | AutoEat | - | Eats the best safe food from the hotbar when hunger drops to the threshold |
| Combat | AutoClicker | K | Hold left mouse to click at 4-20 CPS |
| Combat | AutoTotem | U | Keeps a totem in your offhand |
| Combat | Velocity | - | Anti-knockback: scales hit and explosion knockback (0-100% horizontal/vertical) |
| Render | XRay | X | Shows only ores/valuables. Also turns fullbright on |
| Render | Fullbright | N | Full brightness |
| Render | ESP | J | Outlines through walls: pink = players, red = hostile, green = animals |
| Render | Tracers | , | Lines from your crosshair to players/mobs, through walls |
| Render | ChestESP | . | Boxes around chests, ender chests, shulkers, barrels (optionally hoppers/dispensers) through walls |
| Render | Nametags | - | Name, health and distance above players/mobs through walls |
| Render | BlockSearch | - | Highlights nether/end portals, beds, respawn anchors, anvils, lodestones, conduits, enchanting tables, beacons through walls |
| Render | Skybox | - | Custom sky in the overworld and End. Built-in: Sakura, Night, Sunset, Void. Custom: see below |
| Render | CustomFOV | - | FOV from 10° to 170°, past vanilla's 30-110 limit. Sprint/effect FOV changes still apply |
| Render | Zoom | Z (hold) | Zoom 2-10x while held |
| Render | HUD | - | On by default: client info, FPS/ping, XYZ, speed, module list, armor, totem count |
| Movement | Sprint | - | Always sprint when walking forward. Pauses while KillAura crits are on |
| Movement | Speed | - | Strafe speed, 6-12 m/s, ground or ground+air |
| Movement | ElytraFly | - | Elytra control: hover, W flies where you look, Space/Shift up/down |
| Movement | InventoryMove | - | Walk while menus are open (not while typing) |
| Movement | AutoPilot | - | Locks your heading (snapped to 45°) and holds W/sprint for long straight scans; works with ElytraFly; stops at low HP |
| Movement | Flight | - | Double-tap jump to fly, 1-5x speed |
| Movement | Step | - | Walk up 1-2.5 block steps |
| Movement | NoFall | - | No fall damage (very long falls at full speed can still deal half a heart per tick) |
| World | BaseFinder | H | Scores loaded chunks by shulkers, ender chests, beacons, chests, enchanting tables, furnaces, signs... Hits: chat message + sound, pink box + label + tracer in the world, HUD list, and a log in `config/sakuramod-bases.txt` |
| World | AdvBaseFinder | - | Highlights chunks with 3+ chests near bedrock (overworld floor, Nether floor/roof) that show visible loot nearby: placed shulkers, ender chests, beacons, diamond/netherite/emerald/gold blocks, item frames with items, armor stands with gear, dropped items. Skips dungeons, ancient cities and trial chambers. Servers don't send the contents of unopened chests, so it scores what's visible around them |
| World | NewChunks | - | Colors chunks old (green, someone's been there) or new (red) using liquid flow. Lines of old chunks are player trails. Show old only / both / new only |
| World | SignFinder | - | Reads all signs nearby, posts new ones to chat, shows their text above them, logs to `config/sakuramod-signs.txt` |
| World | PlayerLog | - | Alerts when players enter render distance and where they were last seen when they leave. Logs to `config/sakuramod-players.txt` |
| World | Nuker | - | Breaks blocks around you within reach (radius 2-5, all or ores only, keeps the floor by default). Survival: one at a time with the best tool; creative: several per tick |
| World | AutoDig | - | Digs a straight tunnel the way you faced when enabled. Mode 2 tall (walkable) or 1 tall (feet level). Walks forward, stops at lava/water or holes |
| World | AutoFarm | - | Harvests grown wheat/carrots/potatoes/beetroot/nether wart and replants them from your hotbar |
| World | Scaffold | - | Places blocks under you as you walk |
| World | FastPlace | - | Removes the right-click delay |
| World | AutoTool | - | Switches to the best hotbar tool while mining, then switches back |
| World | AutoRespawn | - | Respawns instantly (not in hardcore) |

### Custom skyboxes
**Easiest:** open the menu, right-click **Skybox**, click **Upload image...** and pick an image (PNG/JPG/BMP/TGA).
It's copied into the skybox folder and shown right away. Supported single images:
- **2:1 panorama** (equirectangular), the most common sky image you'll find online
- **4:3 cross** layout (top / left-front-right-back / bottom)
- **3:2 grid** (front right back / left top bottom)

**Manual:** put images in `.minecraft/config/sakuramod/skyboxes/` and restart. That works for single images like the ones above, or a folder with six square
images `front back left right top bottom` (or `north south west east up down`; front = north).

The Nether has no sky, so the skybox only shows in the overworld and the End.

All modules start off and switch off when you change world or disconnect (except HUD and Skybox, which are cosmetic and remembered).
Settings are saved to `config/sakuramod.properties` when the menu closes.

Key conflicts: vanilla uses X/C for creative hotbar save/load. Rebind if you need those.

## Build
Needs JDK 25 (e.g. [Temurin](https://adoptium.net/)). Then:
```powershell
.\gradlew build
```
The jar ends up in `build/libs/`.
