# NOVA STRIKER

An 8-bit style vertical scrolling shooter written in plain Java — Swing/Java2D for graphics and
`javax.sound` for audio, no external dependencies. Fight through **30 themed sectors**, each ending
in a boss, upgrade your ship between missions, and take down the **Omega Sovereign**.

<p align="center">
  <img src="docs/screenshots/title.png" alt="Title screen" width="480">
</p>

<p align="center">
  <img src="docs/screenshots/sector01.png" alt="Sector 1 - Emerald Vale" width="400">
  <img src="docs/screenshots/boss01-iron-warden.png" alt="Iron Warden boss" width="400">
</p>

## Running

Requires **JDK 17 or newer**.

- **Windows:** double-click `run.bat`
- **Any OS:**
  ```sh
  javac -d out src/novastriker/*.java
  java -cp out novastriker.Main
  ```
- **IntelliJ IDEA:** open the project and run `novastriker.Main`.

## Building self-contained releases

Players don't need Java: the packaging scripts bundle a trimmed Java runtime (about 25 MB zipped)
using `jpackage`, which ships with JDK 17+. `jpackage` can only build for the OS it runs on, so
build each platform on that platform, or let GitHub Actions build all of them.

| Platform | Command | Output in `dist/` |
|---|---|---|
| Windows | `powershell -ExecutionPolicy Bypass -File packaging\build.ps1` | `NovaStriker-<ver>-windows-x64.zip` (unzip, run `NovaStriker.exe`) |
| macOS | `packaging/build.sh` | `NovaStriker-<ver>-macos-<arch>.zip` containing `NovaStriker.app` |
| Linux | `packaging/build.sh` | `NovaStriker-<ver>-linux-x64.tar.gz` (run `NovaStriker/bin/NovaStriker`) |

Every build also writes `NovaStriker-<ver>.jar`, which runs anywhere Java 17+ is installed
(`java -jar NovaStriker-<ver>.jar`).

