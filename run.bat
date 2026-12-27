@echo off
setlocal
cd /d "%~dp0"

set "JDK_BIN="
if exist "%~dp0..\jdk-21\PFiles64\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\javac.exe" (
  set "JDK_BIN=%~dp0..\jdk-21\PFiles64\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin"
) else (
  where javac >nul 2>nul
  if errorlevel 1 (
    echo [ERROR] JDK ^(javac^) was not found.
    echo Install JDK 21 from https://adoptium.net/
    pause
    exit /b 1
  )
)

if not exist out mkdir out
echo Compiling 100%% Pure Java EncoreDrop web app...
if defined JDK_BIN (
  "%JDK_BIN%\javac.exe" -d out src\encoredrop\model\*.java src\encoredrop\service\*.java src\encoredrop\view\*.java src\encoredrop\server\*.java
) else (
  javac -d out src\encoredrop\model\*.java src\encoredrop\service\*.java src\encoredrop\view\*.java src\encoredrop\server\*.java
)
if errorlevel 1 (
  echo [ERROR] Compilation failed.
  pause
  exit /b 1
)

echo Launching EncoreDrop at http://localhost:8080 ...
start "" "http://localhost:8080"
if defined JDK_BIN (
  "%JDK_BIN%\java.exe" -cp out encoredrop.server.EncoreDropApp 8080
) else (
  java -cp out encoredrop.server.EncoreDropApp 8080
)
