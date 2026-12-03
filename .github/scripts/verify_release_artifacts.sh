#!/usr/bin/env bash
set -euo pipefail

artifact_type=${1:?Pass play-aab or huawei-apk.}
required_variables=(EXPECTED_SHA256 VERSION_NAME VERSION_CODE)
for variable_name in "${required_variables[@]}"; do
  if [ -z "${!variable_name:-}" ]; then
    echo "::error::$variable_name must be configured before verifying a release artifact."
    exit 1
  fi
done

certificate_sha256() {
  tr -d ':' | tr 'A-F' 'a-f'
}

verify_play_aab() {
  local aab_source=app/build/outputs/bundle/playRelease/app-play-release.aab
  local verified_aab="out/SwahiLib_${VERSION_NAME}.aab"
  local aab_sha256

  if [ ! -f "$aab_source" ]; then
    echo "::error::Expected Play AAB was not produced."
    exit 1
  fi

  mkdir -p out
  cp "$aab_source" "$verified_aab"
  aab_sha256=$(keytool -printcert -jarfile "$verified_aab" \
    | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' \
    | head -n1 | certificate_sha256)
  if [ "$aab_sha256" != "$EXPECTED_SHA256" ]; then
    echo '::error::Play AAB is not signed with the configured upload key.'
    exit 1
  fi

  jarsigner -verify "$verified_aab" >/dev/null
  echo "Verified Play AAB $VERSION_NAME, signed with $aab_sha256." >> "$GITHUB_STEP_SUMMARY"
}

verify_huawei_apk() {
  local apk_source=app/build/outputs/apk/huawei/release/app-huawei-release.apk
  local verified_apk="out/SwahiLib_Huawei_${VERSION_NAME}.apk"
  local signing_report
  local apk_sha256
  local badging
  local package_name
  local apk_version
  local apk_code
  local build_tools

  if [ ! -f "$apk_source" ]; then
    echo "::error::Expected Huawei APK was not produced."
    exit 1
  fi

  mkdir -p out
  cp "$apk_source" "$verified_apk"
  build_tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n1)
  signing_report=$(mktemp)
  "$build_tools/apksigner" verify --verbose --print-certs "$verified_apk" > "$signing_report"
  apk_sha256=$(grep -m1 'certificate SHA-256 digest' "$signing_report" \
    | awk '{print $NF}' | certificate_sha256)
  rm -f "$signing_report"
  if [ "$apk_sha256" != "$EXPECTED_SHA256" ]; then
    echo '::error::Huawei APK is not signed with the configured upload key.'
    exit 1
  fi

  badging=$("$build_tools/aapt2" dump badging "$verified_apk" | grep -m1 '^package:')
  package_name=$(sed -nE "s/^package: name='([^']*)'.*/\1/p" <<< "$badging")
  apk_version=$(sed -nE "s/.* versionName='([^']*)'.*/\1/p" <<< "$badging")
  apk_code=$(sed -nE "s/.* versionCode='([^']*)'.*/\1/p" <<< "$badging")
  if [ "$package_name" != 'com.swahilib' ] || [ "$apk_version" != "$VERSION_NAME" ] \
      || [ "$apk_code" != "$VERSION_CODE" ]; then
    echo '::error::Huawei APK metadata does not match app/build.gradle.kts.'
    echo "Found $package_name $apk_version ($apk_code)."
    exit 1
  fi

  {
    echo "package=$package_name"
    echo "versionName=$apk_version"
    echo "versionCode=$apk_code"
    echo "signingCertSha256=$apk_sha256"
  } > "out/SwahiLib_Huawei_${VERSION_NAME}.apk.info.txt"
  echo "Verified Huawei APK $apk_version ($apk_code), signed with $apk_sha256." \
    >> "$GITHUB_STEP_SUMMARY"
}

case "$artifact_type" in
  play-aab)
    verify_play_aab
    ;;
  huawei-apk)
    verify_huawei_apk
    ;;
  *)
    echo "::error::Unsupported artifact type: $artifact_type"
    exit 1
    ;;
esac
