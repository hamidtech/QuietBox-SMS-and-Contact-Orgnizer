# Regression suite

| ID | Failure | Check |
| --- | --- | --- |
| R1 | Cleanup erases input | CI types a query in two chunks; host tests cover mixed text and decimal scripts. |
| R2 | Keyboard covers filter fields | Focus each field on a small display and reach Save with IME shown. |
| R3 | New SMS jumps the chat scroll | Inject SMS while reading older entries; jump to latest real SMS with scheduled entries present. |
| R4 | Reply gesture conflicts with scrolling | Swipe in both directions; cancel and check return; verify long-press Reply. |
| R5 | Operator label resolves the wrong address | Host tests cover allocation and preference; physical dual-SIM testing verifies counterparty identity. |
| R6 | Upgrade loses pins or settings | Follow the signed upgrade procedure; restart afterward. |
| R7 | Notification sender disappears or shade closes | Verify expanded header, read/delete/inline reply, and other alerts on two OEMs. |
| R8 | Weekly Spam review selects the wrong scope | Across multiple sender groups and a list longer than the viewport, try partial selection, Select all and Clear selection. Check the count, confirm/cancel, and leave candidates that arrive after selection unselected. |
| R9 | Weekly review cards hide the message or selection | With a long Persian/English sample, verify sender, full text, reason, timestamp, checkbox and selected state at narrow widths, large fonts, in light and dark themes, and with TalkBack. |
| R10 | Local spam learning clips its contents | Open from Spam & blocking, scroll an empty and a populated rule list at large font sizes in portrait and landscape, then use Back to return to Spam & blocking. |
| R11 | Local backup confuses export with restore | Verify separate action sections on a narrow display with the keyboard visible. Exercise configuration Save and Share, SMS-history Save, encrypted import and restore preview/cancel with a synthetic file. |

---

<sub>Made with ❤️ Hamid</sub>
