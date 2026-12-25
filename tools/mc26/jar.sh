#!/bin/bash
# Baut alle Jars OHNE Auto-Update nach build/jars: Minecraft 1.21.11 und 26.4.x, gleicher Stand wie die Auto-Update-Version.
# Braucht Java 21 und Java 25 (JAVA21, JAVA25 = Ordner). Test der 26er-Fassung: im Ordner build/mc26/neu "gradlew runTestClient".
set -e
R=$(cd "$(dirname "$0")/../.." && pwd); W=$R/build/mc26; J21=${JAVA21:-/usr/lib/jvm/java-21-openjdk-amd64}; J25=${JAVA25:-/usr/lib/jvm/java-25-openjdk-amd64}
V=$(sed -n 's/^mod_version=//p' "$R/gradle.properties"); cd "$R"; mkdir -p build/jars; rm -f build/jars/*.jar
JAVA_HOME=$J21 ./gradlew build -PohneUpdate --console=plain -q; cp "build/libs/BankPvP-Mod-ohne-Update-$V.jar" "build/jars/BankPvP-Mod-ohne-Update-$V-mc1.21.11.jar"
# Namen automatisch auf die offiziellen umstellen, dann von Hand gepflegte Unterschiede anwenden
rm -rf "$W/mig"; mkdir -p "$W/mig" "$W/neu"; cp -r src gradle gradlew settings.gradle build.gradle gradle.properties "$W/mig/"
(cd "$W/mig"; export JAVA_HOME=$J21; ./gradlew migrateMappings --mappings net.minecraft:mappings:1.21.11 --console=plain -q; ./gradlew migrateMappings --mappings net.minecraft:mappings:1.21.11 --input src/testmod/java --output remTest --console=plain -q) > /dev/null
python3 "$R/tools/mc26/port.py" "$R" "$W/mig" "$W/neu"
cd "$W/neu"; cp -r "$R/gradle" "$R/gradlew" "$R/settings.gradle" .; cp "$R/tools/mc26/build.gradle" .; (cat "$R/tools/mc26/gradle.properties"; echo "mod_version=$V") > gradle.properties
sed -i 's/gradle-[0-9.]*-bin/gradle-9.9.0-bin/' gradle/wrapper/gradle-wrapper.properties
JAVA_HOME=$J25 ./gradlew build --console=plain -q; cp "build/libs/BankPvP-Mod-ohne-Update-mc26-$V.jar" "$R/build/jars/BankPvP-Mod-ohne-Update-$V-mc26.4.jar"; ls -l "$R/build/jars"
