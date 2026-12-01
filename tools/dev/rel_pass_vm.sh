#!/bin/bash
# Pre-release long pass on the Linux build VM without the Jenkins controller (REL-0.6, 2026-12-01).
# Copy to the VM home and run: nohup ./rel_pass_vm.sh dev-smoke <sha> smoke &   (or soak). Status: ~/rel06/<name>.status
# usage: rel06.sh <name> <ref> <kind smoke|it|soak>  (it = desktop ITs only)
set -u
NAME=$1; REF=$2; KIND=$3
BASE=$HOME/rel06; D=$BASE/$NAME; mkdir -p $BASE
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64; export PATH=$JAVA_HOME/bin:$PATH
export HOME_ISO=$D-home; mkdir -p $HOME_ISO
rm -rf $D; git clone -q https://github.com/Geomancer86/Futtoboru.git $D && cd $D && git checkout -q $REF || { echo CLONE_FAIL > $BASE/$NAME.status; exit 1; }
git rev-parse --short HEAD > $BASE/$NAME.sha; chmod +x mvnw
echo RUNNING > $BASE/$NAME.status; START=$(date +%s)
MR="-Dmaven.repo.local=$HOME/.m2/repository"
if [ $KIND = it ]; then
  HOME=$HOME_ISO xvfb-run -a -s "-screen 0 1920x1080x24" ./mvnw -B -ntp $MR clean verify -Pfull,smoke -Dtest=NoUnitTests -Dsurefire.failIfNoSpecifiedTests=false > $BASE/$NAME.log 2>&1; RC=$?
elif [ $KIND = smoke ]; then
  HOME=$HOME_ISO xvfb-run -a -s "-screen 0 1920x1080x24" ./mvnw -B -ntp $MR clean verify -Pfull,smoke -Dmaven.test.failure.ignore=true > $BASE/$NAME.log 2>&1; RC=$?
else
  HOME=$HOME_ISO xvfb-run -a ./mvnw -B -ntp $MR test -Psoak -pl futtoboru-core -am -Dsoak.seeds=16 -Dsoak.seasons=3 -Dsoak.firstSeed=1 -Dautotest.long.seeds=3 -Dautotest.long.seasons=5 > $BASE/$NAME.log 2>&1; RC=$?
  HOME=$HOME_ISO ./mvnw -B -ntp $MR test -pl futtoboru-core -Dtest=EcsSeasonSoakTests -Dfuttoboru.soak=true -Dfuttoboru.soak.seeds=1888,7 -Dsurefire.failIfNoSpecifiedTests=false > $BASE/$NAME-ecs.log 2>&1; RC2=$?
  [ $RC = 0 ] && RC=$RC2
fi
echo "rc=$RC min=$(( ($(date +%s)-START)/60 ))" > $BASE/$NAME.status
