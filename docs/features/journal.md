# Journal

How the journal of actions is built ([domain/journal.md](../domain/journal.md)).

## Backend

- Module `journal`. `JournalEntry` is an aggregate root of its own, with no entities inside: who acted (`Actor`), the moment, the `JournalAction`, the subject and the target (`EntryRef`: an `EntryType` and the id) and the command itself. It is only ever added, through `JournalRepository.save`.
- Every command handler of `software`, `author`, `group`, `label`, `category` and `event` saves its journal entry after saving the entry it changed, in its transaction; the moment is `clock.instant()`, the same `now` it gives the entity. `ArchitectureTest.actionsOnEntriesAreJournaled` fails on a handler of those modules that does not depend on `JournalRepository` (event listeners and the reparsing of release files are left out).
- `JdbcJournalRepository` writes `journal_entry` (`at`, `user_id`, `action`, `subject_type`/`subject_id`, `target_type`/`target_id`, `parameters jsonb`). `CommandParameters` turns the command into JSON: its components by name without the actor; a value object as its value (a record of one component, a class with `value()`); an enum by its `code()`; ids and `java.time` as strings; collections as arrays; maps by keys; `ScreenshotImage` and `ReleaseArchiveUpload` as `{name, size}`.
- Subjects and targets: a release action and a release screenshot are done to the release and go to its software; a compo action is done to its event; a compo entry action is done to the event and goes to the entered software; label actions go to the owner or label they reach.
- `modified_at` of `software`, `software_release`, `person`, `group`, `label`, `category`, `event` is written by the entity: every mutating method takes `Instant now`; a release change sets the release's and the software's. Labels saved with their owner carry their own moment (`OwnLabel.modifiedAt`).
- `JdbcJournalReadRepository` reads the page for administrators (filter by `strpos` of the lowercased user name, by subject type; order `at DESC, id DESC`) with the titles of today, NULL once deleted, and the history of one entry (as subject or target).
- Fixture: `R__7_journal.sql` (Elite added and edited by the administrator).

## REST

| Call | Answer | Errors |
|---|---|---|
| `GET /api/journal?user=&type=&page=&size=` | page of `JournalEntryDto` (`at`, `user`, `action`, `subject`, `target`, `parameters`), administrators only | `401 auth.required`, `403 access.denied`, `400 journal.entry-type-unknown` |
| `GET /api/journal/{type}/{id}` | `HistoryLineDto[]` (`at`, `user`, `action`), anybody | `400 journal.entry-type-unknown`, `400` for a malformed id |

`JournalAction` and `JournalEntryType` are value sets of the contract.

## Frontend

- `features/journal/journal-list`: the table of `/management/journal` (tab Journal of management, `AdministratorRoute`), its search of a user and choice of a kind kept in the address, pages, links to the entries still there, the parameters of an action shown on demand as indented JSON.
- `features/journal/entry-history`: the History block at the bottom of the pages of software, releases, people, groups, labels and events and of the category editor, asked for once in view.
- The texts of actions are `journal.actions.*` in the table and `history.actions.*` on the page of an entry, which speaks of it as "the" entry.
