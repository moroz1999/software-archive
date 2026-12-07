#!/bin/sh
# Builds the emulator of the Vector, Emu80 (docs/features/release-play.md), from our fork into frontend/public/emu80.
# Run by hand when moving to another version: merge it into the fork, set the commit, run, check a few releases, commit
# the result.
set -eu

COMMIT=c03b50d2529f350f9e2510a234fce605da1a60f7
EMSDK=emscripten/emsdk:4.0.10

target="$(cd "$(dirname "$0")/.." && pwd)/frontend/public/emu80"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

git clone --quiet https://github.com/moroz1999/emu80v4.git "$work"
git -C "$work" checkout --quiet "$COMMIT"

# The page that holds the emulator (frame.html) gives it its arguments, so the script that takes them from the address
# is left out; the memory grows, as disks and tapes do not fit into the default 16 MB.
echo '// The page sets Module.arguments.' > "$work/no-pre.js"
docker run --rm -v "$work:/src" -w /src -u "$(id -u):$(id -g)" -e HOME=/src -e EM_CACHE=/src/.emcache "$EMSDK" \
    make -j"$(nproc)" -f Makefile.wasm PRE_JS="no-pre.js -sINITIAL_MEMORY=64MB -sALLOW_MEMORY_GROWTH=1"

mkdir -p "$target/vector"
cp "$work/build_wasm/emuframe.js" "$work/build_wasm/emuframe.wasm" "$work/dist/emu80.conf" "$work/COPYING.txt" "$target/"
cp "$work/dist/vector/vector.conf" "$work/dist/vector/vector_z80.conf" "$work/dist/vector/loader.rom" "$target/vector/"
# Settings a desktop user would have saved: the emulator asks for them, and the site would answer with its own page.
: > "$target/emu80.opt"
: > "$target/emu80.run"

cat > "$target/README.txt" <<EOF
Emu80 v4 by Viktor Pykhonin (https://github.com/vpyk/emu80v4), licensed under the GNU GPL v3 (COPYING.txt).
Source code of this build: https://github.com/moroz1999/emu80v4, commit $(git -C "$work" rev-parse HEAD).
Built by scripts/build-emu80.sh of https://github.com/moroz1999/software-archive.
EOF
