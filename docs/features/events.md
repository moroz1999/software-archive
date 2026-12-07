# Events

The catalog of demoparties and competitions at `/events`, the page of an event with the results of all its compos, their editing, and the competition results on a work's page ([domain/events.md](../domain/events.md)).

## Catalog

- The main menu leads here ([main-menu.md](main-menu.md)). The heading is "Events", with "Add event" next to it for administrators.
- Over the table: Year ("All years", then every year that has events, the latest first), Kind ("All kinds", Demoparty, Competition) and Order ("Newest first", "By title"). They live in the address (`?year=2023&kind=competition&order=title`), so an address is shared and Back works; the first page, no filter and the newest-first order are left out.
- A table of Title (leading to the event), Dates and Place, 50 events a page, with pages under it. The newest first is by the catalog year, then by the start or the end; events of no date come last.
- Dates read as recorded: "24 August 2024 – 25 August 2024", one day once ("1 May 2024"), a year alone ("1995"), a year with the day it ended ("1999 – 2 January 2000"), "Date unknown" for none.
- Place is the primary venue ("Helsinki, Finland"), "Online" for an online event, "Venue unknown" otherwise. Geography is named in the interface language.
- "No events are recorded yet." when the filter finds none. The platform switch changes nothing here: events have no platform.

## Event page

- At `/events/{id}`. Breadcrumbs: Events, then the title. Administrators get "Edit event" and "Add compo" next to the heading.
- Under the heading: Kind, Dates (as in the catalog), Place — every venue, the primary one first, "City, Country; Country" — or "Online", the website as a link, and the description line by line.
- Then every compo in title order, a section of its own (anchor `#compo-{compoId}`): its official title, its type beside it, "Edit compo" for administrators, and its works as the cards of the catalog, by place, ties by title, works without a place last. Each card shows the place — the first three marked gold, silver and bronze beside the number, each mark named for assistive technology — or "No place recorded", and the notes. "No entries are recorded yet." for a compo without any; "No compos are recorded yet." for an event without compos.
- A compo has no page of its own: `compoPath` leads to its section, and the page scrolls to it once the compos are shown. The platform switch changes nothing: every work is shown.

## Editing

- "Add event" (`/events/new`) and "Edit event" (`/events/{id}/edit`) share one form: Title, Kind, Format ("Not specified", Physical, Online), Start date, End date, Year, Website, Description and Venues. Year is offered only while the start date is empty; once there is one, it shows the start's year. Venues are locked for an online event.
- Checked before sending: a title, a year of four digits, an end not before the start nor the year, a website starting with http:// or https://, a country for every venue. Saving an online event that still has venues asks first: "An online event has no venues. Remove its 1 location and save?" — "Remove and save" sends it without them, "Cancel" sends nothing.
- "Delete" on the editing asks "Delete “{title}” from the archive?"; an event with compos stays: "The event still has compos: delete them first." Deleting opens the catalog.
- "Add compo" (`/events/{id}/compos/new`) and "Edit compo" (`/events/{id}/compos/{compoId}/edit`) ask for Title, Type ("Not specified" or one of the 32 types) and Results source. Adding or saving opens the compo's section on the event page. The section links to editing, where its works are entered. Editing breadcrumbs lead through Events, the event and the compo's section to Editing. "Delete" asks for confirmation. A compo with entries stays and the dialog explains that its entries must be removed first. Deleting opens the event.
- Under the form of the editing, "Results": a table of Place, Work (leading to it), Platform and Notes, 100 entries a page, ranked as on the event page, "—" for no place. "Add entry" opens a dialog of Work — found by its title across every platform, each named "Title — Platform" —, Place (empty for none, else 1 or more) and Notes. Each entry has "Edit" (its place and notes; its work stays) and "Remove", which asks "Remove “{work}” from the results of “{compo}”?". The entries, the event page and the work's results load again after a change.
- A refusal is shown where it happened: under the field it names ("This work is entered in the compo already.", "The work is not in the archive any more. Reload and try again.", "The end cannot be before the start."), else at the top of the form or inside the dialog; "Only an administrator may change events." for anyone else.

## On a work's page

