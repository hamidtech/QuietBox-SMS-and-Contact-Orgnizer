"""Print whether Android checks are needed for a GitHub Actions event."""
import json
import os
import subprocess


def documentation_path(path: bytes) -> bool:
    return (
        path.startswith(b"Docs/")
        or path in {
            b".github/scripts/validate-docs.py",
            b".github/workflows/docs.yml",
            b"AGENTS.md",
            b"CHANGELOG.md",
            b"LICENSE",
            b"README.md",
            b"training/persian_sms/README.md",
        }
        or path.startswith(b".codex/agents/") and path.endswith(b".toml")
    )


def android_build_needed() -> bool:
    with open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8") as event_file:
        event = json.load(event_file)
    if os.environ["GITHUB_EVENT_NAME"] == "pull_request":
        base = event["pull_request"]["base"]["sha"]
        head = event["pull_request"]["head"]["sha"]
        revisions = f"{base}...{head}"
    elif os.environ["GITHUB_EVENT_NAME"] == "push":
        base, head = event["before"], event["after"]
        revisions = f"{base}..{head}"
    else:
        return True

    try:
        changes = subprocess.check_output(
            ["git", "diff", "--name-only", "--no-renames", "-z", revisions, "--"],
            stderr=subprocess.DEVNULL,
        ).split(b"\0")
    except subprocess.CalledProcessError:
        return True
    paths = [path for path in changes if path]
    return not paths or not all(documentation_path(path) for path in paths)


if __name__ == "__main__":
    print(f"needed={str(android_build_needed()).lower()}")
