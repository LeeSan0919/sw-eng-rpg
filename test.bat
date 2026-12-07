@echo off
rem Run backend checks without opening the game or using the real saves folder.
setlocal
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out *.java
if errorlevel 1 (
    echo Compile failed. Check that JDK 21 or later is installed.
    pause
    exit /b 1
)
java -Dfile.encoding=UTF-8 -cp out swg_eng_rpg.BackendTest
set "testResult=%errorlevel%"
pause
exit /b %testResult%
