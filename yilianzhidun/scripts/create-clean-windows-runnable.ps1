param(
  [Parameter(Mandatory=$true)][string]$TemplateRoot,
  [Parameter(Mandatory=$true)][string]$TargetRoot
)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$template = (Resolve-Path -LiteralPath $TemplateRoot).Path
$targetParent = Split-Path -Parent $TargetRoot
$targetName = Split-Path -Leaf $TargetRoot
$resolvedParent = (Resolve-Path -LiteralPath $targetParent).Path
$target = Join-Path $resolvedParent $targetName

$allowedTargetNames = @('医疗转诊平台-新版', '医疗转诊平台-清晰修正版')
if ($targetName -notin $allowedTargetNames) { throw 'Unexpected clean package target name' }
if (-not $target.StartsWith($resolvedParent, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe clean package target' }

$requiredTemplate = @('runtime', '启动.exe', '启动.bat')
foreach ($name in $requiredTemplate) {
  if (-not (Test-Path -LiteralPath (Join-Path $template $name))) { throw "Template is missing $name" }
}

if (Test-Path -LiteralPath $target) {
  Remove-Item -LiteralPath $target -Recurse -Force
}
New-Item -ItemType Directory -Path $target | Out-Null
New-Item -ItemType Directory -Path (Join-Path $target 'frontend') | Out-Null
New-Item -ItemType Directory -Path (Join-Path $target 'data') | Out-Null

Copy-Item -LiteralPath (Join-Path $template 'runtime') -Destination (Join-Path $target 'runtime') -Recurse
Copy-Item -LiteralPath (Join-Path $template '启动.exe') -Destination (Join-Path $target '启动.exe')
Copy-Item -LiteralPath (Join-Path $template '启动.bat') -Destination (Join-Path $target '启动.bat')
if (Test-Path -LiteralPath (Join-Path $template 'MedicalReferral.exe')) {
  Copy-Item -LiteralPath (Join-Path $template 'MedicalReferral.exe') -Destination (Join-Path $target 'MedicalReferral.exe')
}

$dist = (Resolve-Path -LiteralPath (Join-Path $repoRoot 'frontend\dist')).Path
Copy-Item -Path (Join-Path $dist '*') -Destination (Join-Path $target 'frontend') -Recurse

$builtJar = Get-ChildItem (Join-Path $repoRoot 'backend\target') -Filter '*.jar' |
  Where-Object { $_.Name -notlike '*.original' } |
  Sort-Object LastWriteTime -Descending |
  Select-Object -First 1
if (-not $builtJar) { throw 'Backend executable jar is missing' }
Copy-Item -LiteralPath $builtJar.FullName -Destination (Join-Path $target 'app.jar')

Copy-Item -LiteralPath (Join-Path $template '使用说明.txt') -Destination (Join-Path $target '使用说明.txt')
$guidePath = Join-Path $target '使用说明.txt'
$guideContent = Get-Content -Raw -LiteralPath $guidePath
Set-Content -LiteralPath $guidePath -Value ($guideContent -replace '8088', '18088') -Encoding UTF8
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'build-windows-launcher.ps1') -OutputPath (Join-Path $target '启动.exe')
if ($LASTEXITCODE -ne 0) { throw 'Windows launcher compilation failed' }
Write-Host "CLEAN WINDOWS PACKAGE CREATED: $target" -ForegroundColor Green
