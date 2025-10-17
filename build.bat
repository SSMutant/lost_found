@echo off
setlocal enabledelayedexpansion
pushd %~dp0
set SRC=src
set OUT=out
if not exist "%OUT%" mkdir "%OUT%"

javac -encoding UTF-8 -d "%OUT%" -sourcepath "%SRC%" "%SRC%\app\Main.java"
if errorlevel 1 (
  echo Build failed.
  popd
  exit /b 1
)

echo Build succeeded.
popd
exit /b 0
