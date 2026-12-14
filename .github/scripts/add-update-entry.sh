#!/usr/bin/env bash
# Prepends a release entry to updatePlugins.xml (custom plugin repository).
# Usage: add-update-entry.sh <version> <since-build> <owner/repo> [file]
set -euo pipefail

version="$1"
since_build="$2"
repo="$3"
file="${4:-updatePlugins.xml}"

plugin_id="com.teleopti.wfm.developer.tools"
plugin_name="Teleopti Wfm Developer Tools"
asset="teleoptiWfmDevTools.zip"

if grep -q "version=\"$version\"" "$file"; then
  echo "Version $version is already in $file" >&2
  exit 1
fi

entry="  <plugin id=\"$plugin_id\" url=\"https://github.com/$repo/releases/download/$version/$asset\" version=\"$version\">
    <idea-version since-build=\"$since_build\"/>
    <name>$plugin_name</name>
  </plugin>"

# Insert right after the opening <plugins> tag, so the newest release is listed first.
ENTRY="$entry" awk '{ print } /^<plugins>$/ && !done { print ENVIRON["ENTRY"]; done = 1 }' "$file" > "$file.tmp"
mv "$file.tmp" "$file"

grep -q "version=\"$version\"" "$file" || { echo "Failed to add $version to $file" >&2; exit 1; }
