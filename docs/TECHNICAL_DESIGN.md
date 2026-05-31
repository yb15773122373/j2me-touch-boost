# Technical Design

## Direction

The project is J2ME-first. Android is only the adaptation and packaging target.

This means the core should understand J2ME concepts such as:

- MIDlet package metadata
- numeric keypad and soft keys
- game actions
- Canvas input
- per-game control profiles

Android should provide:

- touch input
- fullscreen rendering surface
- storage access
- installation UI
- lifecycle callbacks
- APK packaging when building single-game wrappers

## Modules

### `j2me-core`

Pure Java module. It should stay free of Android APIs.

Current responsibilities:

- `J2meKey`: semantic J2ME buttons
- `J2meKeyMapper`: maps semantic keys to J2ME runtime key codes
- `TouchAdaptationEngine`: converts touch actions into J2ME key events
- `TouchGestureEngine`: converts direct screen gestures into J2ME key events
- `GameTouchProfile`: describes touch behavior for the game screen area
- `ControlLayout` and `ControlButton`: describe virtual control layouts
- `J2mePackage`: describes an installed J2ME game
- `J2mePlatformAdapter`: boundary for install, launch, pause, resume and stop

Future responsibilities:

- parse JAD metadata
- inspect JAR manifest
- build stable game IDs from hashes
- store control profiles
- store game-type gesture presets
- expose runtime-neutral frame and input contracts

### `app`

Android module. It should adapt platform events into `j2me-core`.

Current responsibilities:

- fullscreen activity
- draw placeholder game surface
- draw virtual controls
- forward Android touch events into `TouchAdaptationEngine`

Future responsibilities:

- Android file picker
- imported game storage
- runtime rendering surface
- profile editor
- APK wrapper creation flow

## Runtime integration

The key boundary is `J2meRuntimeBridge`.

Android should not directly know how a MIDlet handles input. It should send mapped key codes into the runtime bridge.

A real runtime bridge should:

1. load a JAR or JAD package
2. start the selected MIDlet
3. expose frame rendering to Android
4. receive key down and key up events
5. map Android pause and resume to MIDlet lifecycle events

## Android adaptation modes

### Container mode

One Android app contains many J2ME games.

The user imports `.jar` / `.jad`, and the app stores them in its private library.

### Wrapper mode

One J2ME game becomes one Android APK.

The build system injects the selected J2ME package into an Android template, generates metadata, signs the APK, and installs it.

Wrapper mode is closer to "适配安装". It can still share the same runtime and touch profile engine as container mode.

## Recommended next implementation

1. Add a `JadParser` in `j2me-core`.
2. Add a `JarManifestReader` in `j2me-core`.
3. Add an Android import screen in `app`.
4. Store imported games under Android app-private storage.
5. Add a wrapper-template plan for generating one APK per J2ME game.
