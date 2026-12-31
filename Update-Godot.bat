@echo off
rem Bere najnoviszu versiju z GitHub. Vlasni nezberezheni zminy lyszajutsja na misci.
setlocal
title Alanec Godot
cd /d "%~dp0"
(
  where git >nul 2>nul || (echo Git is not installed: https://git-scm.com/download/win & pause & exit /b 1)
  echo Checking GitHub...
  git fetch origin godot-core || (echo No connection to GitHub. & pause & exit /b 1)
  git add -A
  git diff --cached --quiet FETCH_HEAD && (git reset -q FETCH_HEAD & echo. & echo DONE. You already have the latest version. & pause & exit /b 0)
  git reset -q
  git pull --ff-only --autostash origin godot-core || (echo. & echo Something went wrong. Send a screenshot of this window to Claude. & pause & exit /b 1)
  echo.
  echo DONE. Return to Godot, it will reload the files.
  pause
  exit /b 0
)