**Options:** `-Version 1.2.0` / `--version 1.2.0` sets the version. `-Installer` / `--installer` also
builds a native installer: a Windows `-setup.exe` (needs the [WiX Toolset](https://wixtoolset.org)),
a macOS `.dmg`, or a Linux `.deb` (needs `fakeroot`) and `.rpm` (needs `rpmbuild`).

**GitHub Actions:** `.github/workflows/package.yml` builds Windows x64, macOS arm64, macOS x64
and Linux x64 with installers. Run it from the *Actions* tab, or push a tag such as `v1.2.0` to
publish a GitHub Release with every file attached.

**macOS note:** the app isn't code-signed, so Gatekeeper blocks it the first time. Right-click the
app and choose *Open*, or run `xattr -dr com.apple.quarantine NovaStriker.app`. Removing that
warning entirely requires an Apple Developer ID for signing and notarisation.

**Icons** live in `packaging/icons/` (PNG for Linux, ICO for Windows, ICNS for macOS). They are
generated from the in-game ship sprite. To regenerate them, compile the game and run
`java -cp <classes> novastriker.IconExport packaging/icons`.

## Controls

| Key | Action |
|---|---|
| Arrows / WASD | Move |
| Z / Space / J (hold) | Fire |
| X / K / B | Mega bomb: clears enemy bullets and damages everything on screen |
| P | Pause (Esc while paused quits to the title screen) |
| M | Mute |
| Enter | Confirm in menus |

## Gameplay

- **Shield and armor.** The shield recharges after a short delay; armor only comes back from pick-ups.
  You start with 3 ships and earn another every 100,000 points (up to 5).
- **Weapons.** Vulcan fires a wide spread, Laser fires piercing beams. Each has 5 power levels.
  Up to two drones fly alongside you and fire homing missiles.
- **Pick-ups.** Yellow carrier pods always drop something: **P** power, **V/L** weapon,
  **S** shield, **A** armor, **B** bomb, **D** drone. Coins add credits.
- **Bosses.** Every boss has turrets that shield its core. Destroy the turrets to expose the core,
  then survive its attack patterns.
- **Continue.** Progress is saved at the start of every sector. Choose *CONTINUE* on the title
  screen to resume with your score, credits and upgrades.

### Upgrade Bay

Between sectors you spend credits on gun power, a weapon swap, Overdrive (faster fire rate),
shield generator, armor plating, drones, mega bombs and extra ships.

<p align="center">
  <img src="docs/screenshots/shop.png" alt="Upgrade bay" width="480">
</p>

## The 30 sectors

Every sector has its own terrain, palette, weather, enemy colours, music and boss.
Difficulty rises steadily across the campaign.

![All 30 sectors](docs/screenshots/gallery-sectors.png)

| # | Sector | Boss | | # | Sector | Boss |
|---|---|---|---|---|---|---|
| 1 | Emerald Vale | Iron Warden | | 16 | Bone Wastes | Ossuary Beast |
| 2 | Void Station | Hive Mother | | 17 | Gas Giant Skies | Sky Leviathan |
| 3 | Scorched Dunes | Dune Colossus | | 18 | Alien Jungle | Jungle Mantis |
| 4 | Frostbite Tundra | Glacier Titan | | 19 | Orbital Shipyard | Dreadnought X |
| 5 | Magma Flats | Magma Lord | | 20 | Acid Canyon | Acid Scorpion |
| 6 | Neon Metropolis | Neon Overseer | | 21 | Frozen Comet | Comet Heart |
| 7 | Storm Front | Thunderhead | | 22 | Flesh Hive | Broodmind |
| 8 | Coral Depths | Abyss Kraken | | 23 | Ruined Capital | Siege Engine |
| 9 | Fungal Marsh | Spore Queen | | 24 | Solar Corona | Solar Seraph |
| 10 | Asteroid Maelstrom | Rock Breaker | | 25 | Data Stream | Ghost Protocol |
| 11 | Iron Foundry | Forge Golem | | 26 | Quantum Rift | Rift Aberration |
| 12 | Crystal Caverns | Prism Warden | | 27 | Dark Fortress | Obsidian King |
| 13 | Sunset Archipelago | Tide Reaver | | 28 | Black Hole Edge | Event Horizon |
| 14 | Nebula Drift | Nebula Wraith | | 29 | The Gauntlet | Gauntlet Prime |
| 15 | Circuit Core | Mainframe | | 30 | Omega Throne | **Omega Sovereign** |

<p align="center">
  <img src="docs/screenshots/sector04-frostbite-tundra.png" alt="Frostbite Tundra" width="400">
  <img src="docs/screenshots/sector06-neon-metropolis.png" alt="Neon Metropolis" width="400">
  <img src="docs/screenshots/sector08-coral-depths.png" alt="Coral Depths" width="400">
  <img src="docs/screenshots/sector22-flesh-hive.png" alt="Flesh Hive" width="400">
</p>

## Bosses

![All 30 bosses](docs/screenshots/gallery-bosses.png)

<p align="center">
  <img src="docs/screenshots/boss02-hive-mother.png" alt="Hive Mother" width="400">
  <img src="docs/screenshots/boss14-nebula-wraith.png" alt="Nebula Wraith" width="400">
</p>

### The final boss: Omega Sovereign

The sector 30 boss is a hand-built fight in four stages:

1. Six turrets guard the core. They fire spread shots, a bullet rain and spirals.
2. The core awakens. Lasers sweep in from both edges of the screen, followed by curving barrages and walls of bullets.
3. The hull breaches. It fires twin tracking lasers and summons reinforcements.
4. Desperation: a continuous storm of bullets.

Between stages the screen clears and the boss is briefly invulnerable.

<p align="center">
  <img src="docs/screenshots/boss30-omega-stage1.png" alt="Omega Sovereign stage 1" width="400">
  <img src="docs/screenshots/boss30-omega-stage2.png" alt="Omega Sovereign sweeping lasers" width="400">
</p>

<p align="center">
  <img src="docs/screenshots/victory.png" alt="Victory screen" width="480">
</p>

## How it's made

- **Graphics.** Sprites are hand-authored pixel art written as character grids in `Sprites.java`.
  Explosions, asteroids, terrain tiles and boss hulls are generated procedurally using an
  NES-like palette and ordered dithering. The game renders at 320×240 and scales up 3× with
  nearest-neighbour filtering.
- **Sectors.** Sectors 1–2 are scripted by hand. Sectors 3–30 are defined as data in `Theme.java`:
  a background generator with its palette, the weather, an enemy colour scheme, a mix of wave
  patterns, the music, and the boss's shape and colours. Waves are generated from a fixed seed,
  so each sector plays the same way every time.
- **Bosses.** Bosses 3–29 are assembled from 6 hull shapes, 2–6 turrets and a library of 10 attack
  patterns: spirals, rings, aimed streams, fans, telegraphed lasers, rain, walls with gaps,
  curving shots, minions and flowers.
- **Audio.** All sound is synthesised at runtime from square, triangle and noise waves.
  Sectors 1–2, the bosses and the finale have hand-written tracks. Every other sector gets a
  procedurally composed one.

### Save file

Progress and the high score are stored in `~/.novastriker.properties`.
To use a different file, pass `-Dnovastriker.save=<path>`.

### Code map

| File | Purpose |
|---|---|
| `Main`, `GameCanvas` | Window, fixed 60 Hz game loop, scaling |
| `Game` | State machine, world update, collisions, HUD and screens |
| `Player`, `Enemy`, `Bullet`, `PowerUp`, `Fx` | Entities and effects |
| `Boss`, `WardenBoss`, `HiveBoss` | Multi-part bosses for sectors 1–2 |
| `GenericBoss`, `BossArt`, `OmegaBoss` | Parametric bosses (3–29) and the final boss |
| `Level`, `Level1`, `Level2`, `ThemedLevel`, `Theme` | Level scripts, generated waves and theme data |
| `Background`, `Backgrounds`, `Starfield` | Terrain, corridor, city and sky generators, plus weather |
| `Shop`, `Save` | Upgrade bay, checkpoint and high-score persistence |
| `Sprites`, `PixelFont` | Pixel art and the 5×7 bitmap font |
| `Sound` | Synthesiser, music sequencer and composer, mixer |
