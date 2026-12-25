# Super Mario Coin Catch (Android)

A portrait arcade game: touch or drag left/right to move the hero and collect randomly falling coins.

- Each coin: +1 point
- Every 10 coins: next level
- Each level increases coin fall speed and spawn frequency
- EXIT button and Android Back close the game

## Build
GitHub Actions builds a release APK using Java 17 and Android Gradle Plugin 8.7.3.
APK: `app/build/outputs/apk/release/app-release.apk`

The workflow uploads a 7-day Actions artifact and publishes version `v1.0.0` to GitHub Releases.


## Finger Rush — Skate & Smash

A browser-playable, mobile-friendly arcade prototype inspired by the supplied gameplay reference. It includes a perspective skate track, first-person hand/skateboard styling, collectible rings and tokens, barriers, ramps, combo scoring, FEVER bursts, multiple color themes, and keyboard/touch controls.

Open the game: [finger-rush/index.html](finger-rush/index.html)

To publish it with GitHub Pages, set the Pages source to the `main` branch and the `/ (root)` folder, or move/copy this HTML to the repository root.
