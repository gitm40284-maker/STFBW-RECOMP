#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "$0")/.." && pwd)"
work_dir="$(mktemp -d "${TMPDIR:-/tmp}/stfbw-build.XXXXXXXX")"
trap 'rm -rf "$work_dir"' EXIT

# Keep the source revision fixed so the patch and bundled Winlator assets match.
winlator_revision=f8a211ce7fd776de9a2642b45d166016876eaa86
git -C "$work_dir" init -q
git -C "$work_dir" remote add origin https://github.com/brunodev85/winlator-app.git
git -C "$work_dir" fetch --depth 1 origin "$winlator_revision"
git -C "$work_dir" checkout -q --detach FETCH_HEAD
git -C "$work_dir" apply --check "$repo_root/patches/winlator.patch"
git -C "$work_dir" apply "$repo_root/patches/winlator.patch"
cp "$repo_root/patches/GameLauncherActivity.java" "$work_dir/app/src/main/java/com/winlator/"
(
    cd "$work_dir"
    bash ./gradlew --no-daemon assembleDebug
)
mkdir -p "$repo_root/build"
cp "$work_dir/app/build/outputs/apk/debug/app-debug.apk" "$repo_root/build/south-park-launcher-debug.apk"
printf 'APK: %s\n' "$repo_root/build/south-park-launcher-debug.apk"
