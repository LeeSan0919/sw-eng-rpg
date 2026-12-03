@echo off
rem Compile and run from the folder this file is in (the repository root).
rem The game reads the images folder relative to the current folder.
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out *.java
if errorlevel 1 (
    echo Compile failed. Check that JDK 21 or later is installed.
    pause
    exit /b 1
)
java -Dfile.encoding=UTF-8 -cp out swg_eng_rpg.Main
