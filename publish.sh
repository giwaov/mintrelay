set -euo pipefail
if [ -f .testing-preview ]; then exit 0; fi
tag="preview-${GITHUB_RUN_NUMBER}-${GITHUB_RUN_ATTEMPT}"
gh release create "$tag" --target "$GITHUB_SHA" --title "MintRelay · Android test build $GITHUB_RUN_NUMBER" \
 --notes "Debug APK for evaluation. Only use a test wallet. Debug certificates may differ between builds. Verify MintRelay.sha256 before installation." \
 MintRelay.apk MintRelay.sha256 evidence/0*.png
