# Functional test cases

| ID | Scenario | Expected |
| --- | --- | --- |
| F1 | Deny/grant SMS and Contacts permissions; switch default SMS role | Clear recovery. SMS writes require the role. |
| F2 | Receive, send, retry on alternate SIM, schedule and cancel | Correct address, SIM, provider state and status. |
| F3 | Search, apply a rule, block, delete and Undo | Current selection and criteria govern effects. |
| F4 | Pick a multi-number contact in Android, then enter an unsaved number | Exact selected and manual destinations remain available. |
| F5 | Save and restore drafts and backups | Drafts and supported backup fields survive. |
| F6 | Focus, contact review, classifier feedback and offline filter refresh | Local features work; network failure is recoverable. |
| F7 | Read, delete or reply in notification shade | Correct SMS changes; unrelated alerts remain; no app Activity starts. |

---

<sub>Made with ❤️ Hamid</sub>
