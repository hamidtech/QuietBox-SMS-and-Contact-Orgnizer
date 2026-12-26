# Reply to one message

**Feature ID** `message-reply` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/message-reply.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Connect a reply to the message it answers. |
| Preconditions | The conversation can send SMS to the current endpoint. |
| Trigger | Choose **Reply** in the long-press menu or swipe either way when **Swipe to reply in chat** is enabled. |

## Main flow

1. Select the original message and show a short quote in the composer. During a swipe, the bubble, reaction control and metadata move horizontally together. On release or cancellation, it returns to its original position, with motion when enabled.
2. Send an ordinary SMS with the new text and a readable excerpt of up to 48 characters from the first line.
3. Show an interactive quote when a single earlier message matches at the same endpoint. Tap the card to clear active chat filters, scroll to the original and briefly highlight it.

## Alternative flows

Dismiss the quote before sending. SMS apps without QuietBox show the readable quote as text. See [shared conversation controls](../UX/Shared-Controls-and-Conversation-Actions.md#quoted-replies) for card and navigation behavior.

## Failure scenarios

The original may be missing, deleted or repeated in the conversation. Show the quote without linking to a guessed original.

## Acceptance criteria

1. The long-press action and swipe select the same source message.
2. Interactive links remain within the conversation and respect the exact endpoint.
3. Uncertain matches retain the visible quote. Previously sent quotes using flattened excerpts remain eligible for unambiguous matching.
4. A vertical list scroll leaves the message unquoted. A cancelled horizontal swipe returns the full row to rest.

## Related components and tests

- **Components** Conversation message actions, composer, SMS send and received message display.
- **Test targets** Unambiguous match, duplicate bodies, deleted source, ordinary SMS rendering, both swipe directions and disabling swipe. See [acceptance scenarios](../QA/Preview-Acceptance.md).

## 3.2 acceptance (B04 / #109)

The ordinary Inbox preview recognizes a valid QuietBox reply and shows a reply arrow followed by its actual response text, rather than the transport quote prefix. Normal SMS remain unchanged. Verify a quoted reply and an ordinary message beginning with a greater-than sign; the sent SMS and in-chat quote stay unchanged. Device rendering and accessibility remain to be verified.

---

<sub>Made with ❤️ Hamid</sub>
