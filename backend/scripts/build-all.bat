@echo off
REM Build all microservices independently
REM Each service is a standalone Maven project

echo.
echo Building Ticks Microservices Platform
echo ==========================================
echo.

cd /d "%~dp0\.."

set SERVICES=eureka-server api-gateway auth-service message-service workspace-service notification-service
set BUILD_FAILED=0

for %%s in (%SERVICES%) do (
    echo Building %%s...
    cd %%s
    call mvn clean package -DskipTests
    if errorlevel 1 (
        echo [ERROR] %%s build failed
        set BUILD_FAILED=1
    ) else (
        echo [SUCCESS] %%s built successfully
    )
    cd ..
    echo.
)

echo ==========================================
if %BUILD_FAILED%==0 (
    echo All services built successfully!
    echo.
    echo JAR files location:
    for %%s in (%SERVICES%) do (
        echo   - %%s\target\%%s-1.0.0.jar
    )
) else (
    echo Some services failed to build
    exit /b 1
)
