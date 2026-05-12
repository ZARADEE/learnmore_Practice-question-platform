@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
title LearnMore Start
cd /d %~dp0

set "QUIZ_DATA_PATH=%~dp0quiz-data"
if not exist "%QUIZ_DATA_PATH%" mkdir "%QUIZ_DATA_PATH%"

set "MAVEN_REPO_LOCAL=%~dp0.m2repo"
if not exist "%MAVEN_REPO_LOCAL%" mkdir "%MAVEN_REPO_LOCAL%"

set "MONGO_READY=false"
set "REDIS_READY=false"
set "INFRA_STARTED=false"
set "DOCKER_AVAILABLE=false"
set "BACKEND_PORT=8080"
set "BACKEND_PORT_BUSY=false"
set "BACKEND_PORT_PID=unknown"
set "POWERSHELL_EXE=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
set "FRONTEND_ENV_FILE=%~dp0quiz-frontend\.env.development.local"

call :select_backend_port
if errorlevel 1 goto :port_error
call :write_frontend_env

echo ============================================
echo   LearnMore - Local Start
echo ============================================
echo.
echo [INFO] Frontend: http://localhost:5173
echo [INFO] Backend : http://localhost:%BACKEND_PORT%
echo [INFO] Swagger : http://localhost:%BACKEND_PORT%/swagger-ui.html
echo [INFO] Frontend proxy target: http://localhost:%BACKEND_PORT%
echo.

call :check_port 27017 MONGO_READY
call :check_port 6379 REDIS_READY
call :check_docker DOCKER_AVAILABLE

if /I "%DOCKER_AVAILABLE%"=="true" (
    if /I not "%MONGO_READY%"=="true" echo [INFO] MongoDB is not running. Will try to start infra.
    if /I not "%REDIS_READY%"=="true" echo [INFO] Redis is not running. Will try to start infra.
) else (
    echo [WARN] Docker is not available. Infra auto-start is skipped.
    echo [WARN] Backend startup will continue directly.
)

if /I "%DOCKER_AVAILABLE%"=="true" (
    if /I not "%MONGO_READY%"=="true" (
        call :start_infra
        if errorlevel 1 goto :infra_error
    )

    if /I not "%REDIS_READY%"=="true" (
        call :start_infra
        if errorlevel 1 goto :infra_error
    )

    if /I not "%MONGO_READY%"=="true" (
        call :wait_for_port 27017 MongoDB
        if errorlevel 1 goto :infra_error
    )

    if /I not "%REDIS_READY%"=="true" (
        call :wait_for_port 6379 Redis
        if errorlevel 1 goto :infra_error
    )
)

echo [1/2] Starting backend...
start "QuizPlatform-Backend" cmd /k "cd /d %~dp0quiz-platform && set QUIZ_DATA_PATH=%QUIZ_DATA_PATH%&& set SERVER_PORT=%BACKEND_PORT%&& mvn -Dmaven.repo.local=%MAVEN_REPO_LOCAL% -Dspring-boot.repackage.skip=true -pl quiz-app -am clean install -DskipTests && mvn -Dmaven.repo.local=%MAVEN_REPO_LOCAL% -f quiz-app\pom.xml org.springframework.boot:spring-boot-maven-plugin:run"

timeout /t 2 /nobreak >nul

echo [2/2] Starting frontend...
start "QuizPlatform-Frontend" cmd /k "cd /d %~dp0quiz-frontend && set VITE_BACKEND_PORT=%BACKEND_PORT%&& npm run dev"

echo.
echo ============================================
echo   Backend and frontend were started in new windows.
echo   Close those windows to stop the services.
echo ============================================
echo.
pause
goto :eof

:check_port
set "%~2=false"
"%POWERSHELL_EXE%" -NoProfile -ExecutionPolicy Bypass -Command "if (Test-NetConnection -ComputerName '127.0.0.1' -Port %~1 -InformationLevel Quiet) { exit 0 } else { exit 1 }" >nul 2>&1
if not errorlevel 1 set "%~2=true"
exit /b 0

:find_listen_pid
set "%~2=unknown"
for /f "tokens=5" %%p in ('netstat -ano ^| findstr /R /C:":%~1 .*LISTENING"') do (
    set "%~2=%%p"
    exit /b 0
)
exit /b 0

:select_backend_port
call :check_port 8080 BACKEND_PORT_BUSY
if /I "%BACKEND_PORT_BUSY%"=="false" (
    set "BACKEND_PORT=8080"
    exit /b 0
)

call :find_listen_pid 8080 BACKEND_PORT_PID
echo [WARN] Port 8080 is already in use. Listener PID: %BACKEND_PORT_PID%

for %%p in (8081 8082 8083 8084 8085 8090) do (
    call :check_port %%p PORT_BUSY
    if /I "!PORT_BUSY!"=="false" (
        set "BACKEND_PORT=%%p"
        echo [WARN] Backend will use port !BACKEND_PORT! instead.
        exit /b 0
    )
)

echo [ERROR] No free backend port found in 8081-8085 or 8090.
exit /b 1

:write_frontend_env
> "%FRONTEND_ENV_FILE%" (
    echo VITE_BACKEND_PORT=%BACKEND_PORT%
)
exit /b 0

:check_docker
set "%~1=false"
docker --version >nul 2>&1
if errorlevel 1 exit /b 0
docker compose version >nul 2>&1
if errorlevel 1 exit /b 0
set "%~1=true"
exit /b 0

:start_infra
if /I "%INFRA_STARTED%"=="true" exit /b 0
echo [INFO] Starting MongoDB and Redis with docker compose...
docker compose up -d mongo redis
if errorlevel 1 (
    echo [ERROR] Failed to start MongoDB and Redis.
    exit /b 1
)
set "INFRA_STARTED=true"
exit /b 0

:wait_for_port
echo [INFO] Waiting for %~2 on port %~1...
for /L %%i in (1,1,30) do (
    "%POWERSHELL_EXE%" -NoProfile -ExecutionPolicy Bypass -Command "if (Test-NetConnection -ComputerName '127.0.0.1' -Port %~1 -InformationLevel Quiet) { exit 0 } else { exit 1 }" >nul 2>&1
    if not errorlevel 1 (
        echo [INFO] %~2 is ready.
        exit /b 0
    )
    timeout /t 2 /nobreak >nul
)
echo [ERROR] %~2 did not become ready in time.
exit /b 1

:infra_error
echo.
echo [ERROR] Local infra is not ready. Start aborted.
pause
exit /b 1

:port_error
echo.
echo [ERROR] Backend port selection failed. Start aborted.
pause
exit /b 1







