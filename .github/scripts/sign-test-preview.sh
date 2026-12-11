#!/usr/bin/env bash
set -euo pipefail
umask 077

input=${1:?Supply the tested candidate}
output=${2:?Supply the signed output path}
expected_version=${3:?Supply the tested version code}
tools_dir="${ANDROID_HOME:?}/build-tools/35.0.0"
expected_cert=${AROA_TEST_CERT_SHA256:?Set the expected preview certificate fingerprint}
[[ $expected_cert =~ ^[[:xdigit:]]{64}$ && $expected_version =~ ^[1-9][0-9]*$ ]]

temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
cp "$input" "$temp/candidate.apk"
metadata=$("$tools_dir/aapt" dump badging "$temp/candidate.apk")
package_line=${metadata%%$'\n'*}
[[ $package_line == "package: name='com.aroa.app.preview.stable' versionCode='$expected_version' "* ]]
grep -Fxq "application-label:'Aroa Test'" <<< "$metadata"
if grep -Eq '^application-(debuggable|testOnly)' <<< "$metadata"; then
    echo 'Refusing to sign a debug or instrumentation package.' >&2
    exit 1
fi

printf '%s' "${AROA_TEST_KEYSTORE_BASE64:?Missing preview keystore}" | base64 --decode > "$temp/preview.p12"
"$tools_dir/apksigner" sign --ks "$temp/preview.p12" --ks-key-alias aroa-test \
    --ks-pass env:AROA_TEST_PASSWORD --key-pass env:AROA_TEST_PASSWORD \
    --out "$temp/signed.apk" "$temp/candidate.apk"
certificate_report=$("$tools_dir/apksigner" verify --verbose --print-certs "$temp/signed.apk")
actual_cert=$(awk '/^Signer #[0-9]+ certificate SHA-256 digest:/ {print $NF}' <<< "$certificate_report")
if [[ $actual_cert != "$(tr '[:upper:]' '[:lower:]' <<< "$expected_cert")" ]]; then
    echo 'Preview signing certificate differs from the configured public fingerprint.' >&2
    exit 1
fi
mv "$temp/signed.apk" "$output"
