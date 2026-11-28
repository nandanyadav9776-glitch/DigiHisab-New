@echo off
setlocal EnableExtensions
rem Gradle bootstrap for DigiHisab; no gradle-wrapper.jar required.
set "ROOT=%~dp0"
set "PROPS=%ROOT%gradle\wrapper\gradle-wrapper.properties"
if not exist "%PROPS%" (echo Missing %PROPS% & exit /b 1)
for /f "tokens=1,* delims==" %%A in ('findstr /b "distributionUrl=" "%PROPS%"') do set "URL=%%B"
set "URL=%URL:\=:%"
for %%F in ("%URL%") do set "DIST=%%~nF"
if not defined GRADLE_USER_HOME set "GRADLE_USER_HOME=%USERPROFILE%\.gradle"
set "CACHE=%GRADLE_USER_HOME%\wrapper\dists\digihisab-bootstrap\%DIST%"
set "GRADLE=%CACHE%\%DIST%\bin\gradle.bat"
if not exist "%GRADLE%" (
  if not exist "%CACHE%" mkdir "%CACHE%"
  echo Downloading %URL%
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -Uri '%URL%' -OutFile '%CACHE%\%DIST%.zip'; Expand-Archive -Force '%CACHE%\%DIST%.zip' '%CACHE%'"
  if errorlevel 1 exit /b 1
  del "%CACHE%\%DIST%.zip"
)
if not exist "%GRADLE%" (echo Gradle executable not found: %GRADLE% & exit /b 1)
call "%GRADLE%" -p "%ROOT%" %*
exit /b %ERRORLEVEL%
