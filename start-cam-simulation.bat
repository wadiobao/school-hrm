@echo off
chcp 65001 >nul
title School HRM - May Cham Cong Camera AI (One-Click)

set "ROOT_DIR=%~dp0"
set "CAM_DIR=%ROOT_DIR%cam-simulation"
set "EMBED_PY=%CAM_DIR%\python_embed\python.exe"
set "SCRIPT=%CAM_DIR%\camera_client.py"

if not exist "%SCRIPT%" (
    echo [LOI] Khong tim thay file: "%SCRIPT%"
    pause
    exit /b 1
)

set "PYTHONHOME="
set "PYTHONPATH="
set "PYTHONUTF8=1"
if "%HRM_FACE_API_URL%"=="" set "HRM_FACE_API_URL=http://localhost:8080/api/v1/attendance/scan-face"

cd /d "%CAM_DIR%"

if exist "%EMBED_PY%" (
    echo [SCHOOL-HRM] Dang khoi chay Camera AI bang Python nhung doc lap...
    echo [SCHOOL-HRM] API: %HRM_FACE_API_URL%
    "%EMBED_PY%" "%SCRIPT%" %*
) else (
    echo [SCHOOL-HRM] Khong thay python_embed, thu chay bang Python he thong...
    python "%SCRIPT%" %*
)

if errorlevel 1 (
    echo.
    echo [LOI] Camera AI da dung voi ma loi %ERRORLEVEL%.
    pause
)
