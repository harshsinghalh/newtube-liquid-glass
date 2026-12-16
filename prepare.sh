#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
git submodule update --init --recursive
if git -C MediaServiceCore apply --check ../integration/media.patch 2>/dev/null; then
    git -C MediaServiceCore apply --whitespace=nowarn ../integration/media.patch
else
    git -C MediaServiceCore apply --reverse --check ../integration/media.patch
fi
cp -R integration/yuno MediaServiceCore/youtubeapi/src/main/java/com/
