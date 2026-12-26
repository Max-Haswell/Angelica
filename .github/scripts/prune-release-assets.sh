#!/usr/bin/env bash
set -euo pipefail

: "${REPO:?REPO required}"
: "${TAG:?TAG required}"

# This fork publishes exactly one file per release: Angelica-<tag>.jar.
# The upstream release workflow uploads every jar from build/libs
# (angelica-<tag>.jar plus -api/-dev/-sources/-predowngrade variants);
# rename the main jar to Angelica-<tag>.jar and delete the rest.
main_src="angelica-${TAG}.jar"
main_dst="Angelica-${TAG}.jar"

assets=$(gh api "repos/${REPO}/releases/tags/${TAG}" --jq '.assets[] | [.id, .name] | @tsv')

found_main=0
while IFS=$'\t' read -r _id name; do
  if [ "$name" = "$main_src" ] || [ "$name" = "$main_dst" ]; then
    found_main=1
    break
  fi
done <<<"$assets"

if [ "$found_main" -ne 1 ]; then
  echo "Main asset ${main_src} not found in release ${TAG} of ${REPO}; refusing to delete anything:" >&2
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
