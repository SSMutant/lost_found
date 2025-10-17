@echo off
setlocal
pushd %~dp0
if exist out rmdir /s /q out
if exist data\sequence.txt del /q data\sequence.txt >nul 2>nul
echo Cleaned.
popd
