# Chromaze

A first-person maze race for Android 8+. Paint or steal 132 of 220 tiles. After three minutes, the higher count wins and equal counts draw.

## Play

* Tap **Solo run** to race a route-finding bot. For two players, pair the phones in Android Bluetooth settings. Choose **Host** on one and **Join** on the other, select the host and tap **Ready** on both. Allow Nearby Devices if prompted.
* Hold the left side and move your thumb away from the touch point to run or strafe. Drag horizontally on the right to turn. You can look around during the three-second countdown.
* Orange uses chevrons and blue uses dots. The mark at the bottom shows the tile underfoot. Bright edges indicate a recent claim. Re-entering your own tile doesn't refresh its trail. Listen for the rival's footsteps and the different capture and steal sounds.
* Either runner can pass through the other. A same-tick contest leaves the previous tile owner intact.
* The overhead map appears only at the finish. Both players tap **Rematch** to exchange starts. Exit leaves the session. On a transport interruption, stay on the game screen to reconnect within ten seconds.
* The host and solo build append match metadata and score changes to the app-private matches.csv. For this debug build use `adb shell run-as game.chromaze cat files/matches.csv`.

## Build

Open the root Android project in Android Studio, or set JAVA_HOME to a compatible JDK (Android Studio's JBR) and ANDROID_HOME to the SDK and run `./gradlew assembleDebug`. SDK 36, Java, Android Gradle Plugin 9.2.1, Filament 1.56.0. Run `./check.sh` for simulation and state-transfer assertions.

Generated assets are included. To regenerate, run `./assets.sh /path/to/ptexture /path/to/matc` with Node 18+, Python 3, hoford/ptexture at 542db71a16a28506bd130d5c57fb344faf707370 and Google's Filament 1.56.0 matc. Use `python3 sounds.py` for procedural sound cues. Regenerate geometry after editing the grid.

## Architecture

Maze.java has no Android dependency. A 30 Hz fixed step performs simultaneous scoring and collision checks. All movement steps are at most one tenth of a tile. The maze is rotationally symmetric and has no dead ends. The CPU searches the grid for nearby unowned tiles and slows at turns. World.java uses Filament with generated glTF geometry, a studio reflection cubemap and a custom floor shader. The shader uses a small ownership and timestamp texture for persistent patterns and five-second fades. A native Canvas overlay handles multitouch, HUD, lobby and results.

Link.java uses reliable Bluetooth Classic RFCOMM, with a versioned layout and rules handshake and a session ID. The guest requests updates at up to 20 Hz. Each sequenced host frame carries a complete snapshot, including packed tile ownership and capture ticks. Scores are reconstructed from that grid. The guest only predicts the camera, never the result. This implementation uses the same stack as Slipstream Eight instead of BLE, Remote Compose and a software raycaster. There is no internet service or account system.

## Polished walls

The mirror material reflects the current viewing ray off each axis-aligned panel and walks the occupancy grid in the tile-state texture. A reflected floor hit samples the current owner, mark and glow age. The shader approximates secondary wall, ceiling and light-strip hits and stops at eight tiles or ten cell boundaries. There is no recursive scene capture.

The opponent uses 16 depth-rasterized views generated from the same mesh and team colours as the direct model. Its reflection is positioned from the live runner coordinates, oriented to the reflected eye and suppressed when the direct sight line is blocked. This keeps the original no-scouting-through-walls rule. Reflected silhouettes can change in small steps during a turn.

The opaque maze draws before the mirrors, and the 3D surface follows the local resolution setting. The HUD remains at native resolution. Install NumPy and Pillow for geometry.py and reflections.py. The assets.sh command above compiles both floor.mat and chrome.mat and regenerates the two robot atlases.

## Display settings

Open Settings in the lobby, including while connected. Tap a preset to preview and save it on this phone, then tap Done. Native uses the game window size. Fixed widths preserve the window aspect ratio and never upscale beyond the window. The HUD always runs at window resolution. Resolution has no effect on the other player, maze rules, or mirror shader.

Auto starts at 2400 pixels wide on Beam Pro (X4000), 1440 on Pixel XL and 1280 elsewhere. It checks successful Filament frame submissions over five seconds during active play. This is a local performance estimate, distinct from presented FPS measured in device tests. Below 58 FPS it steps down one preset, to a minimum of 960 or the window width if smaller. After three windows at 59.4 FPS or better it can step up, with a one-minute wait before counting fast windows after a drop. Pixel XL stops at 1440 in Auto. Manual choices override these limits. Auto saves the mode and recalibrates when the app starts.
