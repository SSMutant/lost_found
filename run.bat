@echo off
setlocal
pushd %~dp0
set OUT=out
if not exist "%OUT%" (
  echo Output directory not found. Building...
  call "%~dp0build.bat" || (popd & exit /b 1)
)

java -cp "%OUT%" app.Main
popd
