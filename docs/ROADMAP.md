# Roadmap

## 0.1 J2ME-first touch adaptation

- Keep J2ME key and MIDlet concepts in `j2me-core`
- Convert Android touches into J2ME key events
- Support direct touch on the game screen
- Keep virtual buttons only as fallback controls

## 0.2 Gesture profiles

- Tap center -> fire or confirm
- Tap left/right screen area -> move left/right
- Swipe up/down/left/right -> J2ME direction keys
- Long press -> hold a mapped key
- Double tap -> second action key

## 0.3 Game-type presets

- Platform game preset: swipe jump, hold side to run
- RPG preset: tap to confirm, edge tap to move, soft-key menu gesture
- Fighting preset: gesture combos mapped to number keys
- Racing preset: left/right screen steering, tap brake/boost
- Shooter preset: drag aim area plus fire gesture

## 0.4 Game import

- Pick `.jar` and `.jad` files from storage
- Copy selected game into app-private storage
- Read manifest metadata such as MIDlet name and vendor
- Show a game library

## 0.5 Runtime integration

- Add or adapt a real J2ME runtime
- Load MIDlet classes from imported JAR
- Route runtime frame output into Android
- Route touch-adapted key events into the MIDlet canvas

## 0.6 Android installation adaptation

- Container mode: install many J2ME games inside one Android app
- Wrapper mode: package one J2ME game as one Android APK
- Generate app name, icon, package ID and signing output for wrapper APKs
