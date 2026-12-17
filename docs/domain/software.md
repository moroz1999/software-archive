# Software

Software (a production) is a release of a program: the work itself, as it is known in the archive.

- It is for exactly one platform and has its base hardware — see [hardware.md](hardware.md). Versions of the same work for different platforms have separate entries.
- It has a title, a description and a release date — see [Release dates](#release-dates).
- It can be in categories of the archive's tree — see [categories.md](categories.md). The way down to software goes through the catalog and the branch of its first category from the top: Software › Games › Action › Elite; software in no category stands right under the catalog. A release is the next step under its software.
- It has credits: who made it, published it and worked on it — see [Credits](#credits).
- It has a preservation status, shown to everybody and chosen in its form: unknown (until it is known, and then not shown), missing in action (nobody has it; «Потеряна»), donationware (given away for a donation; «За донат») or in sales (still sold; «В продаже»).
- It has its lineage: where the work comes from — see [Lineage](#lineage).
- It has instructions: how it is loaded, run and played, kept apart from the description and written the same way. The instructions may be unknown.
- It has manuals and instructions as files of their own — see [Manuals](#manuals).
- The title follows the common title rules (see the domain index). The description and the release date may be unknown.
- Software can be added, edited and deleted, its base hardware with it, chosen from the hardware of its platform. For now anyone can do it; access rules come later.
- Adding software opens its page so the editor can see the saved entry.
- Deleting software deletes what belongs only to it: its releases with their files and file trees, screenshots, maps, covers, adverts, alternative titles, languages, links, credits and where it was imported from. The people, groups and labels it credited stay, with their groups. Software with competition results is not deleted until its results are removed ([events.md](events.md#results)).
- It can be known under alternative titles; an alternative title can be tied to a language.
- It lists the languages it is available in.
- Languages — of the software and of its alternative titles — are chosen from the archive's fixed list of languages, each known by its code.
- Its Links section shows homepages and other external links alongside the pages of the archives it was imported from. Several programs can share a link. Each distinct address appears once on a program's page.
- A saved link is an absolute web address (HTTP or HTTPS) of one kind: general, homepage, store or video.

## Lineage
Where the work comes from: an original, or a port, a remake or a sequel of another work, which often is of another platform and not in the archive. Every part of it may be unknown.
- The kind, one of a fixed list: original, port, port with changes, based on, clone, remake, remaster, modification, new levels, sequel, demo. Unknown when not known.
- How reliable that is: reliable, or an assumption. Unknown when not known.
- The nature of the rework, any number of a fixed list: no substantial changes, material of the original used, new levels added, graphics and sound changed, an entirely new implementation.
- The original: free text of at most 255 characters, naming the work it comes from as it is best known — its title, authors, year, platform, the address of its page — in any form. A web address in it leads to that page.
- The reliability and the nature of the rework tell of the kind, so they are given only together with a kind; the original may be given without one.
- The author of the original is credited apart from the lineage, by the role original author ([Credits](#credits)).
- The page of the software shows its lineage in its details: "Lineage: Port with changes (reliable); graphics and sound changed", and under it the original. Unknown parts are left out, and the whole lineage while it is unknown.
- It is edited in the form of the software, by whoever may change the software, and the AI assistant proposes it in its plans from what its source tells, a known one too, never guessing one the source does not tell. An import fills it only while it is unknown ([imports.md](imports.md#software)).

## Compilations

A compilation is a software entry that collects other programs. Editors choose its programs from the archive. The programs appear as cards below the compilation's releases, each leading to its own page. Visitors can also follow links to the compilations that include a program.

- A program may belong to several compilations. The same program appears once per compilation.
- A compilation may include other compilations. A program cannot include itself, directly or through other compilations.
- Removing a program from a compilation removes the membership. Deleting a program removes its memberships in both directions.

## Release dates
The release date of software and of a release is a year, or a day of that year when the day is known: most often only the year is known, and a year is never turned into a made-up day. It may also be unknown.
- It is written as the year, 1987, or as the day, 12.05.1987 (day.month.year), the same in every language.
- Dates are ordered by year, oldest first; within a year the ones known only by the year come before those with a day; unknown dates come last.
- It is labelled "Release date" wherever it is shown, and shown whole: the year, or the day. Only the card of software in a list shows the year alone ([Card](#card)).

## Releases
A release (a version) is a version of the software. It never lives apart from its software.
- It has a title, a version ("1.1"), a release type, a release date ([Release dates](#release-dates)) and a description. Everything but the type may be unknown; a release without a title is called by the title of its software.
- Release types are a fixed list: original, rerelease, adaptation, localization, bugfix, mod, crack, mia (missing in action), corrupted, compilation, incomplete, demo version, unknown.
- A release can be modified or adapted — other memory, another OS, added sound — and states its own hardware for that ([hardware.md](hardware.md#hardware-of-software-and-releases)).
- Each release has its own page, reached from the releases of its software. Releases are added, edited and deleted in the context of their software; for now anyone can do it. The version is at most 50 characters.
- Adding a release opens its page so the editor can see the saved version.
- A release's hardware is chosen from the hardware of its software's platform.
- A release has credits of its own, by the same rules as the credits of software ([Credits](#credits)): who made, cracked, adapted or otherwise worked on this version. They are kept apart from the credits of the software: neither is shown or counted as the other, and the authors of the software, its card, the catalog and search go by the credits of the software alone. The credits of a release are shown on its page and with it among the releases of its software, in the table and on cards.
- On the page of the software its releases can be sorted by title or year and narrowed to one type.
- A release may have one downloadable archive of any file type, up to 100 MB. Its page shows the original file name and size. The release card also shows the size, while the table offers the download link alone.
- The archive can be added or replaced while saving the release, or removed without deleting the release. Deleting the release or its software deletes the archive.
- The downloadable file is the root of a file tree. ZIP, RAR and 7z archives are opened recursively regardless of their file names, and directories and files inside them keep their hierarchy and order. Names in old ZIP archives were mostly written by DOS archivers in the Russian DOS code page; a name that is not Unicode is read in that code page. If anything inside the file cannot be read, requires a password, or nests or expands too far, the whole file is shown as unreadable and remains available to download.
- Every file and container has an MD5 digest and its size; directories have neither. A tree built before sizes were kept shows its files without them until it is built again. A file is marked executable by the fixed list of executable extensions of its platform. On Vector, files with the `.rom`, `.com`, `.r0m` and `.vec` extensions and the tape recordings `.cas` are executable; on BK, the binary files `.bin`, `.ovl` and `.gme`. Executable files are never opened as containers.
- The tree is built after the release is saved, apart from it: a file that cannot be parsed never prevents saving or importing a release. Until its tree is built, the file is shown as waiting for its structure. Moving the software to another platform builds the trees of its releases again, because the platform decides what is executable. Whoever may change a release can have its tree built again on its page.
- The release page shows the whole tree at once as a table: each file and folder with its depth, size and type — a folder, an archive, or the extension of the file. Every file of the tree, however deep, can be downloaded alone, unpacked. A plain text (TXT, NFO, DIZ, ME, 1ST, ASC) can also be read right on the page, as it is, without guessing its code page.
- Disk and tape images can expose their own directories and files, but nothing inside such a medium is an executable file. This remains true even when an internal name looks executable for the platform.

## Playing
A release is played right on the site, in an emulator of its computer, without downloading anything.
- A release can be played when an emulator has its machine ([hardware.md](hardware.md#machines-of-the-emulator)) and its file tree holds at least one file that starts on that machine. It does not matter whether the file was uploaded as it is or lies deep inside archives.
- What starts a machine depends on the platform. On Vector these are `.rom`, `.r0m`, `.vec`, the floppy disk image `.fdd`, the DOS program `.com` and the tape recording `.cas`. On BK: the floppy disk images `.bkd`, `.img` and `.dsk`, the Basic program `.cod` and the program `.bin`; for a release in Focal, the same disk images, `.foc`, a file without an extension and `.bin`. On Agat only floppy disk images start: `.dsk`, `.aim`, `.do`, `.po`, `.nib`, `.nic`, `.mfm` and `.hfe`. A floppy disk image starts the machine though it is not an executable file.
- A BK program on tape may load more parts. It gets the files that lie in the same folder, except texts, pictures, sound recordings and archives. A floppy disk image holds everything itself.
- A BK program was drawn either for a colour monitor or for a black-and-white one and looks wrong on the other, so the visitor can switch the monitor while playing. Colour comes first.
- A release can have several such files: versions, copies or parts of the program. The archive does not guess which of them is the right one: they are offered in the order of the tree, and the visitor chooses the one to start. While it runs, another one can be chosen instead. A release with one such file starts at once.
- A release whose file has no tree yet, or is unreadable, cannot be played.

## Screenshots
Screenshots are part of what the archive knows, as much as its records: they are kept as uploaded, never recompressed, and are not lost with the services the archive runs on.
- Software and each of its releases can have any number of screenshots, in an order chosen by whoever may change them.
- A screenshot is a PNG, JPEG, GIF, WebP or BMP picture, judged by its content rather than by the name of its file, or a native screenshot of a machine ([Native screenshots](#native-screenshots)), of at most 10 MB. Several can be uploaded at once; when one of them is refused, none is added.
- Screenshots of software are added, deleted and reordered by whoever may change the software, the order also right where the screenshots are shown; screenshots of a release, by whoever may change the release ([users.md](users.md#user-groups)). A screenshot remembers nobody who added it; it keeps the name of its original file and its size.
- Reordering names every screenshot in its new order; when the screenshots have changed meanwhile, the order is refused and has to be chosen again.
- Deleting a release or software deletes its screenshots.
- The card of software in a list shows the software's own screenshots; software without its own shows the screenshots of its releases, release by release in the order of the releases. A compilation without either shows the first two pictures of the card of each of its programs, in the order of its programs; a program that is itself such a compilation gives those of its own programs. Pointing at the picture across its width goes through them, one fading into the next.
- A release in a list without screenshots of its own shows the screenshots of its software. The page of a release, and of a compilation, shows only their own.
- A screenshot opens in a full-screen viewer. A picture that fits is enlarged only by whole multiples of its native size, while one too large to fit is reduced proportionally; a native screenshot is stretched to its monitor ([Native screenshots](#native-screenshots)).

### Native screenshots
A picture captured from a PC differs from source to source: cropped, scaled, with its own idea of the colours of the machine. A native screenshot is what the machine itself had: its screen memory as it was and the registers that say how the machine showed it — the palette, the scroll, the video mode. Drawn from that, every screenshot of a platform comes out whole and in one palette, and can always be drawn anew at full quality. The archive replaces the PC pictures with native screenshots step by step.
- Each video mode of a machine has a format of its own, told by the extension of the file: only the screen memory the mode shows and the registers its picture needs, of one fixed size. There is no format common to modes or machines, and nothing in a file says what its extension already says.
- A screenshot is drawn in the resolution of its own mode, as the emulator of the machine shows it: the Vector with its border, the text of the Agat between the black sides of its screen, the Apple II picture of the Agat-9 amid the lines of its screen. Modes are not brought to one size.
- Whatever its resolution, a screen filled the screen of a monitor: a native screenshot is shown stretched to its 4:3, its points sharp, never blurred. A viewer enlarges its lines only by whole multiples.
- A blinking character is drawn in the phase it is shown as it is.
- The monitor a BK program was looked at on, black-and-white or colour, is part of its format: a program drawn for one looks wrong on the other.
- A native screenshot is taken while a release is played: F11 stores the screen of the running program among the screenshots of the page it is played from — of the software when played from the software page, of the release when played from the release page. It is added after the screenshots already there. F11 is given up by every emulator for that; the reset it does on the Vector is the restart of the window.
- Only whoever may change the screenshots of that gallery can take one; for anyone else F11 does nothing.
- The Vector, the BK-0010 and BK-0011M and the Agat-7 and Agat-9 have native screenshots; the AZBK, with a video system of its own, does not yet.
- The drawing of a native screenshot can be made anew at any time: when the archive draws a machine better, every screenshot of it is drawn again, while the screenshots themselves stay as they were taken.

## Pictures
Besides its screenshots, software has three more galleries of its own: maps (of its levels and worlds), covers (of its box, tape or disk) and adverts (of the press and of its publishers). A release has screenshots only.
- Each gallery is kept, uploaded, ordered and deleted as the screenshots are, by whoever may change the software, with the same formats and size ([Screenshots](#screenshots)).
- They are shown on the software page after its screenshots, each left out without any; the card of software and the search show its screenshots only.
- Deleting software deletes the pictures of every gallery.

## Manuals
Manuals, instructions, keys and controls the work came with are kept as files, as they were made — a text, a scan, a document — beside the short instructions of the software, which say only how it is started.
- Software has any number of manuals, in an order chosen by whoever may change the software, who also adds and deletes them ([users.md](users.md#user-groups)). A release has none.
- A manual is a text (TXT), a PDF, a Word document (DOC, DOCX), an RTF document, a DjVu document, or a ZIP, RAR or 7z archive of them, of at most 100 MB. It is judged by its content, not by the name of its file: a DOCX is a ZIP named so, and a file of no known kind is taken as a text only when its name says it is one. Several can be uploaded at once; when one of them is refused, none is added.
- A manual keeps the name of its original file and its size, and is shown and downloaded under that name. A PDF and a text open in the browser; any other manual is downloaded. An archive is kept as it is, never opened.
- The manuals are shown on the software page after its pictures, left out when there are none; the card of software and the search do not show them.
- Deleting a manual deletes its file; deleting software deletes its manuals.

## Credits

Credits tell who made the software, who published it and who worked on it.

- The software page shows developers and publishers in dedicated fields. Someone credited with both roles appears in both fields. The Authors section shows the other credited people, groups and labels. Empty fields are omitted.
- Anyone is credited: a person, a group, or the exact label of either under which they did the work. Each of them is credited once per software, with all their roles.
- A credit has one or several roles (developer, publisher, code, graphics, music, etc.); without a chosen role it is recorded as unknown.
- The author of the original — of the work a port, a conversion or a remake is made from — is credited on it as the original author. It is a role of the software itself, so it tells where the software comes from like the others.
- A label of nobody can be credited, as imports do; editing keeps it.
- A person or a group is credited once, either by themselves or under a label of theirs, never both. Saving software or a release that credits an owner by themselves and under a label of theirs keeps only the credit under the label, with the roles of both (an unknown role giving way to a known one). When several labels of the owner are credited, the roles go to the display name of a person if it is among them, otherwise to the first of the labels by name. Attaching a label to a person or a group does the same on every software and release that credits both.
- A credit under a label is a credit of the label itself, whoever owns it: once the label is attached to a person or a group, or taken away from them, the credit stays and shows its new owner. A label is credited once, whoever it belonged to when it was credited.
- A credited name leads from software to its person or group when that owner is known, a label of nobody to its own page ([authors.md](authors.md#label-page)).
- Some roles are work on a copy of the software rather than on the software itself: release (cracking), the intro code, graphics and music, adaptation, restoring, localization, translation, guest, support and testing. Whoever had only these roles does not tell where the software comes from ([search.md](search.md)).

## Card
The card of software in a list is one link to its page: a click anywhere on it opens the software.
- It shows the screenshots ([Screenshots](#screenshots)), the title, who made the software and its release year; and the rating, once somebody voted on it ([voting.md](voting.md)).
- Who made it: those credited as its developers; for software without any, everyone credited but those who only published it. Each is named as the archive knows them: a person by their main name, a group by its name, a label by itself ([authors.md](authors.md#credits-under-a-label)); in name order.
- Who made it stands on the left, the year on the right, on one line when both fit; the year moves under the names when they are long. What is unknown is left out.

## Fresh software
The home page shows the software most recently added to the archive, newest first.
