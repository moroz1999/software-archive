# Manuals

How the manuals of software are kept, uploaded and given out ([domain/software.md](../domain/software.md#manuals)).

## Storage

- The files are in the folder `manuals.storage-path` (`../upload/manuals` from the folder the backend runs in, so `upload/manuals` at the root of the repository, ignored by git; `/data/upload/manuals` in production), each named by its manual's id. The database keeps which manuals there are (`software_manual`): their order, format, the name of the original file and its size. The folder is business data like the database, backed up with it ([local-dev.md](../local-dev.md)).
- The files follow the transaction of the change, as screenshots and release archives do (`TransactionalFileFolder`): a file stored by a change that rolls back is deleted at once; a discarded file is deleted only after its change commits. Deleting a manual or software tells which manuals are gone with a domain event (`ManualsDiscarded`), whose listener discards their files.
- The format is told by the first bytes of the file (`FileSignature`, shared with screenshots, remote pictures and release archives); only a DOCX, which is a ZIP inside, and a text, which has no signature, are told by the extension of the name as well (`ManualUpload`). An upload never sits in memory whole: it is streamed from the temporary file of the request to the folder.
- An id is unique; the order is a position per software, and the uniqueness of ids is checked only at the end of a transaction, so reordering may move ids between positions.
- A change of the manuals sets the moment software was last changed and is journaled (`manuals.add`, `manuals.reorder`, `manuals.delete`, [journal.md](journal.md)); it changes nothing the search or the card shows, so the search index is not touched.
- The fixtures profile copies the fixture manuals from `db/fixtures/manuals` into the folder on start, leaving files already there alone ([testing.md](../testing.md#fixtures)).

## REST

| Endpoint | Returns | Errors |
|---|---|---|
| `GET /api/software/{id}/manuals` | `[{id, fileName, format, size, url}]` in their order; `format` one of `ManualFormat` | `404 software.not-found` |
| `POST /api/software/{id}/manuals` (multipart `files`) | `201` with the manuals added | `401`, `403`, `404 software.not-found`, `422 manual.format-unsupported` / `manual.too-large` (field `files`): none is added |
| `PUT /api/software/{id}/manuals/order` `{order: [id…]}` | `204` | `401`, `403`, `404`, `409 manual.order-outdated` when the ids are not those there are |
| `DELETE /api/software/{id}/manuals/{manualId}` | `204` | `401`, `403`, `404 software.not-found` / `manual.not-found` |
| `GET /api/manuals/{id}` | the file under its original name: a PDF (`application/pdf`) and a text (`text/plain`) inline, any other as an attachment (`application/octet-stream`) | `404 manual.not-found` |

## Pages

- The software page shows "Manuals and instructions" after the galleries, asked for once the block comes into view and holding no place till then; each manual is a link under its original name with its format and size; a PDF and a text open in a new tab, any other is downloaded ([software-view.md](software-view.md)).
- The editing page has the same block below the galleries, with "Move up", "Move down" and "Delete" (confirmed) by each manual and "Add manuals", which takes several files at once. The browser checks only the size; the server tells the format ([software-editing.md](software-editing.md)).
- The assistant adds manuals from the files of another site with `add_manuals` and deletes one with `delete_manual` ([ai-assistant.md](ai-assistant.md)).
- The public API gives the manuals of software with where to download them ([public-api.md](public-api.md)).
