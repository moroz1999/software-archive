# Release Files

The optional downloadable archive of a release ([domain/software.md](../domain/software.md#releases)) is changed in the release form, offered on the release page and played in the emulator ([release-play.md](release-play.md)).

## Storage

- Files are stored byte for byte in `release-archives.storage-path` (`../upload/releases` from `backend/`) under internal UUIDs. The database keeps the UUID, original file name and size.
- A newly stored file is deleted if its database change rolls back. A replaced, removed, or cascade-deleted file is deleted only after the database change commits.
- Multipart files stay in server-managed temporary storage and are streamed to their permanent location.

## Parsed structure

- Adding, replacing or removing a release file, and moving its software to another platform, discard the parsed structure in the transaction of the change. After that change commits, the file is parsed from storage in a transaction of its own; a failure is logged and leaves the file waiting for its structure. Deleting the release removes the structure by cascade.
- One row represents the root file and every contained file or directory. Every row carries the release id for a direct lookup, while the parent id and position preserve the tree. Files carry their MD5 digest, size in bytes (an archive as packed, counted as it streams), executable flag and unreadable flag (only a root can have it); directories carry neither a digest, a size nor an executable flag. Rows parsed before sizes were kept have none until the file is parsed again.
- Executable extensions are fixed in code per platform, not edited by administrators. Extension matching is case-insensitive; Vector has `rom`, `com`, `r0m`, `vec` and `cas`; BK has `bin`, `ovl` and `gme`.
- ZIP, RAR and 7z are recognized by signature and can be nested in any combination. An executable is a leaf even when its bytes have an archive signature. The tree comes from archive metadata. Entry streams are read in archive order so solid archives can reuse their decoder state. Files are hashed as they stream, and an archive's bytes are buffered in memory for seeking.
- An unreadable archive at any level leaves only the root row with its digest and the unreadable flag. This includes corrupt archives and password-protected entries. A ZIP name that is not valid UTF-8 is read as CP866. A tree can contain up to ten archive levels and 500 MiB of total expanded contents. RAR dictionaries and 7z LZMA decoder memory each have a 128 MiB limit. The file itself remains available.
- Future disk and tape readers use the same tree contract but disable executable recognition for every descendant of the medium.

Existing files are deliberately reparsed only by the offline command:

```bash
docker compose --env-file .env.prod -f compose.prod.yaml run --rm backend reparse-release-files
```

The command runs without the web server or search worker and replaces every stored tree. A release whose file fails is logged with its id and the rest go on; the command ends with the counts and exits with 1 when any failed. It is optional: a file without a tree is shown as waiting for its structure. It is run after parser changes that should affect existing files.

## Content of one file

One file of the tree is given unpacked by its id. A file uploaded as it is, is the root of its tree and is given straight from storage; any other is unpacked on the fly through every archive above it, under the limits of parsing. Nothing unpacked is stored.

## Errors

- Files over 100 MB are refused beside the archive field with `422 release.archive-too-large`.
- A missing original name is refused with `422 release.archive-name-invalid`. Replacement and removal in the same request are refused with `422 release.archive-change-invalid`.
- A missing release archive download returns `404 release.archive-not-found`. Storage failures are system errors.

## REST

Creation and editing are documented with the rest of the release form in [release-editing.md](release-editing.md#rest). Release answers carry `archive: null` or `{fileName, size, url}`.

| Call | Answer | Errors |
|---|---|---|
| `GET /api/software/{id}/releases/{releaseId}/archive` | `application/octet-stream` attachment under the original file name | `404 release.archive-not-found`; `400` for malformed ids |
| `GET /api/software/{id}/releases/{releaseId}/files/{fileId}/content` | `application/octet-stream`: the bytes of the file, unpacked when it lies in an archive | `404 release.file-not-found` for an id that is no file of the release, a directory included; `404 release.archive-not-found` when the stored file is gone; `400` for malformed ids |
| `POST /api/software/{id}/releases/{releaseId}/files/reparse` | `204`; the file is parsed again within the request, by whoever may change the release | `401`/`403` by release rights, `404 release.archive-not-found` for a release without a file, `404 release.not-found` / `software.not-found`; storage failures are system errors |
| `GET /api/software/{id}/releases/{releaseId}/files` | `{root}`: `null` while the file waits for parsing, otherwise `{id, name, size, directory, executable, unreadable, children}` (`size` is `null` for a directory and for a row parsed before sizes were kept); an unreadable root has no children with recursive children in stored order | `404 release.not-found` for an unknown software or release, `404 release.archive-not-found` for a release without a file; `400` for malformed ids |
