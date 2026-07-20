@echo off
setlocal

set "DB_DIR=%USERPROFILE%\.ambulanta"
set "DB_FILE=clinic.db"
set "BACKUP_ROOT=C:\Users\Wojo\Desktop\"
set "BACKUP_DIR=%BACKUP_ROOT%ambulanta-backup"
set "TIMESTAMP=%DATE:~-4,4%-%DATE:~-10,2%-%DATE:~-7,2%_%TIME:~0,2%-%TIME:~3,2%-%TIME:~6,2%"
set "TIMESTAMP=%TIMESTAMP: =0%"

if not exist "%DB_DIR%\%DB_FILE%" (
    echo Baza nije pronadjena na %DB_DIR%\%DB_FILE%
    pause
    exit /b 1
)

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"

copy "%DB_DIR%\%DB_FILE%" "%BACKUP_DIR%\clinic_%TIMESTAMP%.db" >nul

echo Backup kreiran: %BACKUP_DIR%\clinic_%TIMESTAMP%.db

:: obrisi backup starije od 30 dana
forfiles /p "%BACKUP_DIR%" /m *.db /d -30 /c "cmd /c del @file" >nul 2>&1

pause
