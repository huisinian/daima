param([Parameter(Mandatory=$true)][string]$RunnableRoot)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$dist = Join-Path $repoRoot 'frontend\dist'
$static = Join-Path $repoRoot 'backend\src\main\resources\static'
$runtimeFrontend = Join-Path $RunnableRoot 'frontend'
$jar = Join-Path $RunnableRoot 'app.jar'

foreach ($path in @($dist, $static, $runtimeFrontend, $jar)) {
  if (-not (Test-Path -LiteralPath $path)) { throw "Required package path is missing: $path" }
}

$distIndex = Get-Content -Raw -Encoding UTF8 (Join-Path $dist 'index.html')
$staticIndex = Get-Content -Raw -Encoding UTF8 (Join-Path $static 'index.html')
$runtimeIndex = Get-Content -Raw -Encoding UTF8 (Join-Path $runtimeFrontend 'index.html')
if ($distIndex -ne $staticIndex) { throw 'Backend static index does not match the latest frontend build' }
if ($distIndex -ne $runtimeIndex) { throw 'Runnable frontend index does not match the latest frontend build' }

$loginAsset = Get-ChildItem (Join-Path $dist 'assets') -Filter 'Login-*.css' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $loginAsset) { throw 'Latest login CSS asset is missing from frontend build' }
if (-not (Test-Path -LiteralPath (Join-Path $runtimeFrontend "assets\$($loginAsset.Name)"))) { throw 'Runnable frontend is missing latest login CSS asset' }

$javaHome = Join-Path $repoRoot '.tools\jdk17\jdk-17.0.20+8'
$jarTool = Join-Path $javaHome 'bin\jar.exe'
$entries = & $jarTool tf $jar
if ($LASTEXITCODE -ne 0) { throw 'Unable to inspect runnable app.jar' }
$expected = "BOOT-INF/classes/static/assets/$($loginAsset.Name)"
if ($entries -notcontains $expected) { throw "Runnable app.jar is missing $expected" }

Write-Host "WINDOWS PACKAGE VERIFIED: $($loginAsset.Name)" -ForegroundColor Green
