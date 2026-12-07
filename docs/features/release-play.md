# Playing a Release

"Play" at a release starts it in the emulator on the page ([domain/software.md](../domain/software.md#playing)). It stands before "Download" on the release page and among the releases of the software, in the table and on cards, and only at a release that can be played.

## Window

- "Play" opens a dialog named by the release. Nothing of the emulator or the program is loaded before that.
- The picture is shown in its native size, 768×576: the 384×288 points of the Vector doubled; the picture of the BK is fitted into the same window. It is smaller, in its proportions, only where the screen has no room for it.
- The picture of the Agat is never filtered or stretched: it is shown only in whole multiples of its native size, counted in points of the screen, and the window grows to the largest one that fits.
- A spinner stands over the dark screen until the machine is on; then the keyboard belongs to the emulator.
- "Restart" starts the same program anew without loading it again. "Full screen" gives the whole screen to the picture. Closing the window ends the emulator.
- "Black and white" / "Colour", for the BK only, switches the monitor of the running program. "Restart" keeps the choice; closing the window forgets it.
- The name of the emulator in use links to its home page.
- A release with several files in `launch.files` first shows them in their order in a narrow window, each with its own "Play"; the window widens to the picture once one is chosen. "Choose another file" stands among the controls of such a release: it ends the emulator and shows the files again. Closing the window forgets the choice. A release with one file starts it at once.

## Native screenshots

F11 in the window stores a native screenshot ([screenshots.md](screenshots.md#native-screenshots)) of the running program among the screenshots of the page the window was opened from: of the software on the software page, of the release on the release page. The page gives the button the gallery only when the visitor may change it; otherwise F11 does nothing. "Screenshot saved" is told in a toast ([design-system/toast.md](../design-system/toast.md)), a refusal in a toast of an error; a system failure goes to the error dialog.

- The frame takes F11 in the capture phase, before the emulator and the browser: neither gets it. It posts `{screenshot: {extension, bytes}}` to the page; the page takes it from its own frame alone.
- Emu80 and eCat give the bytes through functions of our forks, `wasmEmuGetNativeScreen` and `wasm_native_screen`, with their sizes; the frame copies them from the memory of the module (`HEAPU8`). The BK frame reads the screen page and the registers from the state of the emulator (`base.getState()`). The frame chooses the format by the mode the machine is in: the mode flag of the Vector, the monitor and the model of the BK, the mode port and the Apple II switches of the Agat; a mode with no format (an Agat-7 mode it does not have) gives nothing. The AZBK has none.

## Errors

- The file, or one beside it that the program may load, is gone from the release (its archive was replaced meanwhile): the window says so in place of the picture.
- The emulator did not load or broke down: the window says it could not start.
- Other failures go to the error dialog ([error-handling.md](../error-handling.md)).

## Emulators

Each machine belongs to one emulator. An emulator runs in an iframe, a `frame.html` of ours, so closing or restarting it leaves nothing behind. The site loads the program and passes it as a blob address. The frame posts `{emulator: 'started'}` or `{emulator: 'failed'}` to the page. The page listens only to its own frame.

### Vector

[Emu80 v4](https://github.com/vpyk/emu80v4), built to WebAssembly from [our fork](https://github.com/moroz1999/emu80v4), is a set of static files in `frontend/public/emu80`, licensed under the GNU GPL v3 (`COPYING.txt`; the source commit is in `README.txt`).

- The fork adds one thing, the native screen of the Vector given to the page.
- `scripts/build-emu80.sh` builds it in Docker from the commit of the fork named in it. Another version: merge it into the fork, change the commit, run the script, play a few releases, commit the files. `frame.html` is ours; the rest of the folder is written by the script and is not linted.
- `emu80.opt` and `emu80.run` are empty on purpose: the emulator asks for them, and the site answers an unknown path with its own page.
- The query of the address of the frame becomes the arguments of the emulator: `platform`, the machine, and `run`, the program.
- Emu80 tells the kind of a file by the extension its address ends with, so the extension is added as a fragment: `blob:…#program.rom`.

### BK

The [BK emulator](https://github.com/kalininskiy/bk-catalog/tree/main/emulator) of bk-catalog is plain JavaScript in `frontend/public/bk`, licensed under the GNU GPL v3 (`LICENSE.txt`; the source commit is in `README.txt`).

- `scripts/update-bk-emulator.sh` copies its scripts from the commit named in it, unchanged. Another version: change the commit, run the script, play a few releases, commit the files. `frame.html` is ours; the rest of the folder is written by the script and is not linted.
- Left out on purpose: the bridge to a debugger, which connects to a port on the computer of the visitor, video recording and the built-in games. The keys of the debugger and the cheats are stopped by the frame.
- The query of the frame: `platform`, the machine; `run`, the program; `with`, repeated, every file beside it; `monitor`, `colour` or `mono`. A file is `blob:…#` and its name percent-encoded: a program asks for its parts by name.
- `{monitor: 'mono'}` or `{monitor: 'colour'}` posted to the frame switches the monitor of the running program.
- The emulator loads a tape by typing commands by the clock of the browser, and a busy browser loses keys. The frame replaces that: it runs the machine ahead and gives it the next key once it has read the one before.
- The frame tells a disk system that starts on one model only by its boot sector.
- Hard disk images, some programs in Focal saved as `.bin` and some disks of the BK-0011M do not start; they do not on the page of its author either.

### Agat

[eCat](https://github.com/Ptr314/ecat3), built to WebAssembly from [our fork](https://github.com/moroz1999/ecat3), is a set of static files in `frontend/public/ecat`, licensed under the GNU GPL v3 (`LICENSE.txt`, `COPYRIGHT.txt`; the source commit is in `README.txt`).

- The fork adds two things: a build without threads, and the native screen of the Agat given to the page. The author's build needs threads, and a browser gives a page threads with shared memory only under headers (COOP and COEP) that would cut the whole site off from other sites.
- `scripts/build-ecat.sh` builds it in Docker from the commit of the fork named in it. Another version: merge it into the fork, change the commit, run the script, play a few releases, commit the files. `frame.html` and `agat-9-140.ext` are ours; the rest of the folder is written by the script and is not linted.
- Only the Agat is taken, without the disks of the author.
- The query of the frame: `platform`, the machine; `run`, the floppy disk, `blob:…#` and its name percent-encoded: the emulator tells the kind of an image by its extension.
- The frame chooses the 140 KB or the 840 KB drive by the image itself. The Agat-9 of the author starts from the 840 KB drive alone, so a 140 KB disk gets a machine of ours without that drive, `agat-9-140.ext`.
- The frame runs the machine step by step, on every frame of the browser, so a hidden page pauses it.

## REST

Every release of `GET /api/software/{id}/releases` ([software-view.md](software-view.md#rest)) carries `launch`: `null` when it cannot be played, otherwise `{machine, files: [{id, name, companions: [{id, name}]}]}` with every file that starts it, in the order of the tree. `companions` are the files beside it that the program may load, empty on Vector, on Agat and for a disk. `machine` is one of `vector`, `vector.z80`, `bk0010`, `bk0010.basic`, `bk0010.focal`, `bk0010.smk512`, `bk0011m`, `bk0011m.smk512`, `azbk`, `agat-7`, `agat-9` ([domain/hardware.md](../domain/hardware.md#machines-of-the-emulator)).

The program itself is the content of one file of the release ([release-files.md](release-files.md#rest)).
