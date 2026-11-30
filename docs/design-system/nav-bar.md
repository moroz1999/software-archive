# NavBar

`NavBar` holds the archive's branding on the left and controls on the right. Section links are centered in the space between them. The bar is always one row.

- Below 1320px the links leave the bar: a menu button before the branding opens them in a modal [Drawer](drawer.md) at the left, named like the navigation, the current section marked. Choosing a section, even the current one, closes it; so do its cross, its backdrop and Escape.
- `actions` stay in the bar at every width. `secondaryActions` stand before them and move into the panel, under the links, below 768px, where they fit beside the menu button no more.

`NavBarLink` — a section of the bar (`href`). It is marked as current (`aria-current="page"`) on its address and on every address below it; `end` limits that to its own address (the home page).
