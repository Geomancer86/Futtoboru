#!/usr/bin/env sh
# Q-01: the UI playthrough. Builds the desktop jar, then plays it in a window as a player does (new game both ways,
# every menu entry, a job applied for and accepted, the first match watched on the new engine, a manager at Preston).
# Exit code 1 and "[playthrough] PROBLEM" lines on an uncaught exception, a Log.error or a stuck screen.
# Usage: tools/ui/playthrough.sh [--no-build]   (Jenkins runs it as PlaythroughIT in -Psmoke)
set -e
cd "$(dirname "$0")/../.."
if [ "$1" != "--no-build" ]; then
  ./mvnw -B -ntp -q package -DskipTests
fi
JAR="$(ls -t futtoboru-desktop/target/futtoboru-desktop-*-jar-with-dependencies.jar | head -1)"
SEP=":"
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";" ;; esac
exec java -cp "futtoboru-desktop/target/test-classes${SEP}${JAR}" com.rndmodgames.desktop.PlaythroughTour
