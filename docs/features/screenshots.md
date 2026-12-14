# Screenshots

The screenshots of software and of its releases ([domain/software.md](../domain/software.md#screenshots)): uploaded, ordered and deleted on the editing pages, shown on the software and release pages, in the release list and on every card. The maps, covers and adverts of software ([domain/software.md](../domain/software.md#pictures)) are galleries of the same kind: everything here holds for them too, except that the card and the search never show them.

## Storage

- The pictures are files in the folder `screenshots.storage-path` (`../upload/images` from the folder the backend runs in, `backend/`, so `upload/images` at the root of the repository, ignored by git; release archives and manuals live beside it in `upload/releases` and `upload/manuals`), each named by its screenshot's id; the database keeps which screenshots there are, the gallery of each (`gallery` of `software_screenshot`: `screenshots`, `maps`, `covers` or `adverts`), their order and format, and the name of the original file and its size. The folder is business data like the database: it lives outside the containers and the build and is backed up with the database ([local-dev.md](../local-dev.md)).
- The files follow the transaction of the change (`TransactionalFileFolder`, shared with release archives and manuals): a picture stored by a change that rolls back is deleted at once; a discarded picture is deleted only after its change commits, so a failed deletion keeps it. Deleting a screenshot, a release or software tells which screenshots are gone with a domain event (`ScreenshotsDiscarded`), whose listener discards their pictures.
- The format is told by the first bytes of the file (`FileSignature`, shared with remote pictures, release archives and manuals), never by its name or the type the browser sends. A picture is kept as uploaded; nothing is resized or recompressed.
- An upload never sits in memory whole: the server keeps every uploaded file in a temporary file, its first bytes and its size are checked, and the picture is streamed from there to the folder.
- An id is unique across software and releases; the order is a position per owner, the galleries of software one after another in one order, and the uniqueness of ids is checked only at the end of a transaction, so reordering may move ids between positions.
- The fixtures profile copies the fixture pictures from `db/fixtures/screenshots` into the folder on start, leaving pictures already there alone ([testing.md](../testing.md#fixtures)).

## Native screenshots

A native screenshot ([domain/software.md](../domain/software.md#native-screenshots)) is a format of its own for each video mode of a machine, told by the extension of the file name (`ScreenshotFormat.nativeOf`) and checked by its one size (`ScreenshotFormat.fitsNative`); any other file is still told by its first bytes. A file with a native extension and another size is refused as `screenshot.format-unsupported`. As uploaded it is served as `application/octet-stream`; it is shown as its drawing ([Serving](#serving)).

- They are taken in the window of a release by F11 ([release-play.md](release-play.md#native-screenshots)) and uploaded by the usual call, named after the program that was started (`ELITE.R0M` → `ELITE.v6c`).
- An import adds no screenshots to software whose screenshots hold a native one (`Software.screenshotsOfNewSizes`).

- The archive draws it (`software/infra/screen/NativeScreens`) in the resolution of its mode, as the specification of its format says, and encodes the drawing as a lossless WebP (`webp-imageio`, libwebp bundled for Linux, macOS and Windows).
- The drawings are a cache (`ScreenshotRenders`) in the folder `screenshots.render-path` (`upload/renders`, `/data/upload/renders` in production), each `{format}/{id}.webp`, written aside and moved in. A drawing is made at the first request and kept. `ScreenshotRenders.VERSION` is raised with every change of how a screenshot is drawn: on start the backend drops every drawing of another version, recorded in the file `VERSION` of the folder, and the next request draws anew. The screenshots themselves are never touched.
- The frontend shows it by its format (`entities/software/lib/screenshot-pictures`): every native format is stretched to 4:3, the screen of a monitor, with sharp points ([design-system/screenshot-gallery.md](../design-system/screenshot-gallery.md), [design-system/card-screenshots.md](../design-system/card-screenshots.md)). The backend sends only the format.

Each format has its specification; the window chooses it by the mode the machine is in when F11 is pressed:

- [`.v6c`](../formats/v6c.md) — Vector-06C, 256 points
- [`.v6h`](../formats/v6h.md) — Vector-06C, 512 points
- [`.bkm`](../formats/bkm.md) — BK, black-and-white monitor
- [`.bkc`](../formats/bkc.md) — BK-0010, colour monitor
- [`.bk11`](../formats/bk11.md) — BK-0011M, colour monitor
- [`.a7l`](../formats/a7l.md) — Agat-7, ГНР
- [`.a7m`](../formats/a7m.md) — Agat-7, ГСР
- [`.a7h`](../formats/a7h.md) — Agat-7, ГВР
- [`.a7t`](../formats/a7t.md) — Agat-7, АЦР-32
- [`.a7w`](../formats/a7w.md) — Agat-7, АЦР-64
- [`.a9c`](../formats/a9c.md) — Agat-9, ЦГВР
- [`.a9m`](../formats/a9m.md) — Agat-9, ЦГСР
- [`.a9h`](../formats/a9h.md) — Agat-9, МГВР
- [`.a9d`](../formats/a9d.md) — Agat-9, МГДП
- [`.a9t`](../formats/a9t.md) — Agat-9, АЦР-32
- [`.a9w`](../formats/a9w.md) — Agat-9, АЦР-64
- [`.a2t`](../formats/a2t.md) — Agat-9, Apple II text
- [`.a2h`](../formats/a2h.md) — Agat-9, Apple II graphics
- [`.a2x`](../formats/a2x.md) — Agat-9, Apple II mixed

## Serving

The address of the picture to show carries the format of the screenshot (`SoftwareScreenshot.url`), so serving it never asks the database: every list that names a screenshot knows its format already.

- In production Caddy serves them from the uploads, mounted read-only into it ([deploy.md](../deploy.md)): a picture from `images`, its type taken from the format of the address; a native screenshot from `renders` once drawn. What is not there goes to the backend, which draws a native screenshot not drawn yet and answers `404` for a missing one. So the backend sees a native screenshot once, at its first showing.
- Locally, without Caddy, the backend serves every address the same way (`FileSystemScreenshotFiles.picture`).

## Card

The card of software shows its own screenshots — never its maps, covers or adverts —, or when it has none those of its releases, releases in the order of the release list (by release date — a year before the days of that year —, unknown dates last, then title), each release's in its order. A compilation without either shows the first two pictures of the card of each program, in the order of its programs (by title); a program without pictures of its own or of its releases is walked down to its own programs. One SQL expression (`software/read/CardScreenshotsSql`) gives them to the latest list and to the search documents, so the home page, the catalog and the search show the same pictures; each is a key `format/id` (`CardScreenshotsSql.key`, read by `SoftwareScreenshot.ofKeys`), all its address needs, and the search keeps them in the `card_screenshots` field of the software document, not indexed. Every change of the screenshots of software or of a release changes its card and the cards of the compilations that include it, so their search documents are updated as for any change of the software ([search.md](search.md#synchronization)).

A release in a list — the releases of the software, of a person, a group or a label — shows its own screenshots, or when it has none the own screenshots of its software. The gallery of the release page and of its editing stays its own.

## Pages

| Where | Block |
|---|---|
| Software page | "Screenshots" between the details and the releases, a gallery of the software's own; left out without any ([software-view.md](software-view.md)) |
| Software page | "Maps", "Covers", "Adverts" after the screenshots, in that order, each a gallery of its own; each left out without any |
| Release page | "Screenshots" below the release facts, a gallery of the release's own; left out without any ([release-view.md](release-view.md)) |
| Software page and release page, for whoever may change them | "‹" and "›" over the foot of every thumbnail, to move it a place; the reason of a refusal under the gallery |
| Releases on the software page | the first screenshot of a release beside its title in the table; all of them on its card; those of the software for a release without its own |
| Software editing, release editing | "Screenshots" below the form: the pictures in their order, each with "‹" and "›" to move it a place and "Delete"; "Add screenshots" with the formats and the size under it |
| Software editing | "Maps", "Covers", "Adverts" below the screenshots, each the same block in its own words ("Add maps", "Delete map 2 from the archive?") |

- Pointing across a card goes through its screenshots ([design-system/card-screenshots.md](../design-system/card-screenshots.md)); a thumbnail of the gallery opens the picture in the full-screen viewer ([design-system/screenshot-gallery.md](../design-system/screenshot-gallery.md)).
- Files are chosen through the button or dropped on it, several at once ([design-system/file-upload.md](../design-system/file-upload.md)). A file of another format or over 10 MB is refused before anything is sent, with the reason next to the screenshots.
- A move, on an editing page or on a thumbnail of the software or release page, sends every screenshot in the new order. When they changed meanwhile, the refusal is shown and the screenshots are read anew, as they are now.
- Deleting asks "Delete screenshot n from the archive?"; a refusal stays in the confirmation.
- While a change runs, every control of the block is locked.

## Loading and errors

- The blocks are lazy: they load when the place of the screenshots comes into view. Only the screenshots have a skeleton; the other galleries are usually empty and hold no place ([data-loading.md](../data-loading.md)).
- A refusal of an upload or a move (format, size, sign-in, permission, changed meanwhile) is shown next to the screenshots; system errors go to the error dialog ([error-handling.md](../error-handling.md)).
- A picture is served with `Cache-Control: max-age=31536000, public, immutable`: it never changes under its id. A drawing of a native screenshot is served with `max-age=86400, public`: a better drawing reaches browsers within a day.

## REST

Every call on the screenshots of software has one on the screenshots of a release beside it, under `/api/software/{id}/releases/{releaseId}/screenshots`, and one on each other gallery of the software, under `/api/software/{id}/maps`, `/covers` and `/adverts`, with the same answers and errors. The picture to show of every screenshot is at the `url` its answers carry, `/api/screenshots/{format}/{screenshotId}` ([Serving](#serving)); `GET /api/screenshots/{screenshotId}` gives the file as uploaded.

| Call | Answer | Errors |
|---|---|---|
| `GET /api/software/{id}/screenshots` | `[{id, url, format}]` in their order | `404 software.not-found`, `404 release.not-found` |
| `POST /api/software/{id}/screenshots`, multipart `files` (one or more) | `201`, the new `[{id, url, format}]` | `422 screenshot.format-unsupported`, `422 screenshot.too-large` (field `files`), `401 auth.required`, `403 access.denied`, the `404`s; `400` without files |
| `PUT /api/software/{id}/screenshots/order` `{order: [id]}` | `204` | `409 screenshot.order-outdated` when the order does not name exactly the screenshots there are; `401`, `403`, the `404`s |
| `DELETE /api/software/{id}/screenshots/{screenshotId}` | `204` | `404 screenshot.not-found`, `401`, `403`, the `404`s |
| `GET /api/screenshots/{format}/{screenshotId}` | the picture to show: a picture as uploaded, a native screenshot as its drawing (`image/webp`) | `404 screenshot.not-found`; `400` for an unknown format or a malformed id |
| `GET /api/screenshots/{screenshotId}` | the file as uploaded, its type by its format | `404 screenshot.not-found`; `400` for a malformed id |

An upload is taken whole or refused whole. The answers of the latest list, of the catalog and of the searches, and the releases of the software, carry `screenshots: [{id, url, format}]` of each card and release.
