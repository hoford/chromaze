# Chromaze
## Two-player maze race · Prototype plan v0.1

**Run to paint the floor. Steal your rival’s tiles. Be first to own 60% of the maze.**

Two people play on separate phones. Each sees the maze at eye level. A glowing trail around a blind corner is evidence that the other runner just passed through. Do you chase them, repainting their route, or take a shortcut and try to reach the next junction first?

The first prototype should answer one question. Can players use the floor and footsteps to outthink each other without a map?

## 1. A round from start to finish

1. One player hosts a nearby game. The other joins and both tap Ready. Show the one-line rule and each player's color and symbol.
2. Start at opposite ends of a gray maze. Allow looking around during a three-second countdown. Unlock movement and paint both starting tiles at GO.
3. Enter a neutral tile to claim it. Cross a rival tile to steal it immediately. The floor changes underfoot with a short pulse and a soft sound.
4. End the instant either player owns at least 60% of all walkable tiles. After three minutes the higher tile count wins. Equal counts produce a draw.
5. Freeze play and reveal the overhead maze for the first time. Show final counts, winning margin and a rematch button. A rematch swaps starting positions on the same layout.

### Why steal a tile?

With 220 walkable tiles, the target is 132. Orange owns 130, Blue owns 80 and 10 are neutral. Blue can claim two neutral tiles to close the gap by two, or steal two orange tiles to close it by four. Meanwhile Orange needs only two more tiles to end the round. The score bar should make that danger obvious.

## 2. Rules the simulation must enforce

| Decision | First playable version |
|---|---|
| Target | Round 0.60 × walkable tile count up to the next whole tile |
| Ownership | Neutral, orange or blue. Each walkable tile has exactly one state |
| Capture | A runner's center enters a tile. Count every tile crossed, even during a slow frame |
| Revisit | Own tiles keep their color. Revisiting leaves no fresh glow |
| Contest | If both enter the same tile on the same simulation tick, preserve its previous state |
| Contact | Runners pass through each other. Standing still never captures a tile again |
| Timing | Apply both players' changes together, check the target, then check the clock |
| Movement | Both run at 3 tiles per second. Normalize diagonal input and slide along walls |
| Exclusions | No shooting, damage, blocking, power-ups, speed bonuses or live map |

Keep the score as integer counts. The sum of orange, blue and neutral must always equal the number of walkable tiles. Display counts against the target so rounding cannot imply a premature win.

## 3. Build one good maze

Start with a hand-built 21 × 21 grid including solid boundary walls. Aim for roughly 220 walkable cells. Derive the target from the finished layout.

- Use 180° rotational symmetry and opposite spawns with equal access to the first fork.
- Connect an outer loop to a central crossing through four side loops. Provide two ways out of every major area. Keep dead ends to two tiles or fewer.
- Give each region a distinctive landmark visible at eye level, such as arches, fluted pillars, a waterfall or a striped wall. Reserve orange and blue for ownership.
- Put a short route through the center and a longer route with more floor to claim around the perimeter. Let players trade interception opportunities for territory.
- Verify all floor cells are reachable. Walk both starts and check that neither player sees the other at GO.

## 4. What the player sees and hears

Use landscape orientation, a fixed horizon and an initial horizontal field of view of 85°. Keep the bottom third of the view clear enough to read nearby tiles.

| Cue | Player experience |
|---|---|
| Left thumb | Floating stick moves forward, backward and sideways |
| Right thumb | Horizontal drag turns the camera. No vertical aiming or action button |
| Top edge | Orange and blue fill a shared bar from opposite ends. Gray shows unclaimed floor. Mark each side's 60% goal |
| Score | Show each player's count, the target and a central countdown. Pulse the leading score when within five tiles of victory |
| Floor | Orange chevrons and blue dots distinguish ownership without relying on color alone |
| Fresh capture | Bright tile edges fade over five seconds. Base color and symbol persist until stolen |
| Other runner | A simple color-coded figure appears only in direct line of sight |
| Sound | Pan footsteps by bearing and soften them behind walls. Give a steal a different sound from a neutral capture |

Avoid head bob and camera shake. Test with sound muted to check that the game still works in a public place.

## 5. Suggested Android implementation

Keep the game rules in a Kotlin simulation that can run without a display or network. Use a 2D collision grid and a first-person raycaster. Render walls by depth and project floor samples into world coordinates so ownership patterns stay attached to tiles as the player turns. Depth-test the rival against the walls.

Use Remote Compose for the lobby, countdown, score strip and results. Benchmark a corridor with a turning camera and animated floor before deciding how much of the world rendering to put in Remote Compose. Keep the renderer interchangeable.

### Two phones, one match

- Prototype with two local views sharing one simulation. Then connect two Android phones using Bluetooth LE, with one phone acting as host.
- Send the layout, spawn points, rules and match ID before Ready. Both devices confirm the same board and target.
- Start with a 30 Hz host simulation. Send sequenced movement and heading inputs at 15–20 Hz. Predict local motion and smooth remote motion between updates. Measure these rates on devices.
- The host decides collisions, tile changes, remaining time and the result. Send changed tile IDs, owners and capture ticks for the fading glow. Discard stale updates.
- Include a revision number. On a gap, request a snapshot of positions, time, ownership and recent capture times. A 21 × 21 ownership grid alone takes 111 bytes at two bits per cell. Split larger messages to fit the negotiated transport size.
- Pause both players on link loss. Allow ten seconds to reconnect and resync, then cancel the round without awarding a win.

## 6. Build order and acceptance tests

| Stage | Deliverable | Ready when |
|---|---|---|
| 1 | Grid, scoring and scripted runners | Tests cover steals, simultaneous entry, unreachable cells, 131 vs 132 tiles out of 220, timeout and draw |
| 2 | One-phone first-person maze | A player can turn, strafe, read floor markings and retrace a route without clipping through corners |
| 3 | Two local views | A rival disappears behind walls, trails fade correctly and both views agree on the winner |
| 4 | Two phones | Finish ten rounds with identical final counts and results. Force a dropped update and a disconnect to test recovery |
| 5 | Playtest build | Both phones sustain at least 30 fps during a full round. Players can start a rematch without developer help |

## 7. First playtest

Run five pairs through two rounds each, swapping starts. Give only the one-line rule. Save match duration, score history, steals, lead changes, starting side and finish reason. Ask each player when they last changed direction because of something the rival did.

| Observation | First change to test |
|---|---|
| Players run separate circuits and rarely steal | Add links between the outer loop and the center |
| Following directly behind always wins | Give newly painted tiles one second of protection |
| Almost every match ends on time | Try a 55% target on the same maze |
| Players repeatedly get lost | Make landmarks visible from more junctions |
| Players struggle with turns | Tune sensitivity and add an optional 90° turn gesture |

Change one variable per test. Keep the simplest version that produces deliberate route choices and a close finish. If players already anticipate and cut off each other, build a second maze before adding abilities.

## 8. Later experiments

Try one addition at a time. A paint roller claims adjacent reachable tiles for three seconds. A lock protects a short stretch of corridor for five seconds. A fountain slowly spreads paint until the opponent steps on it. Keep all effects visible from floor level and prevent capture through walls.
