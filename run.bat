@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

if exist "atlas-credentials.env" (
    for /f "usebackq tokens=1,* delims==" %%A in ("atlas-credentials.env") do (
        set "line=%%A"
        if not "!line:~0,1!"=="#" (
            set "val=%%~B"
            set "%%A=!val!"
        )
    )
)

if "%MONGODB_URI%"=="" (
    echo ERROR: MONGODB_URI environment variable is not set.
    echo Set MONGODB_URI in your environment or create atlas-credentials.env from .env.example.
    exit /b 1
)

if "%MONGODB_DATABASE%"=="" set "MONGODB_DATABASE=sams_db"
echo Starting SAMS connected to database: %MONGODB_DATABASE%

if "%1"=="--seed" (
    mvn spring-boot:run -Dspring-boot.run.profiles=seed
) else (
    mvn spring-boot:run
)
