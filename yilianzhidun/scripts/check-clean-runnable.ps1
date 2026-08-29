param([Parameter(Mandatory=$true)][string]$TargetRoot)
$ErrorActionPreference = 'Stop'
$allowed = @('runtime','frontend','data','app.jar','启动.exe','启动.bat','MedicalReferral.exe','使用说明.txt')
$actual = Get-ChildItem -Force -LiteralPath $TargetRoot | Select-Object -ExpandProperty Name
foreach ($name in $actual) { if ($name -notin $allowed) { throw "Unexpected package entry: $name" } }
foreach ($name in @('runtime','frontend','data','app.jar','启动.exe','启动.bat','使用说明.txt')) {
  if (-not (Test-Path -LiteralPath (Join-Path $TargetRoot $name))) { throw "Missing package entry: $name" }
}
if ((Get-Item -LiteralPath (Join-Path $TargetRoot 'app.jar')).Length -lt 1MB) { throw 'app.jar is unexpectedly small' }
if (-not (Test-Path -LiteralPath (Join-Path $TargetRoot 'frontend\index.html'))) { throw 'frontend index is missing' }
if (-not (Test-Path -LiteralPath (Join-Path $TargetRoot 'runtime\bin\java.exe'))) { throw 'bundled Java runtime is missing' }
$launcherSource = Get-Content -Raw -LiteralPath (Join-Path (Split-Path -Parent $PSScriptRoot) 'scripts\WindowsLauncher.cs')
if ($launcherSource -notmatch 'Port = 18088') { throw 'clean launcher must use its dedicated port 18088' }
Write-Host 'CLEAN RUNNABLE STRUCTURE VERIFIED' -ForegroundColor Green
