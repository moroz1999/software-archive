# Software View

The page of one software ([domain/software.md](../domain/software.md)) at `/software/{id}`: what visitors read before anyone edits. A card in the software list leads here; editing is one step further.

## Page

- The software's title is the page heading; the menu right after its text ([PopoverMenu](../design-system/popover-menu.md)) holds "Edit", leading to `/software/{id}/edit`, for whoever may change the software. Over the heading, the breadcrumbs: Software, the branch of its first category from the top, each step leading to the catalog of that category, then the software itself ([domain/software.md](../domain/software.md)). The browser tab reads the title and the platform: "Elite (Vector) — Ретротека".
- Under it: the release date, a year ("1987") or a day ("20.09.1984"), and the description, line by line; under the description, its own section "Instructions", line by line. Unknown values are left out.
- What the catalog is filtered by leads to the catalog filtered by it alone ([software-list.md](software-list.md#address)): the release date to the catalog of its year, each chip of a category branch to the catalog of that category.
- Platform: the software's platform.
- Rating, under the details: the stars alone, the number of votes in their tooltip ("3 votes", "No votes yet."); a signed-in user gives their stars on them, sees their own vote as a number to the right of them and withdraws it with the cross after it; a refusal of the vote is shown under them ([voting.md](voting.md)).
- Preservation status: left out while unknown.
- Lineage: "Port with changes (reliable); graphics and sound changed" — the kind, its reliability in brackets, the nature of the rework after a semicolon —, and "Original" under it, its text with every `http(s)://` address in it as a link. Unknown parts are left out, the section while the lineage is unknown.
- Categories: each category of the software with its whole branch from the top of the tree, one line of chips joined by "›" per category (`Games › Action › Shooters`), in the order of the tree; the section is left out without categories.
- Developer, Publisher and Authors show the [software credits](../domain/software.md#credits), with role chips in Authors for known roles. A person or group leads to their page and a label always leads to its own page ([label-view.md](label-view.md)).
- "Included in compilations" links to collections that include the software. It appears when it has links.
- Hardware: the software's base hardware as technical chips, grouped by hardware group in the fixed order computers, storage, DOS, sound, controls, expansion; the section is left out without hardware.
- Screenshots: a gallery of the software's own screenshots, left out without any; whoever may change the software moves them on their thumbnails ([screenshots.md](screenshots.md#pages)).
- Maps, Covers, Adverts: after the screenshots, a gallery each, the same way; each left out without any.
- Manuals and instructions: after the galleries, a link to each manual under its original name with its format and size, left out without any; loaded once it comes into view ([manuals.md](manuals.md#pages)).
- Links shows saved external addresses and the pages from import origins together. A saved link is named by its domain and an import link by its archive. If both give the same address, the archive name is used. The section appears when there is a link.
- Releases: "Add release" next to the heading ([release-editing.md](release-editing.md)); "No releases known yet." when there are none. Otherwise:
  - a table of Title (leading to the release page, with the first screenshot beside it and the description under it), Release date, Version, Type, Hardware, Credits (the names credited on the release with their role chips, leading as the authors of the software do), Archive ("Download" when an archive is available, "Play" before it when the release can be played, [release-play.md](release-play.md)) and "Edit", in the order they come; Title sorts from A, Release date from the newest with unknown dates last, a second click turns the order round;
  - "Type" shows the releases of one type, offered only when they are of more than one; an unknown type is not shown;
  - "Table / Cards" switches to cards with the release details, credits, screenshots, and "Play" and "Download" alongside the archive size. A phone always shows cards.
- "Competition results", below the releases: the events and compos the software took part in, with its places ([events.md](events.md#on-a-works-page)). Left out when it entered no compo.
- "Compilation programs", directly below the releases, uses the catalog's cards with their screenshots. It appears when the compilation has programs.
- Votes follow the releases and any compilation programs. Each voter is shown with their stars and the day, newest first. "Nobody has voted yet." appears without votes.
- Then who added the software and on which day ("Added by Zork on 4 March 2026"), only the day once their account is gone ([domain/users.md](../domain/users.md#who-added-an-entry)).
- Last: the discussion of the software, asked for once it comes into view ([comments.md](comments.md)).

## Hardware of a release

Each release shows its effective hardware ([domain/hardware.md](../domain/hardware.md#hardware-of-software-and-releases)): the backend merges it, so a group the release states replaces that group of the software and the rest comes from the software. The frontend shows it as given.

## Loading and errors

- The screenshots are a lazy block too, with a skeleton of the heading and thumbnails. The maps, covers and adverts load with them and hold no place until they come, as most software has none; the results of compos load with the releases the same way.
- The releases are a lazy block below: they load when they come into view, with a skeleton until then. It repeats their layout so nothing jumps: the bar with the View toggle at its end and the same columns over rows as high as real ones; cards on a phone. The table scrolls sideways when its content needs more room.
- The page preloads the software's details and its rating ([data-loading.md](../data-loading.md)): within 300 ms it appears filled, otherwise with a skeleton of the whole page: the breadcrumbs, the title, the details and every block below.
- The votes are a lazy block below the releases, with a skeleton of their heading and rows.
- The compilation programs load when their card skeletons come near the viewport.
- The competition results load when their place comes near the viewport; nothing stands in for them until then.
- Unknown software, and an id in the URL that cannot be one, show the not found page ([error-handling.md](../error-handling.md)); a malformed id is never sent to the backend.
- Any other business error is shown inline with Retry; system errors go to the error dialog ([error-handling.md](../error-handling.md)).

## REST

| Call | Answer | Errors |
|---|---|---|
| `GET /api/software/{id}` | the same call as the editing ([software-editing.md](software-editing.md#rest)) | |
| `GET /api/software/{id}/releases` | `[{id, title, version, type, releaseDate, description, hardware: [{code, name, group, groupName}], screenshots: [{id, url}], archive: {fileName, size, url}, launch, credits}]` (`archive` is `null` without one; `launch` as in [release-play.md](release-play.md#rest); `credits` as in the software details) by release date — a year before the days of that year —, unknown dates last; `title` falls back to the software's title; `added: {by, at}` as for the software | `404 software.not-found`; `400` for a malformed id |
| `GET /api/software/{id}/compilation-items` | An array of software cards in title order | `404 software.not-found`, `400` for a malformed id |

The rating and the votes: [voting.md](voting.md#rest).

`type` is one of `original`, `rerelease`, `adaptation`, `localization`, `bugfix`, `mod`, `crack`, `mia`, `corrupted`, `compilation`, `incomplete`, `demoversion`, `unknown`; `group` is one of `computers`, `storage`, `dos`, `sound`, `controls`, `expansion`.
