@echo off
rem Q-01: the UI playthrough, see tools/ui/playthrough.sh. Usage: tools\ui\playthrough.bat [--no-build]
setlocal
cd /d "%~dp0\..\.."
if not "%~1"=="--no-build" call "%CD%\mvnw.cmd" -B -ntp -q package -DskipTests
for /f "delims=" %%j in ('dir /b /o-d futtoboru-desktop\target\futtoboru-desktop-*-jar-with-dependencies.jar') do (
  set JAR=futtoboru-desktop\target\%%j
  goto run
)
:run
java -cp "futtoboru-desktop\target\test-classes;%JAR%" com.rndmodgames.desktop.PlaythroughTour
