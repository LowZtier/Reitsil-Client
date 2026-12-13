#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
dist=build/distributions
refs=${FRAMEWORK45_REFS:-/usr/lib/mono/4.5-api}
if [[ ! -f "$refs/mscorlib.dll" ]]; then
    refs=${FRAMEWORK45_REFS:-.deps/mono-ref/usr/lib/mono/4.5-api}
fi
if [[ ! -f "$refs/mscorlib.dll" ]]; then
    echo "Missing .NET Framework 4.5 reference assemblies. Install mono-devel or set FRAMEWORK45_REFS." >&2
    exit 1
fi
python3 installer/catalog.py >build/downloads.txt
convert src/main/resources/assets/qiyu/icon.png -define icon:auto-resize=256,64,48,32,16 build/reitsil.ico
zip="$dist/Reitsil-PCL2.zip"
unzip -p "$dist/Reitsil-PCL2-OptiFine.zip" versions/Reitsil/Reitsil.json > build/opti.json
sha256sum "$zip" | awk '{print toupper($1)}' >build/client.sha256
# Mono's runtime contains newer overloads missing from Windows .NET Framework.
mcs -noconfig -nostdlib -target:winexe -optimize+ -platform:anycpu -out:"$dist/Reitsil-Setup.exe" \
    -r:"$refs/mscorlib.dll" -r:"$refs/System.dll" -r:"$refs/System.Core.dll" \
    -r:"$refs/System.Windows.Forms.dll" -r:"$refs/System.Drawing.dll" -r:"$refs/System.IO.Compression.dll" \
    -resource:"$zip",client.zip -resource:build/opti.json,opti.json \
    -resource:build/client.sha256,client.sha256 -resource:build/downloads.txt,downloads -win32icon:build/reitsil.ico installer/*.cs
