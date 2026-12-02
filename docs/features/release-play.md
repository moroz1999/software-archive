# Playing a Release

"Play" at a release starts it in the emulator on the page ([domain/software.md](../domain/software.md#playing)). It stands before "Download" on the release page and among the releases of the software, in the table and on cards, and only at a release that can be played.

## Window

- "Play" opens a dialog named by the release. Nothing of the emulator or the program is loaded before that.
- The picture is shown in its native size, 768×576: the 384×288 points of the machine doubled. It is smaller, in its proportions, only where the screen has no room for it.
- A spinner stands over the dark screen until the machine is on; then the keyboard belongs to the emulator.
- "Restart" starts the same program anew without loading it again. "Full screen" gives the whole screen to the picture. Closing the window ends the emulator.
- The first file of `launch.files` is started.

## Errors

- The file is gone from the release (its archive was replaced meanwhile): the window says so in place of the picture.
- The emulator did not load or broke down: the window says it could not start.
- Other failures go to the error dialog ([error-handling.md](../error-handling.md)).

## Emulator

[Emu80 v4](https://github.com/vpyk/emu80v4), built to WebAssembly, is a set of static files in `frontend/public/emu80`, licensed under the GNU GPL v3 (`COPYING.txt`; the source commit is in `README.txt`).

- `scripts/build-emu80.sh` builds it in Docker from the commit named in it. Another version: change the commit, run the script, play a few releases, commit the files. `frame.html` is ours; the rest of the folder is written by the script and is not linted.
- `emu80.opt` and `emu80.run` are empty on purpose: the emulator asks for them, and the site answers an unknown path with its own page.
- The emulator runs in an iframe, `frame.html`, so closing or restarting it leaves nothing behind. The query of its address becomes the arguments of the emulator: `platform`, the machine, and `run`, the program.
- The program is loaded by the site and passed as a blob address. Emu80 tells the kind of a file by the extension its address ends with, so the extension is added as a fragment: `blob:…#program.rom`.
- The frame posts `{emulator: 'started'}` or `{emulator: 'failed'}` to the page. The page listens only to its own frame.

## REST

Every release of `GET /api/software/{id}/releases` ([software-view.md](software-view.md#rest)) carries `launch`: `null` when it cannot be played, otherwise `{machine, files: [{id, name}]}` with every file that starts it, the first choice first. `machine` is the name of the machine in Emu80: `vector` or `vector.z80` ([domain/hardware.md](../domain/hardware.md#machines-of-the-emulator)).

The program itself is the content of one file of the release ([release-files.md](release-files.md#rest)).
