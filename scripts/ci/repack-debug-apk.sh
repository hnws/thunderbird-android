#!/bin/bash

# Repacks a debug APK with the best compression and signs it with the debug key.
#
# Usage: repack-debug-apk.sh <input.apk> <output.apk>
# Requires ANDROID_HOME and the debug key in ~/.android/debug.keystore.

set -euo pipefail

input="$1"
output="$2"
unaligned="${output}.unaligned"
build_tools=$(find "${ANDROID_HOME}/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)

trap 'rm -f "${unaligned}"' EXIT

python3 - "${input}" "${unaligned}" <<'PYTHON'
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as source, zipfile.ZipFile(sys.argv[2], "w") as target:
    for entry in source.infolist():
        copy = zipfile.ZipInfo(entry.filename, (1981, 1, 1, 1, 1, 2))
        copy.compress_type = entry.compress_type
        copy.external_attr = entry.external_attr
        target.writestr(copy, source.read(entry), compresslevel=9)
PYTHON

"${build_tools}/zipalign" -f -P 16 4 "${unaligned}" "${output}"
"${build_tools}/apksigner" sign --v4-signing-enabled false \
    --ks ~/.android/debug.keystore --ks-pass pass:android "${output}"
"${build_tools}/apksigner" verify "${output}"
