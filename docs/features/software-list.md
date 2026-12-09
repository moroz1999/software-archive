# Software List

The software page ("Software" in the main menu, [main-menu.md](main-menu.md)) is the catalog of software ([domain/search.md](../domain/search.md#software-catalog)): a grid of cards, 30 to a page — full rows of one, two or three cards, as many as fit beside the categories — sorted by title whatever the case or by rating, of the platform chosen in the switch ([platform-switch.md](platform-switch.md)), gone through by categories and narrowed by a keyword, a year, a country with its city, and the platforms and hardware. It is read from the search index ([search.md](search.md)).

## Address

- `/software` — every category; `/software/category/{categoryId}` — the software of the category and its whole subtree.
- The rest is in the query: `q` the keyword, `year`, `country` (an id), `city` (an id, only with a country), `platforms` and `hardware` (codes joined by commas, as `platforms=bk,vector&hardware=ay8910`), `order=rating` for the order by rating, `page` counted from 1; what is not chosen and the first page are left out. Every filter is changed by going to its address, so a filter can be shared and the back button works.
- A query value that cannot be a filter is ignored. A category in the path that is not an id is the not found page; an id that no category has finds nothing.

## Page

- "Add software" next to the page title leads to adding software ([software-editing.md](software-editing.md)).
- The categories in a column on the left (above the rest on tablets and phones); beside them the filters, then the cards with the pages under them.

## Filters

- **Search** — a field over the cards. The keyword finds software by the beginning of the words of its title and alternative titles; it is looked for once the visitor stops typing for 300 ms, from the first page.
- **Year** and **Country** — selects with "Any year" and "Any country", each value with its count, as "1987 (2)"; years go in order, countries by count. Choosing a value goes to its first page and keeps the category and the other filters.
- **City** — a select with "Any city", locked until a country is chosen: the cities of that country with software, each with its count. Another country forgets the city.
- **Order** — a select of "By title" and "By rating" ([domain/search.md](../domain/search.md#software-catalog)); choosing goes to the first page and keeps the category and the filters.
- **Hardware** — a button that opens a window of checkboxes, one per value with its count, as "AY-3-8910 (1)", grouped in columns under the group names: "Platforms" first while the switch shows every platform, then the groups of the hardware in their fixed order ([domain/hardware.md](../domain/hardware.md)); a group with nothing to offer is left out. The hardware is named in the interface language. "Apply" goes to the first page of what is checked, "Reset" to the first page with none of it; closing the window otherwise, as by Escape, changes nothing. The button names what is chosen, as "Hardware: BK, AY-3-8910"; an item chosen that leaves nothing stays offered with 0, so it can be unchecked.

## Categories

The way through the catalog, not a filter ([domain/search.md](../domain/search.md#software-catalog)):
- "All categories", then the whole category tree, folded but for the path to the current category, which is unfolded and marked as current; a chevron unfolds or folds a category with subcategories. Beside each category, dimmed, the count of its software by the keyword and the filters, its subtree included; a category without any shows 0.
- A category leads to its first page, keeping the keyword and the filters. While another filter or page loads for more than 100 ms, the categories are shown but lead nowhere.

## Card

- A 4:3 picture slot with the screenshots of the card ([screenshots.md](screenshots.md#card)): pointing across it goes through them; the image placeholder when there are none.
- The whole card is one link to the software's page ([software-view.md](software-view.md)), named by the title; it holds nothing else interactive. Only the vote under it lies outside the link.
- The title in one line, cut with an ellipsis when too long.
- Under it, muted, who made the software on the left and the release year on the right, wrapping when they do not fit ([domain/software.md](../domain/software.md#card)); each is left out when unknown.
- Under them, outside the link, the vote on the software, the same as on its page and of the same size: the stars of the rating with the number of votes in their tooltip; a signed-in user gives their stars there, sees their own vote as a number beside them and withdraws it with the cross ([voting.md](voting.md)). The same vote is on every card of software: on the home page, in the search, on the pages of people, groups and labels.

## Loading and errors

- Entering the catalog preloads its page of the address with the category tree, the countries, the cities of the chosen country and the platforms ([data-loading.md](../data-loading.md)): within 300 ms the page appears with them, otherwise with card skeletons in the same grid.
- Another filter, category or page loads with the current cards kept under a spinner; the selects, chips and pages are locked until it arrives. The search field never is, so typing goes on.
- When nothing matches: "Nothing found." in place of the grid.
- A failed read, as with the search index down, is a system error and goes to the error dialog ([error-handling.md](../error-handling.md)); no cards are shown.

## REST

`GET /api/software?q={keyword}&platform={code}&year={year}&category={categoryId}&country={countryId}&city={cityId}&platforms={codes}&hardware={codes}&order={title|rating}&page={n}&size={size}` — every parameter optional, the order by title without one; a blank keyword is none; `platforms` and `hardware` are codes joined by commas; 30 software a page unless `size` is given. Hardware is named in the language of `Accept-Language`.

- `content` — the page of software (`id`, `title`, `releaseDate` as a year (`1987`), an ISO day or `null`, `screenshots` of the card as `[{id, url}]`, `madeBy` — the names of who made it, in their order; `rating` and `votesAmount`, 0 and 0 for software nobody voted on); `page` — `size`, `number`, `totalElements`, `totalPages`.
- `facets` — `years`, `countries`, `cities`, `platforms`: the values of each filter, `{value, count}`; `hardware`: `{value, name, group, groupName, count}`, by the order of the groups then by name, a group shown under its `groupName`, a chosen code no software has any more with count 0. Each is counted over the whole result in the category. The values of a chosen filter are counted without its own condition. `categories` — `{value, count}` of every category with software in the result, counted with its subtree over the whole tree, without the condition of the current category.
- 400 for an unknown order (`catalog.order-invalid`), a code that is no platform of the archive (`platform.unknown`), an invalid hardware code (`hardware.code-invalid`), or a year, category, country or city that is not a number or an id.
