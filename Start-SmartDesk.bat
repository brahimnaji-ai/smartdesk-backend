@echo off
setlocal
cd /d "%~dp0"
title SmartDesk Launcher

echo ========================================
echo          SmartDesk Launcher
echo ========================================

where node >nul 2>&1 || goto missing_tools
where npm >nul 2>&1 || goto missing_tools
where java >nul 2>&1 || goto missing_tools
where docker >nul 2>&1 || goto missing_tools

if not exist ".env" (
    copy ".env.example" ".env" >nul
    echo Created .env from the example.
    echo Edit .env and replace the three placeholder passwords, then run this launcher again.
    goto failed
)

docker info >nul 2>&1 || goto docker_failed
docker compose config --quiet || goto config_failed

echo [1/4] Installing frontend dependencies...
call npm ci --prefix frontend || goto failed
echo [2/4] Building frontend...
call npm --prefix frontend run build || goto failed
echo [3/4] Packaging Spring Boot...
call mvnw.cmd clean package -DskipTests || goto failed
echo [4/4] Starting Oracle and SmartDesk...
docker compose up --build --wait --wait-timeout 900 || goto failed

echo SmartDesk is ready.
docker compose port smartdesk-api 8080
for /f "delims=" %%P in ('docker compose port smartdesk-api 8080') do start "" "http://%%P/"
echo To stop SmartDesk, run docker compose down.
pause
exit /b 0

:missing_tools
echo Install Node.js 24, Java 25 and Docker Desktop with Compose.
goto failed

:docker_failed
echo Docker is unavailable. Start Docker Desktop and try again.
goto failed

:config_failed
echo Compose configuration is invalid. Check your local .env file.
goto failed

:failed
echo.
echo Startup stopped. Review the error above.
pause
exit /b 1
