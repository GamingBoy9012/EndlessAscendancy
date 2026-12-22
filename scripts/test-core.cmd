@echo off
setlocal
cd /d "%~dp0.."
if not exist build\core-checks mkdir build\core-checks
javac -d build\core-checks src\main\java\dev\endless\ascendancy\core\Affixes.java src\main\java\dev\endless\ascendancy\core\Challenges.java src\main\java\dev\endless\ascendancy\core\Progression.java src\main\java\dev\endless\ascendancy\core\Skills.java src\test\java\dev\endless\ascendancy\CoreChecks.java
if errorlevel 1 exit /b 1
java -cp build\core-checks dev.endless.ascendancy.CoreChecks
