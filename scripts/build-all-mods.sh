#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DIST="$ROOT/dist"
if [ -z "${GRADLE_9:-}" ]; then
  if command -v gradle >/dev/null 2>&1 && gradle --version 2>/dev/null | grep -q '^Gradle 9\.'; then
    GRADLE_9="$(command -v gradle)"
  elif [ -x "/home/antigravity/.local/gradle-9.9.4/bin/gradle" ]; then
    GRADLE_9="/home/antigravity/.local/gradle-9.9.4/bin/gradle"
  else
    echo "[sr-mc] ERROR: Gradle 9 not found (set GRADLE_9)" >&2
    exit 1
  fi
fi
GRADLE_8="${GRADLE_8:-gradle}"

GROUP="${1:-all}"

echo "[sr-mc] Generating bespoke assets and staging per-era resources..."
node "$ROOT/scripts/gen-assets.mjs" --check
node "$ROOT/scripts/stage-mod-resources.mjs"

mkdir -p "$DIST"

matches_jdk_major() {
  local cand="$1"
  local ver="$2"
  [ -x "$cand/bin/java" ] || return 1
  local out
  out="$("$cand/bin/java" -version 2>&1 | head -n 1)"
  if [ "$ver" = "8" ]; then
    echo "$out" | grep -qE '"1\.8\.|"8(\.|")'
  else
    echo "$out" | grep -qE "\"${ver}(\.|\")"
  fi
}

find_jdk() {
  local ver="$1"
  local env_name="JAVA_HOME_${ver}"
  local env_val="${!env_name:-}"
  if [ -n "$env_val" ] && matches_jdk_major "$env_val" "$ver"; then
    echo "$env_val"
    return 0
  fi
  for cand in \
    "/usr/lib/jvm/java-${ver}-openjdk-amd64" \
    "/usr/lib/jvm/java-1.${ver}.0-openjdk-amd64" \
    "/usr/lib/jvm/temurin-${ver}-jdk-amd64" \
    /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/${ver}.*/x64; do
    if [ -d "$cand" ] && matches_jdk_major "$cand" "$ver"; then
      echo "$cand"
      return 0
    fi
  done
  if [ -n "${JAVA_HOME:-}" ] && matches_jdk_major "$JAVA_HOME" "$ver"; then
    echo "$JAVA_HOME"
    return 0
  fi
  echo "JDK ${ver} not found" >&2
  return 1
}

copy_release_jar() {
  local dir="$1"
  local out_name="$2"
  local jar_path=""
  # Prefer remapped / reobf jars (never -dev, -sources, -javadoc, -slim, -all)
  jar_path="$(find "$ROOT/mods/$dir/build/libs" -maxdepth 1 -type f -name 'sr-mc-1.0.0-*.jar' \
    ! -name '*-dev.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' ! -name '*-slim.jar' ! -name '*-all.jar' \
    | sort | head -n 1)"
  if [ -z "$jar_path" ] || [ ! -f "$jar_path" ]; then
    echo "[sr-mc] ERROR: release jar missing for $dir" >&2
    exit 1
  fi
  cp -f "$jar_path" "$DIST/$out_name"
  echo "[sr-mc] Packaged $out_name <- $(basename "$jar_path") ($(stat -c%s "$DIST/$out_name") bytes)"
}

build_mc26() {
  local jdk25
  jdk25="$(find_jdk 25)"
  echo "[sr-mc] Building MC 26.3 (Fabric + NeoForge) with $jdk25..."
  JAVA_HOME="$jdk25" "$GRADLE_9" -p "$ROOT/mods/fabric-26.3" --no-daemon build
  copy_release_jar "fabric-26.3" "sr-mc-1.0.0-mc26.3-fabric.jar"
  JAVA_HOME="$jdk25" "$GRADLE_9" -p "$ROOT/mods/neoforge-26.3" --no-daemon build
  copy_release_jar "neoforge-26.3" "sr-mc-1.0.0-mc26.3-neoforge.jar"
}

build_mc121() {
  local jdk21 jdk25
  jdk21="$(find_jdk 21)"
  jdk25="$(find_jdk 25)"
  echo "[sr-mc] Building MC 1.21.1 (Fabric via Loom/JDK25 + NeoForge via JDK21)..."
  JAVA_HOME="$jdk25" "$GRADLE_9" -p "$ROOT/mods/fabric-1.21.1" --no-daemon build
  copy_release_jar "fabric-1.21.1" "sr-mc-1.0.0-mc1.21.1-fabric.jar"
  JAVA_HOME="$jdk21" "$GRADLE_9" -p "$ROOT/mods/neoforge-1.21.1" --no-daemon build
  copy_release_jar "neoforge-1.21.1" "sr-mc-1.0.0-mc1.21.1-neoforge.jar"
}

build_mc120() {
  local jdk17 jdk25
  jdk17="$(find_jdk 17)"
  jdk25="$(find_jdk 25)"
  echo "[sr-mc] Building MC 1.20.1 (Fabric via Loom/JDK25 + Forge via JDK17)..."
  JAVA_HOME="$jdk25" "$GRADLE_9" -p "$ROOT/mods/fabric-1.20.1" --no-daemon build
  copy_release_jar "fabric-1.20.1" "sr-mc-1.0.0-mc1.20.1-fabric.jar"
  JAVA_HOME="$jdk17" "$GRADLE_8" -p "$ROOT/mods/forge-1.20.1" --no-daemon build
  copy_release_jar "forge-1.20.1" "sr-mc-1.0.0-mc1.20.1-forge.jar"
}

build_legacy() {
  local jdk17
  jdk17="$(find_jdk 17)"
  echo "[sr-mc] Building Legacy Forge (1.16.5, 1.12.2, 1.7.10) with JDK 17 daemon (Java 8 target)..."
  JAVA_HOME="$jdk17" "$GRADLE_8" -p "$ROOT/mods/forge-1.16.5" --no-daemon build
  copy_release_jar "forge-1.16.5" "sr-mc-1.0.0-mc1.16.5-forge.jar"
  JAVA_HOME="$jdk17" "$GRADLE_8" -p "$ROOT/mods/forge-1.12.2" --no-daemon build
  copy_release_jar "forge-1.12.2" "sr-mc-1.0.0-mc1.12.2-forge.jar"
  JAVA_HOME="$jdk17" "$GRADLE_8" -p "$ROOT/mods/forge-1.7.10" --no-daemon build
  copy_release_jar "forge-1.7.10" "sr-mc-1.0.0-mc1.7.10-forge.jar"
}

case "$GROUP" in
  all)
    build_mc26
    build_mc121
    build_mc120
    build_legacy
    ;;
  mc26) build_mc26 ;;
  mc121) build_mc121 ;;
  mc120) build_mc120 ;;
  legacy) build_legacy ;;
  *)
    echo "Usage: $0 [all|mc26|mc121|mc120|legacy]" >&2
    exit 1
    ;;
esac

if [ "$GROUP" = "all" ]; then
  (cd "$DIST" && sha256sum sr-mc-1.0.0-*.jar | sort -k2 > SHA256SUMS.txt)
  node "$ROOT/scripts/write-manifest.mjs"
fi
