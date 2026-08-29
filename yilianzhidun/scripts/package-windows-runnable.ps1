param([Parameter(Mandatory=$true)][string]$RunnableRoot)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$dist = (Resolve-Path (Join-Path $repoRoot 'frontend\dist')).Path
$static = (Resolve-Path (Join-Path $repoRoot 'backend\src\main\resources\static')).Path
$runnable = (Resolve-Path $RunnableRoot).Path
$runtimeFrontend = (Resolve-Path (Join-Path $runnable 'frontend')).Path
$runtimeJar = (Resolve-Path (Join-Path $runnable 'app.jar')).Path

if (-not $static.StartsWith($repoRoot, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe backend static target' }
if (-not $runtimeFrontend.StartsWith($runnable, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe runnable frontend target' }
if (-not $runtimeJar.StartsWith($runnable, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe runnable jar target' }

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backup = Join-Path $runnable "backups\windows-package-$stamp"
New-Item -ItemType Directory -Path $backup -Force | Out-Null
Copy-Item -LiteralPath $runtimeJar -Destination (Join-Path $backup 'app.jar')
Compress-Archive -Path (Join-Path $runtimeFrontend '*') -DestinationPath (Join-Path $backup 'frontend.zip') -CompressionLevel Fastest

Get-ChildItem -LiteralPath $static -Force | Remove-Item -Recurse -Force
Copy-Item -Path (Join-Path $dist '*') -Destination $static -Recurse -Force

$javaHome = (Resolve-Path (Join-Path $repoRoot '.tools\jdk17\jdk-17.0.20+8')).Path
$maven = (Resolve-Path (Join-Path $repoRoot '.tools\apache-maven-3.9.9\bin\mvn.cmd')).Path
$mavenRepo = Join-Path $repoRoot '.m2\repository'
$env:JAVA_HOME = $javaHome
& $maven "-Dmaven.repo.local=$mavenRepo" -f (Join-Path $repoRoot 'backend\pom.xml') package -DskipTests
if ($LASTEXITCODE -ne 0) { throw 'Backend package build failed; runnable package was not replaced' }

$builtJar = Get-ChildItem (Join-Path $repoRoot 'backend\target') -Filter '*.jar' | Where-Object { $_.Name -notlike '*.original' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $builtJar) { throw 'Built Spring Boot jar was not found' }

$jarTool = Join-Path $javaHome 'bin\jar.exe'
$jarEntries = & $jarTool tf $builtJar.FullName
if ($LASTEXITCODE -ne 0 -or $jarEntries -notcontains 'BOOT-INF/classes/') {
    throw 'Built jar is not an executable Spring Boot archive; runnable package was not replaced'
}

Get-ChildItem -LiteralPath $runtimeFrontend -Force | Remove-Item -Recurse -Force
Copy-Item -Path (Join-Path $dist '*') -Destination $runtimeFrontend -Recurse -Force
Copy-Item -LiteralPath $builtJar.FullName -Destination $runtimeJar -Force

Write-Host "Runnable package updated. Backup: $backup" -ForegroundColor Green
