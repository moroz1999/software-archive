#!/bin/sh
# Builds the emulator of the Agat, eCat (docs/features/release-play.md), from our fork into frontend/public/ecat.
# Run by hand when moving to another version: merge it into the fork, set the commit, run, play a few releases, commit the
# result.
set -eu

COMMIT=a7f0af6ff4d964be57fcae7eaaab3f5a703733bd
EMSDK=emscripten/emsdk:4.0.10
# What the machines of the Agat are made of. The floppy disks of the author are left out: the disk of the release is put in.
# The list is repeated in frame.html, which loads the files.
MACHINE_FILES="
Agat-7.cfg Agat-7-840.cfg Agat-9.cfg Agat-9-yazs.ext agat.map agat.keys arrows_agat.remap letters_agat.remap
files/A7-fnt.rom files/A7-monitor.rom files/A9-fnt.rom files/A9-monitor.rom
files/flop140.boot.bin files/flop140.boot.v2.bin files/flop840.boot.zagorsk.bin
"

target="$(cd "$(dirname "$0")/.." && pwd)/frontend/public/ecat"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

git clone --quiet https://github.com/moroz1999/ecat3.git "$work"
git -C "$work" -c advice.detachedHead=false checkout --quiet "$COMMIT"
git -C "$work" submodule --quiet update --init src/libs/dsk_tools

# Without threads: they need headers on every page of the site that cut it off from other sites.
docker run --rm -v "$work:/src" -w /src -u "$(id -u):$(id -g)" -e HOME=/src -e EM_CACHE=/src/.emcache "$EMSDK" \
    sh -c 'emcmake cmake -S src/wasm -B build-wasm -DCMAKE_BUILD_TYPE=Release -DWASM_THREADS=OFF && cmake --build build-wasm -j"$(nproc)"'

mkdir -p "$target/agat/files" "$target/data"
cp "$work/build-wasm/ecat3.js" "$work/build-wasm/ecat3.wasm" "$target/"
for file in $MACHINE_FILES; do
    cp "$work/deploy/computers/agat/$file" "$target/agat/$file"
done
cp "$work/deploy/data/koi8.chr" "$work/deploy/data/6502.dis" "$target/data/"
cp "$work/LICENSE" "$target/LICENSE.txt"
cp "$work/deploy/COPYRIGHT.TXT" "$target/COPYRIGHT.txt"

cat > "$target/README.txt" <<README
eCat3 by Mikhail Revzin (https://github.com/Ptr314/ecat3), licensed under the GNU GPL v3 (LICENSE.txt, COPYRIGHT.txt).
Source code of this build: https://github.com/moroz1999/ecat3, commit $COMMIT.
Built by scripts/build-ecat.sh of https://github.com/moroz1999/software-archive, which frame.html and agat-9-140.ext belong to.
README
