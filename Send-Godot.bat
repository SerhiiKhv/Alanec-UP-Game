@echo off
rem Zberigaje tvoji zminy, dodaje novi zminy z GitHub i vidpravljaje vse razom.
setlocal
title Alanec Godot - Send
cd /d "%~dp0"
(
  where git >nul 2>nul || (echo Git is not installed: https://git-scm.com/download/win & pause & exit /b 1)
  git add -A
  echo Your changes:
  git diff --cached --stat
  git diff --cached --quiet || git commit -q -m "Owner changes from PC" || (echo. & echo Could not save the changes. Send a screenshot of this window to Claude. & pause & exit /b 1)
  git pull --rebase origin godot-core || (git rebase --abort & echo. & echo The same place was changed twice, or there is no connection. & echo Your work is safe on this PC. Send a screenshot of this window to Claude. & pause & exit /b 1)
  git push origin HEAD:godot-core || (echo. & echo Could not send to GitHub. Your work is safe on this PC. Send a screenshot to Claude. & pause & exit /b 1)
  echo.
  echo DONE. Your changes are on GitHub.
  pause
  exit /b 0
)
