#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
jdk="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")}"
mkdir -p ../resources/assets/qiyu
x86_64-w64-mingw32-gcc -std=c11 -Wall -Werror -I. -I"$jdk/include" -Os -s -shared -static-libgcc \
  -Wl,--no-insert-timestamp raw.c -o ../resources/assets/qiyu/raw-x64.dll -luser32
