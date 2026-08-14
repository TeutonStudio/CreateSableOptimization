@echo off
setlocal
set "CSO_GRADLE_VERSION=9.2.1"
if defined GRADLE_USER_HOME (
  set "CSO_GRADLE_HOME=%GRADLE_USER_HOME%"
) else (
  set "CSO_GRADLE_HOME=%USERPROFILE%\.gradle"
)
set "CSO_GRADLE=%CSO_GRADLE_HOME%\cso-bootstrap\gradle-%CSO_GRADLE_VERSION%\gradle-%CSO_GRADLE_VERSION%\bin\gradle.bat"
if not exist "%CSO_GRADLE%" (
  echo Gradle %CSO_GRADLE_VERSION% is not bootstrapped yet. Run Gradle once or install Gradle %CSO_GRADLE_VERSION%. 1>&2
  exit /b 1
)
call "%CSO_GRADLE%" %*
exit /b %ERRORLEVEL%
