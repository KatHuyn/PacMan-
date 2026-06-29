@echo off
"C:\Program Files\Android\Android Studio\jbr\bin\java.exe" App
if %errorlevel% neq 0 (
    echo.
    echo Game run failed. Press any key to exit.
    pause > nul
)
