# LinkedText

`LinkedText` — plain text written by a person, such as a comment, shown as written with its web addresses as links.

- `text`: the text. Line breaks are kept, long words wrap anywhere, and every `http://` or `https://` address becomes a [TextLink](typography.md) to itself. Punctuation that ends a sentence right after an address is not part of it.
- The text is never read as markup: nothing in it but addresses becomes an element.
- Inline: put it inside a `Text` for its variant and tone.
