@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
title School HRM - Khoi chay he thong (Spring Boot + Camera AI)

cd /d "%~dp0"

echo ========================================================================
echo    SCHOOL HRM - KHOI CHAY HE THONG 1-CLICK (WEB + CAMERA GIA LAP AI)
echo ========================================================================
echo.

REM 1. Tu dong tim JDK 17+ (uu tien JDK 17/21 neu may dang mac dinh Java 8)
set "FOUND_JDK="
for /d %%D in ("C:\Program Files\Java\jdk-17*" "C:\Program Files\Java\jdk-21*" "C:\Program Files\Eclipse Adoptium\jdk-17*" "C:\Program Files\Microsoft\jdk-17*") do (
    if exist "%%~D\bin\java.exe" (
        set "FOUND_JDK=%%~D"
        goto :jdk_found
    )
)

:jdk_found
if defined FOUND_JDK (
    set "JAVA_HOME=%FOUND_JDK%"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
    echo [OK] Su dung JDK: %JAVA_HOME%
) else (
    echo [INFO] Khong tim thay thu muc JDK 17 mac dinh, su dung JAVA_HOME hien tai: %JAVA_HOME%
)

REM Kiem tra java co san khong
java -version >nul 2>&1
if errorlevel 1 (
    echo [LOI] Khong tim thay Java! Vui long cai dat JDK 17 tro len.
    pause
    exit /b 1
)

REM 2. Kiem tra PostgreSQL cong 5432
powershell -NoProfile -Command "if (Test-NetConnection -ComputerName 127.0.0.1 -Port 5432 -InformationLevel Quiet -WarningAction SilentlyContinue) { exit 0 } else { exit 1 }" >nul 2>&1
if errorlevel 1 (
    echo [CANH BAO] Khong ket noi duoc PostgreSQL tren cong 5432. Hay dam bao dich vu PostgreSQL dang chay!
) else (
    echo [OK] PostgreSQL dang hoat dong tren cong 5432.
)

REM 3. Kiem tra Python nhung doc lap (khong can cai Python tren may)
if exist "%~dp0cam-simulation\python_embed\python.exe" (
    echo [OK] Da san sang Python nhung doc lap: cam-simulation\python_embed\python.exe
) else (
    echo [CANH BAO] Khong tim thay cam-simulation\python_embed\python.exe (se fallback sang Python he thong).
)

echo.
echo [INFO] Dang khoi dong Spring Boot (http://localhost:8080) va tu dong mo Camera gia lap...
echo [INFO] Trinh duyet se tu dong mo khi server san sang. Nhan Ctrl+C trong cua so nay de tat ca he thong.
echo.

REM 4. Tu dong cho cong 8080 mo roi bat trinh duyet vao trang dang nhap
start "" /b powershell -NoProfile -WindowStyle Hidden -Command "for ($i=0; $i -lt 90; $i++) { try { $tcp = New-Object System.Net.Sockets.TcpClient('127.0.0.1', 8080); $tcp.Close(); Start-Process 'http://localhost:8080/login'; break } catch { Start-Sleep -Seconds 1 } }"

REM 5. Khoi chay Spring Boot (CameraSimulationLifecycleManager se tu dong bat Camera gia lap)
call "%~dp0mvnw.cmd" spring-boot:run "-DskipTests"

if errorlevel 1 (
    echo.
    echo [LOI] He thong dung dot ngot voi ma loi %errorlevel%.
    pause
)

endlocal
