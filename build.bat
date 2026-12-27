@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp lib\algs4.jar -d out @sources.txt
del sources.txt
echo Build finished.
