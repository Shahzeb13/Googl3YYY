@echo off
setlocal

set "LIB_DIR=lib"
set "JSOUP_JAR=%LIB_DIR%\jsoup-1.18.1.jar"

if not exist "%LIB_DIR%" mkdir "%LIB_DIR%"

if not exist "%JSOUP_JAR%" (
    echo Downloading jsoup...
    powershell -Command "Invoke-WebRequest -Uri 'https://jsoup.org/packages/jsoup-1.18.1.jar' -OutFile '%JSOUP_JAR%' -UseBasicParsing"
)

set "CP=%JSOUP_JAR%"

echo Compiling...
javac -cp "%CP%" -d target\classes src\main\java\com\searchengine\*.java

if "%1"=="" (
    echo Commands: crawl, index, server, all
) else (
    echo Running: %1
    java -cp "%CP%;target\classes" com.searchengine.Main %1
)
