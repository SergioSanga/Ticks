@echo off
REM Setup script to enable git hooks (Windows)
REM Run this once after cloning the repository

echo Configuring git hooks...
git config core.hooksPath .githooks

echo Done! Git hooks are now enabled.
echo.
echo Commit format: type(scope): description
echo Branch format: type/description
