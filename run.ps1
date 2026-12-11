# Online Project Management Tool - Enterprise Server Launcher
Write-Host "=========================================================================" -ForegroundColor Cyan
Write-Host "  Online Project Management Tool - Enterprise Server Launcher" -ForegroundColor Cyan
Write-Host "=========================================================================" -ForegroundColor Cyan
Write-Host ""

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    if (Test-Path "$env:USERPROFILE\.jdks") {
        $candidates += Get-ChildItem "$env:USERPROFILE\.jdks" -Directory |
            Sort-Object Name -Descending |
            ForEach-Object { $_.FullName }
    }
    foreach ($dir in $candidates) {
        if (Test-Path "$dir\bin\javac.exe") {
            $env:PATH = "$dir\bin;" + $env:PATH
            break
        }
    }
}

if (-not (Test-Path "target\classes")) {
    New-Item -ItemType Directory -Path "target\classes" -Force | Out-Null
}

Write-Host "[1/3] Compiling Java source files..." -ForegroundColor Yellow
$javaFiles = Get-ChildItem -Path "src/main/java" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName.Replace('\\', '/') }
$javaFiles | Set-Content -Path "sources.txt" -Encoding utf8

$sources = Get-Content sources.txt
& javac -encoding UTF-8 -d target/classes $sources
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Compilation failed. Please review error output above." -ForegroundColor Red
    Remove-Item "sources.txt" -ErrorAction SilentlyContinue
    exit $LASTEXITCODE
}
Remove-Item "sources.txt" -ErrorAction SilentlyContinue
Write-Host "[OK] Compilation successful." -ForegroundColor Green

Write-Host "[2/3] Syncing schema and configuration resources..." -ForegroundColor Yellow
Copy-Item "src/main/resources/*" "target/classes/" -Force -ErrorAction SilentlyContinue

Write-Host "[3/3] Launching HTTP Application Server on http://localhost:8080..." -ForegroundColor Green
Start-Process "http://localhost:8080"

& java -cp target/classes com.pmtool.AppServer
