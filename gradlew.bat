@echo off
rem Gradle launcher for Windows (Gradle 8.9). The distribution is downloaded once into %USERPROFILE%\.gradle\wrapper\dists.
setlocal
set "GRADLE_VERSION=8.9"
set "DIST_ROOT=%USERPROFILE%\.gradle\wrapper\dists\gradle-%GRADLE_VERSION%"
set "GRADLE_BIN=%DIST_ROOT%\gradle-%GRADLE_VERSION%\bin\gradle.bat"
if not exist "%GRADLE_BIN%" (
    if not exist "%DIST_ROOT%" mkdir "%DIST_ROOT%"
    curl.exe -fL -o "%DIST_ROOT%\gradle.zip" "https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip" || exit /b 1
    tar.exe -xf "%DIST_ROOT%\gradle.zip" -C "%DIST_ROOT%" || exit /b 1
)
call "%GRADLE_BIN%" %*
endlocal
