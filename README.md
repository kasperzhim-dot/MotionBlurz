# MotionBlurz

Motion blur for Fabric, Minecraft 26.3 and 26.4. Your hand and HUD stay sharp.

## Get the jar
**With GitHub (nothing to install):** make a new repository, upload everything in this folder
(including `.github`), open the Actions tab and wait for `build`. Download `MotionBlurz-26.3` or
`MotionBlurz-26.4` from the finished run and unzip it.

**On your PC:** install Java 25, then in this folder run
`gradlew build -Pmc=26.3` or `gradlew build -Pmc=26.4` (use `./gradlew` on Mac/Linux).
The jar appears in `build/libs`.

## Install
Put the jar in your `mods` folder with Fabric Loader, Fabric API and Mod Menu (plus Mod Menu's own requirements).

## Settings
Mods button > MotionBlurz > the config button. **B** toggles the blur (rebind in Controls).
Presets: Subtle, Smooth, Cinematic, PvP. Saved to `config/motionblurz.json`.
