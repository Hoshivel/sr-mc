#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

# 1. Build pure Node data packs & modern multi-loader JARs (22 archives).
npm run build

# 2. Resolve JDK 8 (compile target) and JDK 17 (RFG 1.7.10 Fernflower decompiler) paths.
JAVA8_PATH="${JAVA8_HOME:-${JAVA_HOME_8_X64:-}}"
if [[ -z "${JAVA8_PATH}" && -d "/usr/lib/jvm/java-8-openjdk-amd64" ]]; then
  JAVA8_PATH="/usr/lib/jvm/java-8-openjdk-amd64"
fi
JAVA17_PATH="${JAVA17_HOME:-${JAVA_HOME_17_X64:-}}"
if [[ -z "${JAVA17_PATH}" && -d "/usr/lib/jvm/java-17-openjdk-amd64" ]]; then
  JAVA17_PATH="/usr/lib/jvm/java-17-openjdk-amd64"
fi

TOOLCHAIN_PATHS=()
if [[ -n "${JAVA8_PATH}" ]]; then
  TOOLCHAIN_PATHS+=("${JAVA8_PATH}")
  echo "Using Java 8 toolchain at: ${JAVA8_PATH}"
fi
if [[ -n "${JAVA17_PATH}" ]]; then
  TOOLCHAIN_PATHS+=("${JAVA17_PATH}")
  echo "Using Java 17 toolchain at: ${JAVA17_PATH}"
fi

GRADLE_ARGS=("--no-daemon")
if [[ ${#TOOLCHAIN_PATHS[@]} -gt 0 ]]; then
  JOINED_PATHS="$(IFS=,; echo "${TOOLCHAIN_PATHS[*]}")"
  GRADLE_ARGS+=("-Porg.gradle.java.installations.paths=${JOINED_PATHS}")
fi

# 3. Export deterministic 64x64 pack.png into Gradle build dirs (no binary committed to src/).
node -e '
import("./src/assets/icon.mjs").then(({ generatePackIconPng }) => {
  import("node:fs").then((fs) => {
    const png = generatePackIconPng();
    for (const dir of ["mods/forge-1.7.10/build/sr-assets", "mods/forge-1.12.2/build/sr-assets"]) {
      fs.mkdirSync(dir, { recursive: true });
      fs.writeFileSync(`${dir}/pack.png`, png);
    }
  });
});
'

# 4. Run pure-Java core unit tests.
echo "=== Testing mods/core ==="
gradle "${GRADLE_ARGS[@]}" -p mods/core test

# 5. Compile and SRG-reobfuscate Forge 1.7.10, 1.12.2, and 1.16.5 mods.
echo "=== Building mods/forge-1.7.10 ==="
gradle "${GRADLE_ARGS[@]}" -p mods/forge-1.7.10 build

echo "=== Building mods/forge-1.12.2 ==="
gradle "${GRADLE_ARGS[@]}" -p mods/forge-1.12.2 build

echo "=== Building mods/forge-1.16.5 ==="
gradle "${GRADLE_ARGS[@]}" -p mods/forge-1.16.5 build

# 6. Copy final SRG-reobfuscated release JARs into dist/.
VERSION="$(node -e 'import("./src/pack/editions.mjs").then(m => console.log(m.VERSION))')"
cp -f "mods/forge-1.7.10/build/libs/sr-mc-${VERSION}-mc1.7.10-forge-mod.jar" "dist/sr-mc-${VERSION}-mc1.7.10-forge-mod.jar"
cp -f "mods/forge-1.12.2/build/libs/sr-mc-${VERSION}-mc1.12.2-forge-mod.jar" "dist/sr-mc-${VERSION}-mc1.12.2-forge-mod.jar"
cp -f "mods/forge-1.16.5/build/libs/sr-mc-${VERSION}-mc1.16.5-forge-mod.jar" "dist/sr-mc-${VERSION}-mc1.16.5-forge-mod.jar"

# 7. Merge into dist/manifest.json + dist/SHA256SUMS.txt and verify bytecode/SRG/boundary.
node scripts/merge-legacy-manifest.mjs
node scripts/verify-legacy-jars.mjs
