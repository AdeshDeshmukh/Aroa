#!/usr/bin/env bash
set -euo pipefail

# Run on a fresh CI emulator. Both installations and the test driver use a
# runner's debug key. The exact tested package goes to the signing job.
root=$(pwd)
temp=$(mktemp -d "${RUNNER_TEMP:?}/preview-upgrade.XXXXXX")
baseline=$root
if git cat-file -e 'HEAD^1:app/src/androidTestFossStablePreview/java/com/aroa/app/PreviewUpgradeTest.kt' 2>/dev/null; then
    baseline="$temp/baseline"
    mkdir "$baseline"
    git archive 'HEAD^1' | tar -x -C "$baseline"
    echo "Testing an upgrade from $(git rev-parse 'HEAD^1')"
else
    echo "First stable preview: using this revision with two version codes."
fi

package=com.aroa.app.preview.stable
if adb shell pm path "$package" | grep -q '^package:'; then
    echo "Use a fresh emulator for the preview upgrade test." >&2
    exit 1
fi

candidate_version=$((GITHUB_RUN_NUMBER * 2))
for phase in seed verify; do
    source_dir=$root
    version=$candidate_version
    install_options=(-r -t)
    if [[ $phase == seed ]]; then
        source_dir=$baseline
        version=$((candidate_version - 1))
        install_options=(-t)
    fi
    gradle -p "$source_dir" -PtestStablePreview -PpreviewVersionCode="$version" \
        :app:assembleFossStablePreview :app:assembleFossStablePreviewAndroidTest --no-daemon

    output="$source_dir/app/build/outputs/apk"
    app=("$output"/foss/stablePreview/*.apk)
    driver=("$output"/androidTest/foss/stablePreview/*.apk)
    [[ ${#app[@]} == 1 && -f ${app[0]} && ${#driver[@]} == 1 && -f ${driver[0]} ]]
    adb install "${install_options[@]}" "${app[0]}"
    adb install "${install_options[@]}" "${driver[0]}"
    result=$(adb shell am instrument -w -r -e class com.aroa.app.PreviewUpgradeTest \
        -e phase "$phase" -e expectedVersion "$version" \
        "$package.test/androidx.test.runner.AndroidJUnitRunner")
    printf '%s\n' "$result"
    grep -Eq '^OK \(1 test\)' <<< "$result"
    adb shell am force-stop "$package"
done

mkdir -p "$RUNNER_TEMP/preview-output"
cp "${app[0]}" "$RUNNER_TEMP/preview-output/candidate.bin"
