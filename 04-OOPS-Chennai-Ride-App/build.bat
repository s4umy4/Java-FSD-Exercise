@echo off
setlocal
chcp 65001 >nul
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 --release 17 -d out @sources.txt
if errorlevel 1 exit /b 1
> output.txt echo === CHENNAI RIDE APP ===
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out com.ridehailing.app.ChennaiRideApp >> output.txt 2>&1
set "APP_RESULT=%ERRORLEVEL%"
>> output.txt echo.
>> output.txt echo === SELF CHECK ===
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out com.ridehailing.check.SelfCheck >> output.txt 2>&1
set "CHECK_RESULT=%ERRORLEVEL%"
type output.txt
if not "%APP_RESULT%"=="0" exit /b %APP_RESULT%
exit /b %CHECK_RESULT%
