@echo off
echo Compiling project...
"C:\Program Files\Android\Android Studio\jbr\bin\javac.exe" *.java
if %errorlevel% equ 0 (
    echo Compilation successful! Running game...
    "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" App
) else (
    echo.
    echo Compilation failed.
    pause
)
