<p align="center"><img src="docs/chromaze.svg" width="112" alt="Chromaze launcher icon"></p>

# Chromaze

**A first-person race to paint 60% of a chrome maze.** Run over a tile to claim it. Run over your rival’s tile to steal it. A steal adds one to your score and takes one from theirs.

Play solo against a route-finding bot or head to head on two Android phones over Bluetooth Classic. One maze, 220 tiles, three minutes. No account or internet connection needed to play.

![A blue runner and its trail reflected in chrome walls, seen by the orange player](docs/corridor.png)

[Watch the 30-second trailer](docs/trailer.mp4) · [How to play](#how-to-play) · [Bluetooth](#two-phones) · [Graphics](#graphics) · [Build](#build-and-install) · [Architecture](#software-architecture) · [Device tests](docs/performance.md)

## How to play

Open the game in landscape and tap **Solo run**. You play orange. Use the three-second countdown to face your first corridor.

| Action | Gesture |
| --- | --- |
| Run forward | Touch the left half and slide up. The stick starts where you touch. |
| Strafe or reverse | Slide sideways or down from the same point. Lift to stop. |
| Turn | Drag horizontally on the right. Lift and drag again for a sharper turn. |
| Curve around a corner | Keep moving with your left thumb while turning with your right. |
| Toggle cues | Tap **Sound** or **Muted** at the top right. |

**Win immediately by owning 132 tiles at once.** If time runs out, the higher score wins. Equal scores draw. The numbers at the top show current ownership, so they can fall as well as rise.

- **Read the floor.** Orange tiles carry chevrons and blue tiles carry four dots. The bottom symbol shows who owns the tile underfoot. Fresh claims glow for five seconds. Crossing your own trail leaves its age unchanged.
- **Listen for a steal.** Pickups and steals have different chimes. Rival footsteps pan left and right and soften behind walls.
- **Cross paths freely.** Runners pass through one another. If both enter the same tile on the same simulation step, its ownership stays unchanged.
- **Try a loop.** Turn off your own trail at the first junction. If you see a fresh rival trail, follow it for a few steals, then branch off before they double back.

The overhead map appears at the finish. **Rematch** swaps the starting corners. **Lobby** ends the session.

## Two phones

1. Install the same build on both phones. Pair them once in Android’s Bluetooth settings.
2. On the orange phone tap **Host**. On the blue phone tap **Join**, then select the host’s Bluetooth name. Allow **Nearby devices** if Android asks.
3. Both players tap **Ready**. Keep Chromaze in the foreground for the match.
4. To play again on the same connection, tap **Rematch** on both screens.

If the host is missing, check that the phones are paired, Bluetooth is on and Chromaze has permission on both. The picker lists paired devices. It does not scan. If **Reconnecting** appears, keep both screens open. The game allows about ten seconds to recover before cancelling the round. **Exit** leaves the session.

## Graphics

Open **Settings** in the lobby. Tap a resolution to preview and save it on this phone, then tap **Done**. Different resolutions work together in one match. The HUD stays at window resolution and the chrome shader stays enabled.

| Mode | Behavior |
| --- | --- |
| **Auto** | Targets 60 FPS. Starts at 2400 pixels wide on Beam Pro, 1440 on Pixel XL and 1280 elsewhere, capped by the window. |
| **Fixed** | Keeps the selected width and preserves the window aspect ratio. Try 1280 for a cooler, lighter workload. |
| **Native** | Uses the full game window. This can be expensive on high-density screens. |

Auto measures successful Filament submissions in five-second windows during play. Below 58 FPS it steps down one preset. Three windows at 59.4 FPS or higher allow a step up. After a drop it waits one minute before counting recovery windows. The Pixel XL has a 1440-wide Auto ceiling. Manual mode overrides that ceiling. Auto remembers the mode and starts fresh on relaunch.

## Build and install

Use Android 8.0 or later (API 26+). For development, install Android SDK Platform 36, platform-tools and a JDK compatible with Android Gradle Plugin 9.2.1. The project uses the Gradle 9.4.1 wrapper and Filament 1.56.0. All generated assets are included.

Open the root folder in Android Studio, or set `JAVA_HOME` and `ANDROID_HOME` and run the following commands from the project root. On Windows use `gradlew.bat` and a Bash shell for the checks.

```sh
./gradlew assembleDebug
./check.sh
adb devices
adb -s SERIAL install -r build/outputs/apk/debug/Chromaze-debug.apk
```

Replace `SERIAL` with the device ID. To install on a second phone repeat the last command with its ID. A debug APK is signed with the local debug key. Android requires the same signing key for in-place updates.

For distribution see the [release checklist](docs/release.md). The repository does not contain signing credentials.

## Software architecture

The Android app is a single Java module. [Main](src/main/java/game/chromaze/Main.java) coordinates the game on Android’s frame callback. Network I/O and sound playback run separately. The simulation advances in fixed steps, independent of display resolution.

```mermaid
flowchart LR
  Touch[Touch controls] --> Main
  Bot[Solo bot] --> Maze
  Main -->|local input| Maze[Host simulation · 30 Hz]
  Guest[Guest controls] -->|RFCOMM| Link
  Link -->|remote input| Maze
  Maze -->|full snapshots| Link
  Link -->|state| Peer[Guest view]
  Maze --> View[Host view]
  View --> Scene[Filament scene + Canvas HUD]
  Peer --> Scene
```

| Component | Responsibility |
| --- | --- |
| [Maze.java](src/main/java/game/chromaze/Maze.java) | Android-independent rules, 21 × 21 collision grid, simultaneous claims and a breadth-first search bot. Each movement step is at most 0.1 tile. |
| [Main.java](src/main/java/game/chromaze/Main.java) | Lifecycle, fixed-step accumulator, round state, guest camera prediction and correction, and local match history. |
| [Link.java](src/main/java/game/chromaze/Link.java) | Bluetooth Classic RFCOMM worker. Peers compare protocol, rules, spawns and map before exchanging sequenced packets. |
| [World.java](src/main/java/game/chromaze/World.java) | Filament engine, camera, lighting, GLB models, material instances and tile texture updates. |
| [Resolution.java](src/main/java/game/chromaze/Resolution.java) | Per-phone preference, frame sampling, cooldown and SurfaceView buffer sizing. |
| [Hud.java](src/main/java/game/chromaze/Hud.java) | Canvas menus, two-thumb controls, score, timer and end map. |
| [Sound.java](src/main/java/game/chromaze/Sound.java) | Plays short SoundPool cues on a worker thread. Drops queued sounds older than 120 ms so stale footsteps do not play late. |

### Synchronization

The host decides tile ownership, time and the result. The guest sends movement and facing up to 20 times per second. In reply, the host sends both runners and a complete state snapshot. Each walkable tile uses two bits for its owner and fourteen for its capture tick. The guest reconstructs scores from the grid. A newer snapshot can replace a missed update without replaying a chain of changes. The guest predicts local camera motion for responsiveness.

Solo games and the Bluetooth host append score changes and round summaries to app-private `matches.csv`. Inspect a debug build with `adb -s SERIAL shell run-as game.chromaze cat files/matches.csv`. The app does not request internet access.

### Chrome and trails

[The floor shader](floor.mat) reads the tile owner and capture time from a 21 × 21 texture. [The wall shader](chrome.mat) reflects the eye ray across the wall and follows it through that same grid, up to eight tiles or ten cell crossings. Floor hits reproduce live marks and glow. Secondary walls and lighting are approximated. Mirrors do not recursively render the maze.

The visible runner is a 3D mesh. Its mirror image uses 16 views baked from that mesh by [reflections.py](reflections.py), selected from the live position and facing. You may see small changes in silhouette during turns. The reflection is hidden when direct sight is blocked so mirrors cannot reveal a runner around a corner.

### Regenerating assets

Only needed after changing the map, models, shaders or sounds. Use Python 3 with NumPy and Pillow, Node.js 18+, [ptexture](https://github.com/hoford/ptexture/tree/542db71a16a28506bd130d5c57fb344faf707370) and Filament 1.56.0’s `matc`.

```sh
./assets.sh /path/to/ptexture /path/to/matc
python3 sounds.py
./check.sh
./gradlew assembleDebug
```

[geometry.py](geometry.py) reads the grid directly from Maze.java. Regenerate the geometry whenever the grid changes so the collision map and rendered walls stay aligned.
