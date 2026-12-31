@echo off
setlocal EnableExtensions

set "ROOT=%~dp0"
set "PORT=%~1"
set "AUTO_PORT=0"
if not defined PORT (
    set "PORT=8080"
    set "AUTO_PORT=1"
)
if not defined OPEN_BROWSER set "OPEN_BROWSER=1"
pushd "%ROOT%" >nul || (
    echo ERROR: Could not open project directory.
    exit /b 1
)

echo [1/6] Checking prerequisites...
where java.exe >nul 2>nul || goto missing_java
powershell -NoProfile -Command "$line = java -XshowSettings:properties -version 2>&1 | Select-String 'java.specification.version' | Select-Object -First 1; if ($line -and $line.Line -match '=\s*(\d+)') { if ([int]$Matches[1] -ge 17) { exit 0 } }; exit 1"
if errorlevel 1 (
    echo ERROR: Java 17 or newer is required.
    goto failed
)

where node.exe >nul 2>nul || goto missing_node
where npm.cmd >nul 2>nul || goto missing_node
for /f "delims=" %%V in ('node -p "parseInt(process.versions.node.split('.')[0], 10)"') do set "NODE_MAJOR=%%V"
if not defined NODE_MAJOR (
    echo ERROR: Could not determine the Node.js version.
    goto failed
)
if %NODE_MAJOR% LSS 18 (
    echo ERROR: Node.js 18 or newer is required.
    goto failed
)

set "MVN="
for /f "delims=" %%M in ('where mvn.cmd 2^>nul') do if not defined MVN set "MVN=%%M"
if not defined MVN if exist "C:\Tools\apache-maven-3.9.9\bin\mvn.cmd" set "MVN=C:\Tools\apache-maven-3.9.9\bin\mvn.cmd"
if not defined MVN goto missing_maven

if not "%PORT%"=="" (
    echo(%PORT%| findstr /r "^[0-9][0-9]*$" >nul || (
        echo ERROR: Port must be a number from 1 through 65535.
        goto failed
    )
)
if %PORT% LSS 1 (
    echo ERROR: Port must be between 1 and 65535.
    goto failed
)
if %PORT% GTR 65535 (
    echo ERROR: Port must be between 1 and 65535.
    goto failed
)

if not exist "%ROOT%data\Competitor_Beta_Delivery_Orders.csv" goto missing_data
if not exist "%ROOT%data\Competitor_Beta_Vehicle_Master.csv" goto missing_data
if not exist "%ROOT%data\Competitor_Beta_Zone_Distance_Matrix.csv" goto missing_data

echo [2/6] Checking port %PORT%...
set "SELECTED_PORT="
set "PORT_RESULT=%TEMP%\smart-delivery-port-%RANDOM%-%RANDOM%.txt"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$requested = %PORT%; $auto = %AUTO_PORT% -eq 1; $owners = @(Get-NetTCPConnection -LocalPort $requested -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique); $processes = @(foreach ($owner in $owners) { Get-CimInstance Win32_Process -Filter ('ProcessId = ' + $owner) }); $unrelated = @($processes | Where-Object { !$_.ProcessId -or $_.Name -ne 'java.exe' -or $_.CommandLine -notmatch 'com\.logismart\.App' }); if ($unrelated.Count -gt 0 -and !$auto) { [Console]::Error.WriteLine('Port ' + $requested + ' is used by an unrelated process; leaving it running.'); exit 3 }; if ($unrelated.Count -gt 0) { $requested = $null; for ($candidate = 8081; $candidate -le 8090; $candidate++) { if (-not (Get-NetTCPConnection -LocalPort $candidate -State Listen -ErrorAction SilentlyContinue)) { $requested = $candidate; break } }; if (-not $requested) { [Console]::Error.WriteLine('Port 8080 is occupied and no fallback port from 8081 through 8090 is available.'); exit 5 } }; foreach ($process in $processes) { if ($process -and $process.Name -eq 'java.exe' -and $process.CommandLine -match 'com\.logismart\.App') { Stop-Process -Id $process.ProcessId -Force -ErrorAction Stop; Write-Host ('Stopped prior project server PID ' + $process.ProcessId) } }; Start-Sleep -Seconds 1; if (Get-NetTCPConnection -LocalPort $requested -State Listen -ErrorAction SilentlyContinue) { [Console]::Error.WriteLine('Port ' + $requested + ' is still occupied.'); exit 4 }; [System.IO.File]::WriteAllText($env:PORT_RESULT, [string]$requested)"
if errorlevel 1 (
    del "%PORT_RESULT%" >nul 2>nul
    goto port_error
)
if exist "%PORT_RESULT%" set /p SELECTED_PORT=<"%PORT_RESULT%"
del "%PORT_RESULT%" >nul 2>nul
if not defined SELECTED_PORT goto port_error
if not "%PORT%"=="%SELECTED_PORT%" echo Port %PORT% is occupied by another service; using available port %SELECTED_PORT%.
set "PORT=%SELECTED_PORT%"

echo [3/6] Installing web dependencies...
pushd "%ROOT%web" >nul
call npm.cmd ci
if errorlevel 1 (
    popd
    echo ERROR: npm ci failed.
    goto failed
)

echo [4/6] Building the dashboard...
call npm.cmd run build
if errorlevel 1 (
    popd
    echo ERROR: Dashboard build failed.
    goto failed
)
popd

echo [5/6] Running Maven tests and packaging the app...
call "%MVN%" -f "%ROOT%pom.xml" package
if errorlevel 1 (
    echo ERROR: Maven tests or package build failed.
    goto failed
)

echo [6/6] Starting the application...
start "Smart Delivery Route Optimization" /D "%ROOT%" java.exe -Dport=%PORT% -Ddata.dir="%ROOT%data" -cp "%ROOT%target\classes" com.logismart.App
powershell -NoProfile -ExecutionPolicy Bypass -Command "$uri = 'http://127.0.0.1:%PORT%/api/optimize'; for ($i = 0; $i -lt 30; $i++) { try { $response = Invoke-WebRequest -UseBasicParsing -Uri $uri -TimeoutSec 3; if ($response.StatusCode -eq 200) { exit 0 } } catch {}; Start-Sleep -Seconds 1 }; exit 1"
if errorlevel 1 (
    echo ERROR: App did not become ready. Check the Java console for details.
    goto failed
)

echo Ready: http://localhost:%PORT%
if "%OPEN_BROWSER%"=="1" start "" "http://localhost:%PORT%"
popd
exit /b 0

:missing_java
echo ERROR: Java was not found on PATH. Install Java 17 or newer.
goto failed

:missing_node
echo ERROR: Node.js 18+ and npm were not found on PATH.
goto failed

:missing_maven
echo ERROR: Maven was not found. Add mvn.cmd to PATH or install it at C:\Tools\apache-maven-3.9.9.
goto failed

:missing_data
echo ERROR: One or more Competitor Beta CSV files are missing from the data directory.
goto failed

:port_error
echo ERROR: Could not safely select port %PORT%.
goto failed

:failed
popd
exit /b 1
