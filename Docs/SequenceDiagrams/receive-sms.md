# Receive SMS

[User story](../UserStories/receive-sms.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant OS as Android telephony
    participant Receiver as SmsIncomingReceiver
    participant Provider as SMS Provider
    participant Repo as QuietBoxRepository
    OS->>Receiver: Deliver SMS parts
    Receiver->>Provider: Insert incoming message
    Receiver->>Repo: Attempt bounded classification
    alt Classification available
        Receiver->>Repo: Index real classification if possible
    else Classification unavailable
        Note over Receiver,Repo: Keep SMS unread without synthetic classification
    end
    Receiver->>Repo: Resolve notification policy
    alt Regular notification completes
        Repo->>OS: Notify if eligible
    else Regular notification fails
        Receiver->>Receiver: Check classification and known mute
        opt Eligible, access available and no prior alert
            Receiver->>OS: Post generic notice without SMS content
        end
    end
    Note over Receiver,Repo: Later sync reconciles unindexed SMS
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
