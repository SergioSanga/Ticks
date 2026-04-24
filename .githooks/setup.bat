@echo off

set HOOKS_DIR=.githooks
set GIT_HOOKS_DIR=.git\hooks

if not exist "%GIT_HOOKS_DIR%" (
    echo Error: .git\hooks directory not found
    exit /b 1
)

echo Setting up Git hooks...
echo.

for %%h in (commit-msg pre-commit pre-push) do (
    if exist "%HOOKS_DIR%\%%h" (
        copy /Y "%HOOKS_DIR%\%%h" "%GIT_HOOKS_DIR%\%%h" >nul
        echo ^> Installed %%h
    )
)

echo.
echo Git hooks installed successfully!
echo.
echo Hooks installed:
echo   - commit-msg: Validates commit message format
echo   - pre-commit: Runs linting and formatting
echo   - pre-push: Validates branch name and runs tests
echo.

pause
