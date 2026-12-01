"""Validate the maintained QuietBox documentation without building Android."""
from pathlib import Path
import re
import sys
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / "Docs"
FOOTER = "---\n\n<sub>Made with ❤️ Hamid</sub>"
LINK = re.compile(r"!?\[[^\]\n]*\]\(<?([^\s)>]+)>?\)")
FENCE = re.compile(r"^```[^\n]*\n.*?^```[ \t]*$", re.MULTILINE | re.DOTALL)
REQUIRED_STORY_SECTIONS = {
    "## Main flow",
    "## Alternative flows",
    "## Failure scenarios",
    "## Acceptance criteria",
    "## Related components and tests",
}
REQUIRED_FEATURES = {
    "first-launch", "interactive-tutorial", "permissions", "default-sms", "inbox",
    "send-sms", "receive-sms", "drafts", "contacts", "multiple-numbers", "search",
    "cleanup", "spam-detection", "spam-candidate", "keyword-classification",
    "sender-classification", "persian-model", "model-feedback", "categories", "otp",
    "notifications", "notification-actions", "undo", "pinning", "unread", "calls",
    "backup-restore", "settings", "source-health", "app-update", "errors",
}


def validate() -> list[str]:
    errors = []
    pages = sorted(DOCS.rglob("*.md"))
    pages += [ROOT / name for name in ("README.md", "AGENTS.md", "CHANGELOG.md")]
    pages += sorted((ROOT / "training").rglob("README.md"))
    for page in pages:
        relative = page.relative_to(ROOT)
        if not page.is_file():
            errors.append(f"{relative}: required document missing")
            continue
        source = page.read_text(encoding="utf-8").rstrip()
        if not source.endswith(FOOTER):
            errors.append(f"{relative}: missing exact documentation footer")
        for raw in LINK.findall(FENCE.sub("", source)):
            target = urlsplit(raw)
            if target.scheme or target.netloc or not target.path:
                continue
            path = (page.parent / unquote(target.path)).resolve()
            if not path.is_relative_to(ROOT) or not path.exists():
                errors.append(f"{relative}: broken relative link {raw}")
        if page.parent == DOCS / "UserStories" and page.stem != "README":
            sections = set(source.splitlines())
            for section in sorted(REQUIRED_STORY_SECTIONS - sections):
                errors.append(f"{relative}: missing {section}")
            if not (DOCS / "SequenceDiagrams" / page.name).is_file():
                errors.append(f"{relative}: missing paired sequence diagram")
        if page.parent == DOCS / "SequenceDiagrams" and page.stem != "README":
            if "```mermaid\nsequenceDiagram\n" not in source:
                errors.append(f"{relative}: missing Mermaid sequence diagram")
            if not (DOCS / "UserStories" / page.name).is_file():
                errors.append(f"{relative}: missing paired user story")
    documented = {page.stem for page in (DOCS / "UserStories").glob("*.md")}
    for slug in sorted(REQUIRED_FEATURES - documented):
        errors.append(f"Docs/UserStories/{slug}.md: required feature missing")
    return errors


if __name__ == "__main__":
    failures = validate()
    if failures:
        print("\n".join(failures), file=sys.stderr)
        sys.exit(1)
    print("QuietBox documentation validation passed.")
