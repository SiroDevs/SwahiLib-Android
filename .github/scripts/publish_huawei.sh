#!/usr/bin/env bash
set -euo pipefail

apk_path=${1:?Pass the Huawei APK path.}
HUAWEI_API_DOMAIN=${HUAWEI_API_DOMAIN:-connect-api.cloud.huawei.com}
required_variables=(
  HUAWEI_CHINESE_MAINLAND_FLAG
  HUAWEI_APP_ID
  HUAWEI_SERVICE_ACCOUNT_JSON
)

for variable_name in "${required_variables[@]}"; do
  if [ -z "${!variable_name:-}" ]; then
    echo "::error::$variable_name must be configured before publishing to AppGallery."
    exit 1
  fi
done

if [ ! -f "$apk_path" ]; then
  echo "::error::Huawei APK was not found at $apk_path."
  exit 1
fi

if [[ ! "$HUAWEI_CHINESE_MAINLAND_FLAG" =~ ^[01]$ ]]; then
  echo "::error::HUAWEI_CHINESE_MAINLAND_FLAG must be 0 or 1."
  exit 1
fi

api_base="https://${HUAWEI_API_DOMAIN}"
apk_name=$(basename "$apk_path")
apk_size=$(stat --format=%s "$apk_path")
apk_sha256=$(sha256sum "$apk_path" | awk '{print $1}')
service_account_key_path=$(mktemp)
trap 'rm -f "$service_account_key_path"' EXIT

key_id=$(jq -r '.key_id // empty' <<< "$HUAWEI_SERVICE_ACCOUNT_JSON")
private_key=$(jq -r '.private_key // empty' <<< "$HUAWEI_SERVICE_ACCOUNT_JSON")
sub_account=$(jq -r '.sub_account // empty' <<< "$HUAWEI_SERVICE_ACCOUNT_JSON")
if [ -z "$key_id" ] || [ -z "$private_key" ] || [ -z "$sub_account" ]; then
  echo '::error::HUAWEI_SERVICE_ACCOUNT_JSON must contain key_id, private_key, and sub_account.'
  exit 1
fi

umask 077
printf '%s\n' "$private_key" > "$service_account_key_path"
if ! openssl pkey -in "$service_account_key_path" -noout; then
  echo '::error::HUAWEI_SERVICE_ACCOUNT_JSON contains an invalid private_key.'
  exit 1
fi

base64url() {
  openssl base64 -A | tr '+/' '-_' | tr -d '='
}

issued_at=$(date +%s)
jwt_header=$(jq -nc --arg key_id "$key_id" '{kid: $key_id, typ: "JWT", alg: "PS256"}' | base64url)
jwt_payload=$(jq -nc \
  --arg sub_account "$sub_account" \
  --argjson issued_at "$issued_at" \
  --argjson expires_at "$((issued_at + 3600))" \
  '{aud: "https://oauth-login.cloud.huawei.com/oauth2/v3/token", iss: $sub_account, iat: $issued_at, exp: $expires_at}' \
  | base64url)
jwt_signing_input="${jwt_header}.${jwt_payload}"
jwt_signature=$(printf '%s' "$jwt_signing_input" | openssl dgst -binary -sha256 \
  -sign "$service_account_key_path" \
  -sigopt rsa_padding_mode:pss \
  -sigopt rsa_pss_saltlen:32 \
  | base64url)
access_token="${jwt_signing_input}.${jwt_signature}"

check_huawei_response() {
  local response=$1
  local action=$2

  if ! jq -e '.ret.code == 0' >/dev/null <<< "$response"; then
    local message
    message=$(jq -r '.ret.msg // "Unknown AppGallery Connect error"' <<< "$response")
    echo "::error::$action failed: $message"
    exit 1
  fi
}

upload_response=$(curl --fail-with-body --silent --show-error --retry 3 --get \
  "$api_base/api/publish/v2/upload-url/for-obs" \
  --header "Authorization: Bearer $access_token" \
  --data-urlencode "appId=$HUAWEI_APP_ID" \
  --data-urlencode "fileName=$apk_name" \
  --data-urlencode "sha256=$apk_sha256" \
  --data-urlencode "contentLength=$apk_size" \
  --data-urlencode 'releaseType=1' \
  --data-urlencode "chineseMainlandFlag=$HUAWEI_CHINESE_MAINLAND_FLAG")
check_huawei_response "$upload_response" 'Obtaining the Huawei upload URL'

upload_url=$(jq -r '.urlInfo.url // empty' <<< "$upload_response")
object_id=$(jq -r '.urlInfo.objectId // empty' <<< "$upload_response")
if [ -z "$upload_url" ] || [ -z "$object_id" ]; then
  echo "::error::AppGallery Connect did not return upload details."
  exit 1
fi

mapfile -t upload_headers < <(
  jq -r '.urlInfo.headers | to_entries[] | "\(.key): \(.value)"' <<< "$upload_response"
)
curl_arguments=()
for upload_header in "${upload_headers[@]}"; do
  curl_arguments+=(--header "$upload_header")
done

curl --fail-with-body --silent --show-error --retry 3 --request PUT \
  "${curl_arguments[@]}" \
  --upload-file "$apk_path" \
  "$upload_url" > /dev/null

file_info_payload=$(jq -nc \
  --arg file_name "$apk_name" \
  --arg object_id "$object_id" \
  '{fileType: 5, files: [{fileName: $file_name, fileDestUrl: $object_id}]}')
file_info_response=$(curl --fail-with-body --silent --show-error --retry 3 \
  --request PUT "$api_base/api/publish/v2/app-file-info?appId=$HUAWEI_APP_ID&releaseType=1" \
  --header "Authorization: Bearer $access_token" \
  --header 'Content-Type: application/json' \
  --data "$file_info_payload")
check_huawei_response "$file_info_response" 'Registering the Huawei APK'

echo 'Waiting for AppGallery Connect to parse the APK...'
sleep 120

submit_response=$(curl --fail-with-body --silent --show-error --retry 3 \
  --request POST "$api_base/api/publish/v2/app-submit?appId=$HUAWEI_APP_ID" \
  --header "Authorization: Bearer $access_token" \
  --header 'Content-Type: application/json' \
  --data '{"releaseType": 1}')
check_huawei_response "$submit_response" 'Submitting the Huawei release'

echo "SwahiLib $VERSION_NAME was submitted to AppGallery Connect for review."
