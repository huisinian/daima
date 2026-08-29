param([Parameter(Mandatory=$true)][string]$OutputPath)
$ErrorActionPreference = 'Stop'
$source = Join-Path $PSScriptRoot 'WindowsLauncher.cs'
if (Test-Path -LiteralPath $OutputPath) { Remove-Item -LiteralPath $OutputPath -Force }
Add-Type -Path $source -OutputAssembly $OutputPath -OutputType WindowsApplication -ReferencedAssemblies @('System.dll','System.Windows.Forms.dll')
if (-not (Test-Path -LiteralPath $OutputPath)) { throw 'Windows launcher build failed' }
Write-Host "WINDOWS LAUNCHER BUILT: $OutputPath" -ForegroundColor Green
