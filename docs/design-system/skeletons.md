# Skeletons

`Skeleton` — a bone: a placeholder block hidden from assistive technology, with a shimmer sweeping over it.

- It is a building block: every data-driven component gets a concrete skeleton of its own layout (e.g. `SoftwareCardSkeleton`), built from the same layout components as the real one, so content replaces the skeleton without jumps.
- The concrete skeleton sizes its bones (width, height, aspect ratio) through `className` with its own component variables.
- `animated` (default on) — the shimmer; `inline` — sits in a line of text.
- Bones outside the viewport are not painted, so long skeleton lists cost nothing off screen.
- The shimmer stops under `prefers-reduced-motion`.

`TextSkeleton` — a line of text while it loads: a bone in a line of the same typography `variant`, so it is exactly as high as the text. `variant="inherit"` sits in text already styled, such as a table cell or the title of a page. `width` is about as long as the text: `xs` a number, `sm` a word, `md` (default) a name, `lg` a phrase, `full` the whole line.

Components that skeletons are built from have bones of their own next to them: `ButtonSkeleton`, `ChipSkeleton`, `RatingStarsSkeleton`, `BreadcrumbsSkeleton`, `TableSkeleton`, `TreeSkeleton`, `FileUploadSkeleton`, `ScreenshotGallerySkeleton` and the [form](form.md) ones. A concrete skeleton is put together from these, and has bones of its own only for what none of them is.
