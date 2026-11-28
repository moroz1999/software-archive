# Comments — implementation

Domain rules: [../domain/comments.md](../domain/comments.md).

## Backend

- The `comment` module. The aggregate `Comment` holds its `CommentTarget` (`CommentTargetType` with the id, made only from the typed id of its kind), the parent comment of a reply, the author, `CommentText` (2–5000 characters after stripping, `comment.text-invalid`) and the time posted. A reply takes the target of its parent.
- `EditWindow` (`comments.edit-window`, 2 hours) decides who may change a comment: the author edits and deletes while it is open; `Actor.mayModerateComments()` — moderators and administrators — deletes at any time. Others get `CommentNotYoursException` (`403 comment.not-yours`), the author past the window `CommentEditTimeOverException` (`422 comment.edit-time-over`).
- Storage: the table `comment` with one nullable foreign key per kind of entry (`software_id`, `release_id`, `person_id`, `group_id`, `label_id`), exactly one of them set (`CHECK num_nonnulls(...) = 1`), each `ON DELETE CASCADE`, so deleting an entry deletes its discussion; `parent_id` cascades too, so deleting a comment deletes its replies. Commands lock the comment (`FOR UPDATE`) and check the entry exists (`FOR SHARE`).
- `MoveLabelCommentsHandler` answers `LabelReplacedByAuthor`, `LabelReplacedByGroup` and `LabelMergedIntoLabel` in the same transaction, before the label is deleted, moving its comments to the one taking it in.
- Reads: `ListCommentsHandler` builds the tree from the rows of one entry ordered by time posted, with `mayEdit` and `mayDelete` for the reader; `ListLatestCommentsHandler` pages every comment newest first, with the title of what it is about (a release by its own title, else its software's; a person and a group by the main name).
- Fixtures: `R__5_comments.sql` — a discussion on Elite (a comment of `Member`, a reply of `Moderator`, a reply of `Admin` to that, a fresh comment of `Member` still in its window), one comment on a person and one on a group.

## REST

`{entries}` is `software`, `releases`, `authors`, `groups` or `labels`.

| Call | Answer | Errors |
|---|---|---|
| `GET /api/{entries}/{id}/comments` | `[{id, author, postedAt, text, mayEdit, mayDelete, replies: [...]}]`, the tree, each level in the order posted; `author` the user name | `404 {entry}.not-found`; `400` for a malformed id |
| `POST /api/{entries}/{id}/comments` `{text}` | `201` with `Location: /api/comments/{id}` and `{id}` | `401 auth.required`; `400 comment.text-invalid`; `404 {entry}.not-found` |
| `POST /api/comments/{id}/replies` `{text}` | `201` as above | `401`; `400 comment.text-invalid`; `404 comment.not-found` |
| `PUT /api/comments/{id}` `{text}` | `204` | `401`; `400 comment.text-invalid`; `403 comment.not-yours`; `404 comment.not-found`; `422 comment.edit-time-over` |
| `DELETE /api/comments/{id}` | `204`, the replies deleted with it | `401`; `403 comment.not-yours`; `404 comment.not-found`; `422 comment.edit-time-over` |
| `GET /api/comments?page={n}` | a page of `{id, author, postedAt, text, target: {type, id, title, softwareId}}`, 20 by default, newest first; `type` a `CommentTargetType` code; `softwareId` the software of a release, else `null` | — |

## Frontend

- `entities/comments`: `CommentPanel` (author, time posted to the minute, the text in [LinkedText](../design-system/linked-text.md), the actions; `about` over it, `editor` in place of the text) and `CommentsSkeleton`, shared by the discussion and the latest comments; `COMMENTS_QUERY_KEY`, the start of every comment query, so a change invalidates the discussions and the latest comments together.
- `features/comment/thread`: `CommentThreadProvider` (the target, `enabled` once the block comes into view, whether the reader may comment) + `CommentThread`, the block "Comments" at the bottom of the pages of software, a release, a person, a group and a label, after the votes on software. Each comment is a list item `id="comment-{id}"`, its replies indented under it. "Add a comment" opens the form over the list; "Reply" opens one under the comment; "Edit" puts it in place of the text; "Delete" asks in a `ConfirmDialog`. `CommentFormProvider` checks the length before sending and shows refusals of the archive (`comment.edit-time-over`, `comment.not-yours`, a sign-in) inside the form, `DeleteCommentProvider` inside the dialog; system errors go to the error dialog.
- `features/comment/latest` + `pages/comments`: the page `/comments` in the main menu, preloaded ([data-loading.md](../data-loading.md)); `?page=` counts from 1, another page loads under a spinner. Each comment leads to `{page of the entry}#comment-{id}`.
