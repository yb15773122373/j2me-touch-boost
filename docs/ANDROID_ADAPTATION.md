# Android Adaptation Plan

## What "based on J2ME" means here

The J2ME side remains the source of truth:

- game package is still `.jar` / `.jad`
- input is still J2ME keypad and soft-key input
- lifecycle should follow MIDlet start, pause and destroy
- screen output comes from the J2ME runtime

Android only adapts the phone environment around it.

## Touch adaptation

Android touch events should not be limited to visible buttons. The main goal is to make old games feel natural on modern touch screens.

The first adaptation modes are:

- direct screen tap -> fire, confirm, or nearby movement
- screen edge tap -> left or right movement
- swipe up/down/left/right -> J2ME direction keys
- long press -> hold one J2ME key
- double tap -> secondary action
- optional fallback buttons -> only for games that need exact keypad input

The mapping lives in `j2me-core`, so it can be reused by both container mode and APK wrapper mode.

## Game-specific adaptation

Different old games need different touch behavior.

Examples:

- action platformer: swipe up to jump, hold left/right side to run
- RPG: tap center to confirm, swipe to move, corner tap for menu
- racing: hold left/right side to steer, tap lower area to brake
- fighting: swipe gestures or tap zones mapped to number-key combos
- shooting: tap to fire, drag on screen to steer aim if the runtime supports pointer events

So the project should save a touch profile per game instead of forcing one global control layout.

## Install adaptation

There are two useful install flows.

### Flow A: install into container

1. User selects `.jar` / `.jad`.
2. App copies files into private storage.
3. Core reads metadata.
4. App adds the game to the library.
5. User launches the game from the container.

### Flow B: generate Android APK

1. User selects one `.jar` / `.jad`.
2. Tool creates an Android wrapper project from a template.
3. Tool embeds the J2ME game file into assets.
4. Tool writes app name, icon and package ID.
5. Tool builds and signs an APK.
6. User installs the generated APK on Android.

Flow B is the right direction if you want every adapted J2ME game to appear as its own Android app.

## Runtime requirement

The missing piece is a real J2ME runtime. The current code has the bridge where it will plug in, but not the full runtime itself.

A practical runtime needs:

- CLDC/MIDP class compatibility
- MIDlet lifecycle
- Canvas and Graphics implementation
- sound support
- RMS storage
- network stubs or permissions
- class loading from JAR

Building this from zero is large. A better plan is to adapt an existing J2ME runtime/emulator and put this project's touch/profile/install layer around it.
