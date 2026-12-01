# Reply to one message

**Feature ID** `message-reply` · **Lifecycle** New in 2.7.0 preview · [Sequence diagram](../SequenceDiagrams/message-reply.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Connect a reply to the message it answers. |
| Preconditions | The conversation can send SMS to the current endpoint. |
| Trigger | Tap the message’s reply action or swipe either way when “Swipe to reply in chat” is enabled in Message settings. |

## Main flow

1. Select the original message and show a short quote in the composer.
2. Send an ordinary SMS with the new text and a readable excerpt of up to 48 characters.
3. Show a link when a single earlier message matches the excerpt at the same endpoint and the message is visible in the current view.

## Alternative flows

Dismiss the quote before sending. SMS apps without QuietBox show the readable quote as text.

## Failure scenarios

The original may be missing, deleted or repeated in the conversation. Show the quote without linking to a guessed original.

## Acceptance criteria

1. Button and swipe select the same source message.
2. Interactive links remain within the conversation and respect the exact endpoint.
3. Uncertain matches retain the quote without claiming a relationship.

## Related components and tests

- **Components** Conversation message actions, composer, SMS send and received message display.
- **Test targets** Unambiguous match, duplicate bodies, deleted source, ordinary SMS rendering, both swipe directions and disabling swipe. See [preview acceptance](../QA/Preview-Acceptance.md).

---

<sub>Made with ❤️ Hamid</sub>
