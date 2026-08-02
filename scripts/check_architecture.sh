#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
failure=0
expected_ios_deployment_target="15.0"

while IFS= read -r build_file; do
  feature="$(printf '%s' "$build_file" | cut -d/ -f2)"
  while IFS= read -r dependency; do
    [[ -z "$dependency" ]] && continue
    if [[ "$dependency" != *":feature:${feature}:"* ]]; then
      printf 'Cross-feature dependency in %s: %s\n' "$build_file" "$dependency" >&2
      failure=1
    fi
  done < <(rg -o 'project\(":feature:[^"]+"\)' "$build_file" || true)
done < <(find feature -mindepth 3 -maxdepth 3 -name build.gradle.kts | sort)

endpoint_hits="$(rg -n --glob '!**/build/**' --glob '!**/src/commonTest/**' --glob '*.kt' 'https://api\.tarmoqda\.uz' composeApp core feature | rg -v 'core/network/.*/ApiEnvironment.kt' || true)"
if [[ -n "$endpoint_hits" ]]; then
  printf '%s\nHard-coded API endpoint detected outside ApiEnvironment.\n' "$endpoint_hits" >&2
  failure=1
fi

if rg -n --glob '!**/build/**' --glob '*.kt' 'Bearer [A-Za-z0-9._-]{20,}|BEGIN (RSA |EC )?PRIVATE KEY' composeApp core feature; then
  printf 'Credential or private key detected in Kotlin source.\n' >&2
  failure=1
fi

if rg -n --glob '!**/build/**' --glob '*.kt' '(println|printStackTrace)\(' composeApp core feature; then
  printf 'Unredacted console logging detected.\n' >&2
  failure=1
fi

prerelease_version_hits="$(
  rg -n '^[A-Za-z0-9_.-]+ = "[^"]*-(alpha|beta|rc|eap|dev)[^"]*"$' gradle/libs.versions.toml |
    rg -v '^[0-9]+:material3 = "1\.11\.0-alpha07"$' ||
    true
)"
if [[ -n "$prerelease_version_hits" ]]; then
  printf '%s\nUnapproved prerelease dependency detected in the version catalog.\n' "$prerelease_version_hits" >&2
  failure=1
fi

if ! rg -q 'IPHONEOS_DEPLOYMENT_TARGET = 15\.0;' iosApp/iosApp.xcodeproj/project.pbxproj ||
   rg -n 'IPHONEOS_DEPLOYMENT_TARGET = (?!15\.0;)' iosApp/iosApp.xcodeproj/project.pbxproj --pcre2; then
  printf 'Xcode deployment target must remain iOS %s in every configuration.\n' "$expected_ios_deployment_target" >&2
  failure=1
fi

if ! rg -q 'new_target\(:application, "iosApp", :ios, "15\.0"\)' iosApp/project.rb ||
   ! rg -q 'IPHONEOS_DEPLOYMENT_TARGET"\] = "15\.0"' iosApp/project.rb; then
  printf 'The Xcode project generator must remain aligned to iOS %s.\n' "$expected_ios_deployment_target" >&2
  failure=1
fi

exit "$failure"
