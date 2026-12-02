#!/usr/bin/env bash
set -euo pipefail

project="$(git -C "$(dirname "${BASH_SOURCE[0]}")" rev-parse --show-toplevel)"
git_dir="$(git -C "$project" rev-parse --absolute-git-dir)"
revision=d48a5e16b556d0f8b6cc41bca851fb9d1579c978
checkout="$git_dir/quietbox-play-compliance/$revision"
guard="$checkout/agent-os/hooks/app-store-compliance-guard.sh"

case "${1:-scan}" in
  install)
    if [[ ! -f "$guard" ]]; then
      mkdir -p "$(dirname "$checkout")"
      staging="$(mktemp -d "$(dirname "$checkout")/install.XXXXXX")"
      trap 'rm -rf -- "$staging"' EXIT
      git -C "$staging" init -q
      git -C "$staging" fetch --depth=1 https://github.com/mjmirza/app-store-compliance.git "$revision"
      git -C "$staging" checkout -q --detach "$revision"
      mv -T "$staging" "$checkout"
    fi
    printf 'Installed App Store Compliance guard at %s\n' "$checkout"
    ;;
  scan)
    if [[ ! -f "$guard" ]]; then
      printf 'Run bash tools/play-compliance.sh install first.\n' >&2
      exit 1
    fi
    exec bash "$guard" "$project"
    ;;
  hook)
    # Codex supplies its event JSON on stdin. The guard decides what to scan.
    [[ -f "$guard" ]] || exit 0
    exec bash "$guard"
    ;;
  *)
    printf 'Usage: bash tools/play-compliance.sh [install|scan|hook]\n' >&2
    exit 64
    ;;
esac
