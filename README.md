# TermKeys

A fast, zero-bloat, Termux-friendly Android keyboard (IME) built purely with the Android SDK in Java—compilable directly on-device inside Termux.

## Features

- **Terminal-first input**: Zero autocorrect or composing text interference. Commits raw characters directly and dispatches hardware `KeyEvent`s (`CTRL`, `ALT`, `SHIFT`, `ESC`, `TAB`, arrows, `HOME`, `END`, `PGUP`, `PGDN`, `INS`, `DEL`, `F1`–`F12`) for Termux, Vim/Neovim, tmux, bash/zsh, and SSH.
- **Customizable Top Utility Strip** (avoids duplicating Termux's built-in `ESC`/`TAB`/`CTRL`/`ALT`/arrow bar):
  - **Shell & Code (default)**: `~ _ $ " ( [ { 📋 FN` (swipe up for `` ` = # ' ) ] } ^C ⚡ ``).
  - **Quick Actions**: `^C ^D ^L ^R ^A ~/ && 📋 FN` (swipe up for `^\ ^Z ^U ^W ^E ../ || 🌐 ⚡`).
  - **Classic Terminal**: `ESC TAB CTRL ALT ← ↓ ↑ → FN` (if you hide Termux's extra-keys bar).
- **Multi-touch & Gestures**:
  - **Hold-to-chord**: Hold `CTRL`, `ALT`, or `SHIFT` with one thumb while tapping any key with the other.
  - **Sticky & Lock modifiers**: Single-tap for one-shot sticky, double-tap (or long-press `SHIFT`) to lock.
  - **Swipe-up (or long-press)** any key for its top-right secondary symbol or shell digram.
  - **Spacebar cursor trackpad**: Slide left/right on the spacebar to move the cursor.
  - **Backspace swipe-left**: Sends `Ctrl+W` (delete previous word) in terminals; swipe up for `DEL`.
  - **Direct shell punctuation**: `/`, `-`, `.`, `|` right next to the spacebar.
- **3 Layers + Editable Quick Macro Bar**:
  - `ABC`: QWERTY + optional number row + swipe-up programming symbols.
  - `SYM`: Full brackets, quotes, operators, and shell digrams (`&&`, `||`, `~/`, `../`, `>>`, `2>&1`, `->`, `=>`).
  - `FN`: `F1`–`F12`, full navigation keys, 1-tap `^C ^D ^Z ^L ^R ^A ^E ^W ^B ^U`, `A-b`, `A-f`, `PASTE`, and keyboard switcher (`🌐`).
  - **Macro Bar (`⚡`)**: Customizable 1-tap shell snippets (`ls -la`, `git status`, `cd ~/`, `| grep `, `:wq`, `tmux a`, etc.).
- **Companion Settings & Live Key-Event Tester**:
  - 5 built-in themes: *Tokyo Night*, *AMOLED Pitch Black*, *Dracula*, *Solarized Dark*, *Light Mono*.
  - Adjustable keyboard height, haptic feedback duration, bottom gesture-bar padding, and feature toggles.
  - Built-in scratchpad displaying live `KeyEvent` codes and modifiers.

## Building on-device in Termux

Requirements: `openjdk-21`, `aapt`, `d8`, `zipalign`, `apksigner`, `zip`, and an `android.jar` (override path with `ANDROID_JAR=/path/to/android.jar`).

```bash
./build.sh
```

This builds, aligns, signs (generating a local keystore on first run), and verifies `TermKeys.apk`.

## Installing & Enabling

1. Install `TermKeys.apk` (e.g., `termux-open TermKeys.apk`).
2. Open the **TermKeys** app.
3. Tap **1. Enable Keyboard** and toggle **TermKeys** on.
4. Tap **2. Select TermKeys** to switch to it.
