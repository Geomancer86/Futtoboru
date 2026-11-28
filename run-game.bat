@echo off
rem Futtoboru launcher: no console window (javaw). Log and crash reports: Documents\RndModGames\Futtoboru\logs
rem For console output use run-game-debug.bat.
cd /d "%~dp0"
echo Futtoboru log: %USERPROFILE%\Documents\RndModGames\Futtoboru\logs\futtoboru.log
start "" javaw -jar ./futtoboru-desktop/target/futtoboru-desktop-0.6.0-SNAPSHOT-jar-with-dependencies.jar
