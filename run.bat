@echo off
rem Builds and runs Nova Striker (requires JDK 17+ on PATH)
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > out\sources.txt
javac -d out @out\sources.txt || exit /b 1
java -cp out novastriker.Main