"Competition results", below the releases: every event the work took part in, the newest first, leading to the event, with its dates; under it each compo, leading to its section on the event page, with the place — marked as on the event page — or "No place recorded", and the notes. Left out for a work that entered no compo ([software-view.md](software-view.md)).

## Loading and errors

- The catalog preloads its page and its years; the event page its header and its compos with their works; the editing of a compo the compo and the page of its entries; the forms their event or compo and the countries ([data-loading.md](../data-loading.md)). Within the window they appear filled, otherwise with skeletons shaped like their tables, headers and cards.
- Another filter or page keeps the shown rows under a spinner, the controls locked.
- A work's results are asked for once they come near the viewport. They are usually empty, so nothing stands in for them while they load.
- An unknown event or compo, a compo under another event, and an id that cannot be one show the not found page; a malformed id is never sent. System errors go to the error dialog with Retry ([error-handling.md](../error-handling.md)).

## REST

| Call | Answer | Errors |
|---|---|---|
| `GET /api/events?page&size&year&kind&order` | a page of `{id, title, kind, format, startDate, endDate, year, place: {countryId, country, cityId, city} \| null}`, 50 by default; `order` is `date` (default) or `title` | `400` for an unknown kind or order |
| `GET /api/events/years` | `[{year, events}]`, the latest first | |
| `GET /api/events/{id}` | `{id, title, kind, format, startDate, endDate, year, description, website, locations: [{countryId, country, cityId, city, primary}], canChange}` | `404 event.not-found` |
| `GET /api/events/{id}/results` | `[{id, title, type, entries: [{id, place, notes, software}]}]`, the compos by title, the entries by place, the unplaced last; `software` is the card of the catalog (`SoftwareListItemDto`) | `404 event.not-found` |
| `POST /api/events` | `201`, `Location`, `{id}` | `403`, `400 event.kind-unknown`, `event.format-unknown`, `event.website-invalid`, `event.year-with-start-date`; `422 event.dates-reversed` (`endDate`), `event.online-has-locations` (`locations`), `location.unknown`, `location.primary-one` |
| `PUT /api/events/{id}` | `204` | as adding, and `404 event.not-found` |
| `DELETE /api/events/{id}` | `204` | `403`, `404 event.not-found`, `422 event.has-compos` |
| `GET /api/events/{id}/compos/{compoId}` | `{id, title, type, resultsUrl, event: {id, title}, canChange}` | `404 compo.not-found` |
| `GET /api/events/{id}/compos/{compoId}/entries?page&size` | a page of `{id, place, software: {id, title, platform}, notes}`, 100 by default | `404 compo.not-found` |
| `POST /api/events/{id}/compos` | `201`, `Location`, `{id}` | `403`, `404 event.not-found`, `400 compo.type-unknown`, `compo.results-url-invalid` |
| `PUT /api/events/{id}/compos/{compoId}` | `204` | as adding, and `404 compo.not-found` |
| `DELETE /api/events/{id}/compos/{compoId}` | `204` | `403`, `404 compo.not-found`, `422 compo.has-entries` |
| `POST /api/events/{id}/compos/{compoId}/entries` | `{software, place, notes}` → `201`, `Location`, `{id}` | `403`, `404 compo.not-found`, `400 compo.place-invalid`, `409 compo.entry-duplicate` (`software`), `422 compo.software-unknown` (`software`) |
| `PUT /api/events/{id}/compos/{compoId}/entries/{entryId}` | `{place, notes}` → `204` | `403`, `404 compo.entry-not-found`, `400 compo.place-invalid` |
| `DELETE /api/events/{id}/compos/{compoId}/entries/{entryId}` | `204` | `403`, `404 compo.entry-not-found` |
| `GET /api/software/{id}/compo-entries` | `[{event: {id, title, startDate, endDate, year}, entries: [{id, compo: {id, title}, place, notes}]}]`, the newest event first | `404 software.not-found` |

`kind` is `demoparty` or `competition`; `format` `physical`, `online` or `null`; dates are ISO days, `null` when not known; `type` a code of ZXArt (`intro256`, `2d_demo`, …), `general` or `null`. A platform is named in the language of the request. `GET /api/software/lookup` gives every work found with the name of its platform, `{items: [{id, title, platform}]}`. The `keep-events` ability of `GET /api/auth/me` tells the interface who may change events.
