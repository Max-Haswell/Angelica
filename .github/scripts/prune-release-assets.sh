#!/usr/bin/env bash
set -euo pipefail

: "${REPO:?REPO required}"
: "${TAG:?TAG required}"

# This fork publishes exactly one file per release: Angelica-<tag>.jar (e.g.
# Angelica-v36.jar). The internal mod version differs: it is the tag without the
# v prefix padded to X.Y.Z (v36 -> 36.0.0, see gradle/mod-version.gradle.kts), so
# the built main jar is angelica-36.0.0.jar. The upstream release workflow also
# uploads the -api/-dev/-sources/-predowngrade variants; rename the main jar and
# delete the rest.
internal="${TAG#v}"
dots=$(printf '%s' "$internal" | tr -cd '.' | wc -c)
if [ "$dots" -eq 0 ]; then
  internal="${internal}.0.0"
elif [ "$dots" -eq 1 ]; then
  internal="${internal}.0"
fi
main_dst="Angelica-${TAG}.jar"

assets=$(gh api "repos/${REPO}/releases/tags/${TAG}" --jq '.assets[] | [.id, .name] | @tsv')

found_main=0
main_src=""
while IFS=$'\t' read -r _id name; do
  if [ "$name" = "angelica-${internal}.jar" ]; then
    found_main=1
    main_src="angelica-${internal}.jar"
    break
  elif [ "$name" = "angelica-${TAG}.jar" ]; then
    found_main=1
    main_src="angelica-${TAG}.jar"
  fi
done <<<"$assets"

if [ "$found_main" -ne 1 ]; then
  echo "Main asset angelica-${internal}.jar not found in release ${TAG} of ${REPO}; refusing to delete anything:" >&2
  printf '%s\n' "$assets" >&2
  exit 1
fi

while IFS=$'\t' read -r id name; do
  if [ "$name" = "$main_dst" ]; then
    echo "keep ${name}"
  elif [ "$name" = "$main_src" ]; then
    echo "rename ${name} -> ${main_dst}"
    gh api -X PATCH "repos/${REPO}/releases/assets/${id}" -f name="$main_dst" --jq '.name'
  else
    echo "delete ${name}"
    gh api -X DELETE "repos/${REPO}/releases/assets/${id}"
  fi
done <<<"$assets"

gh release edit "$TAG" --repo "$REPO" --title "Angelica - ${TAG}"
