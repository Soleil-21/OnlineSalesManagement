@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
(for /r src\main\java %%f in (*.java) do @echo "%%f") > out\sources.txt
javac --release 21 -encoding UTF-8 -d out @out\sources.txt src\test\java\SalesControllerTest.java
if errorlevel 1 exit /b 1
java -cp out SalesControllerTest
exit /b %errorlevel%
