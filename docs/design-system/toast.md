# Toast

`ToastProvider` and `useToast()` — short messages at the foot of the screen about an action that has no place of its own on the page, such as a screenshot taken in the emulator window.

- `ToastProvider` is mounted once by `App`; `useToast().show(message, tone?)` tells a message for four seconds. Several stand one above the other, the newest last.
- `tone="error"` tells a refusal: it is an `alert`, announced at once; any other message is a `status`.
- The messages are a manual popover in the top layer, raised anew with every message, so they stand above any `Dialog` and a full screen opened before them.
- A business error of a form or a dialog stays inline ([error-handling.md](../error-handling.md)); a toast is for what happens away from them.
