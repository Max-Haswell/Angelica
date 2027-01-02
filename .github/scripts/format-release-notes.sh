#!/usr/bin/env bash
set -euo pipefail

: "${REPO:?REPO required}"
: "${TAG:?TAG required}"

# Release notes in the house style:
#
#   ## Внесённые изменения
#
#   | # | Описание изменения | Коммит |
#   | 1 | <commit subject>   | <short hash, linked> |
#
#   ## Установка
#
#   1. Download Angelica-<tag>.jar ...
#   2. Put it into the mods folder ...
#   3. Install the required dependencies ...
#
# Rows are the non-merge commits between the previous v<... > tag and this
# one, oldest first. For the first v-tag there is no previous one, so only
# the tagged commit itself is listed (the fork's initial release).

repo_url="https://github.com/${REPO}"

# The release asset carries the internal version (tag without the v prefix padded
# to X.Y.Z: v36 -> 36.0.0), matching gradle/mod-version.gradle.kts.
internal="${TAG#v}"
dots=$(printf '%s' "$internal" | tr -cd '.' | wc -c)
if [ "$dots" -eq 0 ]; then
  internal="${internal}.0.0"
elif [ "$dots" -eq 1 ]; then
  internal="${internal}.0"
fi

prev_tag=$(git tag --merged "$TAG" --sort=-v:refname | grep -E '^v[0-9]+$' | grep -vx "$TAG" | head -n 1 || true)
if [ -n "$prev_tag" ]; then
  range="${prev_tag}..${TAG}"
else
  range="${TAG}^..${TAG}"
fi

notes_file=$(mktemp)

{
  echo "## Внесённые изменения"
  echo
  echo "| # | Описание изменения | Коммит |"
  echo "|---:|---|---:|"

  commits=$(git log --reverse --no-merges --format='%H%x09%s' "$range")

  i=1
  while IFS=$'\t' read -r hash subject; do
    [ -n "$hash" ] || continue
    short=${hash:0:7}
    subject=${subject//|/\\|}
    printf '| %s | %s | [%s](%s/commit/%s) |\n' "$i" "$subject" "$short" "$repo_url" "$hash"
    i=$((i + 1))
  done <<<"$commits"

  echo
  echo "## Установка"
  echo
  echo "1. Скачайте файл \`Angelica-${internal}.jar\` из раздела Assets этого релиза."
  echo "2. Поместите его в папку \`mods\` вашего клиента Minecraft 1.7.10."
  echo "3. Установите обязательные зависимости: [UniMixins](https://github.com/LegacyModdingMC/UniMixins/releases) >= 0.1.23 и [GTNHLib](https://github.com/GTNewHorizons/GTNHLib/releases) >= 0.11.19; для рендерера SDL GPU дополнительно нужен [LWJGL3ify](https://github.com/GTNewHorizons/lwjgl3ify/releases/) 3.0.25+."
} >"$notes_file"

gh release edit "$TAG" --repo "$REPO" --notes-file "$notes_file"
rm -f "$notes_file"
