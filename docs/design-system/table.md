# Table

`Table` — rows of data under named columns, rows edge to edge; it scrolls sideways when wider than its place.

- Built from `TableHead`, `TableBody`, `TableRow`, `TableHeaderCell`, `TableCell`; `label` names the table, `align` places a cell's content.
- `fixed` lays the columns out by the widths their header cells set (`className` of `TableHeaderCell`), not by their content: a skeleton under the same header lines up with the data that replaces it.
- `tone="warning"` highlights a row. Include visible text explaining the warning so readers can identify the issue without relying on color.
- A column that sorts gets `sort` (how the rows are sorted by it now) and `onSort`: its name becomes a button with an arrow, the order told by `aria-sort`. The rows are sorted by whoever owns them.
- `TableIndent` — the depth of a row of a tree shown as a table, before the content of its first cell: a dashed rule for each level above the row, hidden from assistive technology, nothing at the top level.
- `TableSkeleton` — a table while it loads: `columns` and `rows` of bones, the names of the columns among them; `action` is the bone of what stands in a last column without a name.
