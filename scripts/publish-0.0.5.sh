#!/usr/bin/env bash
set -euo pipefail
tag=v0.0.5
filename=patches-0.0.5.mpp
staged="release-staging/$filename"
# This script is intentionally main-only and workflow-dispatch-only.
[[ "${GITHUB_EVENT_NAME:-}" == workflow_dispatch && "${GITHUB_REF:-}" == refs/heads/main ]]
jq -e '.inputs.publish == "true" or .inputs.publish == true' "$GITHUB_EVENT_PATH" >/dev/null
[[ "$(git rev-parse HEAD)" == "$GITHUB_SHA" ]]
git fetch origin main
[[ "$(git rev-parse origin/main)" == "$GITHUB_SHA" ]]
(cd release-staging && sha256sum -c ../release-metadata/SHA256SUMS)
python3 tests/verify_android_bundle.py "$staged" 0.0.5
jq -e '.version=="0.0.5" and (.patches|length)==15 and ([.patches[].default]|all)' release-metadata/patches-list.json >/dev/null
digest="$(sha256sum "$staged" | cut -d' ' -f1)"
# Never replace a public asset or an existing tag. A partially completed draft
# is left intact for explicit maintainer review rather than silently overwritten.
if gh release view "$tag" >/dev/null 2>&1 || git ls-remote --exit-code --tags origin "refs/tags/$tag" >/dev/null 2>&1; then
  echo "Release/tag already exists; refusing to overwrite." >&2
  exit 1
fi
cp docs/releases/0.0.5.md "$RUNNER_TEMP/release-notes.md"
printf '\n**Bundle SHA-256:** `%s`\n' "$digest" >> "$RUNNER_TEMP/release-notes.md"
gh release create "$tag" "$staged" --target "$GITHUB_SHA" --title "Blinkit 0.0.5" --notes-file "$RUNNER_TEMP/release-notes.md" --draft
mkdir -p "$RUNNER_TEMP/release-check"
gh release download "$tag" --pattern "$filename" --dir "$RUNNER_TEMP/release-check"
echo "$digest  $RUNNER_TEMP/release-check/$filename" | sha256sum -c -
python3 tests/verify_android_bundle.py "$RUNNER_TEMP/release-check/$filename" 0.0.5
git fetch origin main
[[ "$(git rev-parse origin/main)" == "$GITHUB_SHA" ]]
gh release edit "$tag" --draft=false --prerelease=false --latest
gh release view "$tag" --json name,tagName,isDraft,isPrerelease,assets,url,publishedAt > "$RUNNER_TEMP/published.json"
jq -e '.tagName=="v0.0.5" and (.isDraft|not) and (.isPrerelease|not) and (.assets|length)==1 and .assets[0].name=="patches-0.0.5.mpp"' "$RUNNER_TEMP/published.json" >/dev/null
curl --fail --location --retry 3 --silent --show-error "https://github.com/$GITHUB_REPOSITORY/releases/download/$tag/$filename" -o "$RUNNER_TEMP/public-$filename"
echo "$digest  $RUNNER_TEMP/public-$filename" | sha256sum -c -
cp release-metadata/{patches-list.json,PATCHES.md,README.md} .
python3 - "$RUNNER_TEMP/published.json" <<'PY'
import json,sys
from pathlib import Path
release=json.load(open(sys.argv[1]))
metadata={"created_at":release["publishedAt"].removesuffix("Z"),"description":Path("docs/releases/0.0.5.md").read_text(),"download_url":release["assets"][0]["url"],"signature_download_url":"","version":"0.0.5"}
assert metadata["download_url"].endswith("/v0.0.5/patches-0.0.5.mpp")
Path("patches-bundle.json").write_text(json.dumps(metadata,indent=2)+"\n")
readme=Path("README.md")
readme.write_text(readme.read_text().replace("The v0.0.5 release candidate adds **Fix maps** (15 patches total). The public source remains v0.0.4 until publication.\n\n",""))
guide=Path("docs/user-guide.md")
guide.write_text(guide.read_text().replace("All 15 patches in the v0.0.5 candidate are selected by default. The published v0.0.4 source still contains 14 patches until the next release is approved.","All 15 patches in v0.0.5 are selected by default."))
PY
git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git add patches-list.json patches-bundle.json PATCHES.md README.md docs/user-guide.md
git commit -m "chore: publish Blinkit 0.0.5 source metadata [skip ci]"
git push origin HEAD:main
