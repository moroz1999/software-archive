#!/bin/sh
# Takes the emulator of the BK (docs/features/release-play.md) from its repository into frontend/public/bk. It is plain
# JavaScript, so there is nothing to build. Run by hand when moving to another version: set the commit, run, play a few
# releases, commit the result. A script the page needs in a newer version goes into the list and into frame.html.
set -eu

COMMIT=d1428bcbc5ff012dd1188a03cfa45f7f02709094
# Left out on purpose: the bridge that connects to a debugger on the computer of the visitor (ui/EmulatorBridgeWs.js),
# video recording, and everything of the author's own page.
SCRIPTS="
core/cpu/constants.js core/cpu/K1801VM1.js core/disassembler/Disassembler.js core/memory/SystemRegisters.js
utils/BinaryLoader.js system/SystemROMs.js system/AzbkROMs.js system/BKSystem.js
video/AzbkVideo.js video/DisplayMode.js video/DisplayRenderer.js
peripherals/timer/SpeedController.js peripherals/timer/CPUTimer.js
peripherals/sound/AY8910.js peripherals/sound/SoundRenderer.js peripherals/sound/AzbkSound.js
peripherals/input/Joystick.js peripherals/input/TouchControls.js peripherals/input/KeyDefinitions.js
peripherals/input/KeyMapper.js peripherals/input/Keyboard.js
peripherals/controllers/FDDController.js peripherals/controllers/FloppyDisk.js
peripherals/controllers/SmkMemoryManager.js peripherals/controllers/SmkIdeController.js
peripherals/controllers/AzbkBlitter.js peripherals/controllers/AzbkController.js
ui/Debugger.js ui/EmulatorDebug.js ui/Cheats.js app.js
"

target="$(cd "$(dirname "$0")/.." && pwd)/frontend/public/bk"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

git clone --quiet --filter=blob:none --no-checkout https://github.com/kalininskiy/bk-catalog.git "$work"
git -C "$work" sparse-checkout set emulator
git -C "$work" checkout --quiet "$COMMIT"

for script in $SCRIPTS; do
    mkdir -p "$target/src/$(dirname "$script")"
    cp "$work/emulator/src/$script" "$target/src/$script"
done
cp "$work/emulator/LICENSE" "$target/LICENSE.txt"

cat > "$target/README.txt" <<EOF
BK-0010/0011M emulator by Ivan "VDM" Kalininskiy, licensed under the GNU GPL v3 (LICENSE.txt).
Source code: https://github.com/kalininskiy/bk-catalog/tree/main/emulator, commit $COMMIT.
The files of src are unchanged. frame.html belongs to https://github.com/moroz1999/software-archive.
EOF
