#!/usr/bin/env bash
# Verifies CHANGELOG.md against the repository's tags and version scheme.
#
# Checks:
#   - the heading format and ordering (Unreleased first, then descending semver)
#   - released dates are real calendar dates
#   - every released version matches an existing tag (v<version>) and vice versa
#   - each version has a link reference definition
#   - a tag added by this push is announced at the top of a release section
#
# Usage: scripts/check-changelog.sh [--tag <tag>]
set -euo pipefail

cd "$(dirname "$0")/.."
CHANGELOG=CHANGELOG.md
tag_under_release=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --tag) tag_under_release="${2:-}"; shift 2 ;;
    *) printf 'Unknown argument: %s\n' "$1" >&2; exit 2 ;;
  esac
done

if [[ ! -f "$CHANGELOG" ]]; then
  printf '%s\n' '::error file=CHANGELOG.md::CHANGELOG.md is missing' >&2
  exit 1
fi

fail() {
  printf '::error file=%s::%s\n' "$CHANGELOG" "$1" >&2
  exit 1
}

# Prints -1, 0 or 1 for a < b, a == b, a > b by semver precedence: numeric core
# first, then a version without a prerelease suffix sorts above the same
# version with one.
version_cmp() {
  local a="$1" b="$2"
  local a_core="${a%%-*}" b_core="${b%%-*}"
  local a_pre="" b_pre=""
  [[ "$a" == *-* ]] && a_pre="${a#*-}"
  [[ "$b" == *-* ]] && b_pre="${b#*-}"

  local IFS='.'
  local -a ap=($a_core) bp=($b_core) apr=($a_pre) bpr=($b_pre)
  unset IFS

  local i av bv
  for i in 0 1 2; do
    av=$((10#${ap[i]:-0}))
    bv=$((10#${bp[i]:-0}))
    (( av > bv )) && { echo 1; return; }
    (( av < bv )) && { echo -1; return; }
  done

  if [[ -z "$a_pre" && -n "$b_pre" ]]; then echo 1; return; fi
  if [[ -n "$a_pre" && -z "$b_pre" ]]; then echo -1; return; fi
  if [[ -z "$a_pre" ]]; then echo 0; return; fi

  local max=${#apr[@]} x y
  (( ${#bpr[@]} > max )) && max=${#bpr[@]}
  for ((i = 0; i < max; i++)); do
    x="${apr[i]:-}"
    y="${bpr[i]:-}"
    [[ -z "$x" && -z "$y" ]] && break
    [[ -z "$x" ]] && { echo -1; return; }
    [[ -z "$y" ]] && { echo 1; return; }
    if [[ "$x" =~ ^[0-9]+$ && "$y" =~ ^[0-9]+$ ]]; then
      (( 10#$x > 10#$y )) && { echo 1; return; }
      (( 10#$x < 10#$y )) && { echo -1; return; }
    elif [[ "$x" =~ ^[0-9]+$ ]]; then
      echo -1; return
    elif [[ "$y" =~ ^[0-9]+$ ]]; then
      echo 1; return
    elif [[ "$x" > "$y" ]]; then
      echo 1; return
    elif [[ "$x" < "$y" ]]; then
      echo -1; return
    fi
  done
  echo 0
}

# YYYY-MM-DD must be a real calendar date (2026-99-99 is not).
valid_date() {
  local year=$((10#${1:0:4})) month=$((10#${1:5:2})) day=$((10#${1:8:2}))
  (( month >= 1 && month <= 12 )) || return 1
  local -a dim=(31 28 31 30 31 30 31 31 30 31 30 31)
  if (( (year % 4 == 0 && year % 100 != 0) || year % 400 == 0 )); then
    dim[1]=29
  fi
  (( day >= 1 && day <= dim[month - 1] ))
}

# "## [0.3.0] - 2026-09-13" or "## [Unreleased]"
mapfile -t headings < <(grep -E '^## \[' "$CHANGELOG")

[[ ${#headings[@]} -gt 0 ]] || fail "No version headings found"

[[ "${headings[0]}" == '## [Unreleased]' ]] ||
  fail "First heading must be '## [Unreleased]', found: ${headings[0]}"

released=()
for heading in "${headings[@]:1}"; do
  if [[ "$heading" =~ ^##\ \[([0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?)\]\ -\ ([0-9]{4}-[0-9]{2}-[0-9]{2})$ ]]; then
    version="${BASH_REMATCH[1]}"
    date="${BASH_REMATCH[3]}"
    valid_date "$date" || fail "Invalid date in: $heading"
    released+=("$version")
  else
    fail "Released heading must look like '## [1.2.3] - YYYY-MM-DD', found: $heading"
  fi
done

# Ordering: released versions must be strictly descending by semver precedence.
for ((i = 1; i < ${#released[@]}; i++)); do
  higher="${released[i-1]}"
  lower="${released[i]}"
  [[ "$higher" != "$lower" ]] || fail "Duplicate version entry: $higher"
  [[ "$(version_cmp "$higher" "$lower")" == "1" ]] ||
    fail "Versions out of order: $higher should sort above $lower"
done

# Every tag needs an entry; every entry needs a tag.
mapfile -t tags < <(git tag -l 'v*' | sed 's/^v//' | sort -V)
declare -A tag_set=() entry_set=()
for tag in "${tags[@]:-}"; do [[ -n "$tag" ]] && tag_set["$tag"]=1; done
for version in "${released[@]:-}"; do [[ -n "$version" ]] && entry_set["$version"]=1; done
for tag in "${!tag_set[@]}"; do
  [[ -n "${entry_set[$tag]:-}" ]] || fail "Tag v$tag has no changelog entry"
done
for version in "${!entry_set[@]}"; do
  [[ -n "${tag_set[$version]:-}" ]] || fail "Changelog entry $version has no matching tag v$version"
done

# Link reference definitions must exist for Unreleased and every version.
for ref in Unreleased "${released[@]}"; do
  grep -qE "^\[${ref}\]: " "$CHANGELOG" || fail "Missing link reference definition: [$ref]:"
done

# A release build must announce its own tag.
if [[ -n "$tag_under_release" ]]; then
  want="${tag_under_release#v}"
  [[ "${released[0]:-}" == "$want" ]] ||
    fail "Releasing $tag_under_release, but the top entry is '${released[0]:-none}'"
fi

printf 'CHANGELOG.md OK (%d released, 1 unreleased)\n' "${#released[@]}"
