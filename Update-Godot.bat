@echo off
rem Bere najnoviszu versiju z GitHub. Vlasni zminy lyszajutsja na misci.
setlocal
title Alanec - Update
cd /d "%~dp0"
(
  where git >nul 2>nul || (echo Git is not installed: https://git-scm.com/download/win & pause & exit /b 1)
  rem Odyn raz: projekt pereizhdzhaje z teky godot u korin.
  if exist "godot\project.godot" (
    tasklist | find /i "godot" >nul && (echo Please close Godot completely and run this file again. & pause & exit /b 1)
    del /q "godot\*.idsig" 2>nul
    git checkout -q -- "godot/export_presets.cfg"
    if exist "godot\*.apk" move /y "godot\*.apk" . >nul
  )
  echo Checking GitHub...
  git remote set-branches origin main
  git fetch origin main || (echo No connection to GitHub. & pause & exit /b 1)
  git add -A
  git diff --cached --quiet FETCH_HEAD && (git reset -q FETCH_HEAD & echo. & echo DONE. You already have the latest version. & pause & exit /b 0)
  git -c merge.directoryRenames=true pull --rebase --autostash origin main || (echo. & echo Something went wrong. Send a screenshot of this window to Claude. & pause & exit /b 1)
  rem Jakshcho zminy zitknulysja: beremo versiju z GitHub, vlasna kopija lyshajetsja v teci _my_versions.
  for /f "delims=" %%f in ('git diff --name-only --diff-filter=U') do (
    if not exist "_my_versions" mkdir "_my_versions"
    type nul > "_my_versions\.gdignore"
    git show ":3:%%f" > "_my_versions\%%~nxf"
    git checkout -q HEAD -- "%%f"
    echo.
    echo CONFLICT: %%f
    echo The GitHub version is used. Your copy is saved in _my_versions. Tell Claude about it.
  )
  git reset -q
  git branch -M main
  git branch -q -u origin/main
  if exist "godot\.godot" if not exist ".godot" move "godot\.godot" ".godot" >nul
  if exist "godot\android" if not exist "android" move "godot\android" "android" >nul
  if exist "godot" rmdir "godot" 2>nul
  echo.
  echo DONE. The project is here: %~dp0project.godot
  pause
  exit /b 0
)
