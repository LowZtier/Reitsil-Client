#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
exe=build/distributions/Reitsil-Setup.exe
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
root="$tmp/一键玩 MC/.minecraft"
v="$root/versions"
c="$v/Reitsil"
mkdir -p "$v/1.7.10" "$v/potpvp"
echo keep > "$v/potpvp/notes"
reject() { if mono "$exe" --install "$1"; then echo "unexpected install"; exit 1; fi; }
reject "$v"
reject "$v/potpvp"
if [[ -n ${REITSIL_FIXTURE:-} ]]; then cp -R "$REITSIL_FIXTURE"/. "$root/"; fi
mono "$exe" --vanilla "  \"$root\"  "
cmp "$v/1.7.10/1.7.10.jar" .deps/client.jar
cmp "$c/PCL/Logo.png" src/main/resources/assets/qiyu/icon.png
grep -Fq 'Logo:PCL\Logo.png' "$c/PCL/Setup.ini"
cmp "$c/Reitsil.json" pcl/Reitsil.json
jar=$(find "$root/libraries/dev" -name '*.jar')
cmp "$jar" build/libs/Reitsil-3.1.2.jar
echo keep > "$c/options.txt"
mono "$exe" --vanilla "$root"
test ! -d "$root/Reitsil-backups"
echo old > "$jar"
echo previous > "$c/Reitsil.json"
mono "$exe" --vanilla "$root"
grep -qx old "$root"/Reitsil-backups/*/libraries/dev/qiyu/Reitsil/3.1.2/Reitsil-3.1.2.jar
grep -qx previous "$root"/Reitsil-backups/*/versions/Reitsil/Reitsil.json
echo restore > "$jar"
rm "$c/Reitsil.json"
mkdir "$c/Reitsil.json"
reject "$root"
grep -qx restore "$jar"
rmdir "$c/Reitsil.json"
asm=$(find "$root/libraries/org" -name 'asm-9.7.jar')
echo other > "$asm"
reject "$root"
grep -qx other "$asm"
grep -qx restore "$jar"
rm "$asm"
printf 'VersionArgumentIndie:1\r\nLogo:old\r\n' > "$c/PCL/Setup.ini"
if [[ -n ${OPTIFINE_JAR:-} ]]; then
  d="$root/libraries/optifine/OptiFine/1.7.10_HD_U_E7"
  mkdir -p "$d"
  cp "$OPTIFINE_JAR" "$d/OptiFine-1.7.10_HD_U_E7.jar"
fi
mono "$exe" --install "$root"
grep -Fq 'VersionArgumentIndie:1' "$c/PCL/Setup.ini"
grep -Fq 'Logo:PCL\Logo.png' "$c/PCL/Setup.ini"
cmp "$c/Reitsil.json" build/opti.json
mono "$exe" --vanilla "$root"
cmp "$c/Reitsil.json" pcl/Reitsil.json
cmp "$jar" build/libs/Reitsil-3.1.2.jar
grep -qx keep "$c/options.txt"
grep -qx keep "$v/potpvp/notes"
test -z "$(find "$root" -name '.reitsil-*' -print -quit)"
echo 'Installer checks passed'
