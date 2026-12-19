# Bluetooth performance on two phones

Six consecutive three-minute matches with Auto resolution, chrome walls and sound enabled. The Beam Pro hosted. Both players used scripted touch input to move, turn, steal tiles and cross paths. Starts swapped each round. Both phones were already warm when the run began.

| Device | Observed game buffer | Average displayed FPS | First → last round | Longest interval | Battery start → finish | Peak CPU / GPU readings |
| --- | --- | ---: | --- | ---: | --- | --- |
| Beam Pro (X4000) | 2400 × 1080 | 59.79 | 59.78 → 59.79 | 33.45 ms | 30.6 → 31.0 °C | 43.1 / 46.3 °C |
| Pixel XL | 1440 × 810 | 59.79 | 59.77 → 59.77 | 33.50 ms | 40.5 → 41.0 °C | 67.8 / 59.2 °C |

The Beam had 75 frame intervals longer than 25 ms and the Pixel had 45. Both were close to their display refresh rates with occasional missed refreshes. Peak Android thermal status was none on the Beam and light on the Pixel. There was no sustained downward trend in FPS. There were no resolution changes in 203 Beam and 202 Pixel buffer samples. This run did not reach severe thermal pressure.

## Method and limits

- We used the 0.2.0 debug build on physical phones connected by Bluetooth Classic. The run preceded final Back navigation and permission handling fixes. The renderer, Auto controller, maze rules and assets were unchanged.
- Android SurfaceFlinger latency samples for the Filament SurfaceView were collected in overlapping batches. The report deduplicates presentation timestamps and divides the number of intervals by elapsed time. It excludes the countdown and round transitions. Each round contributes about 177 seconds. No gaps were detected between batches.
- Buffer dimensions and the highest reported CPU and GPU sensor values were sampled approximately every five to six seconds. Battery temperatures came from Android battery service. Reported temperatures are device-specific and are not directly comparable between phones.
- The controller measures submitted frames. The table measures displayed frames. A slow display interval does not necessarily cause a resolution change.

[Round-by-round FPS and frame intervals](measurements/Chromaze-release.csv) · [Temperature and resolution samples](measurements/Chromaze-release-sensors.csv)

## Separate Auto recovery check

A temporary debug build withheld every other frame submission between simulation seconds 11 and 14 in a Bluetooth match. Neither the distributed source nor either packaged APK includes this test modification. We sampled Android buffer dimensions every two seconds from the Ready tap, including the countdown.

| Device | Start | First lower sample | First restored sample |
| --- | --- | --- | --- |
| Beam Pro | 2400 × 1080 | 2160 × 972 at 20 s | 2400 × 1080 at 90 s |
| Pixel XL | 1440 × 810 | 1280 × 720 at 18 s | 1440 × 810 at 90 s |

Both phones dropped one preset and returned to the initial width after roughly 70 seconds. This checks the control loop and cooldown under a forced submission slowdown. It does not establish performance under severe thermal throttling. The normal app was restored on both phones.

[Buffer samples from the controlled test](measurements/Chromaze-recovery.csv)
