param([Parameter(Mandatory=$true)][string]$EnvFile)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$resolved = Resolve-Path $EnvFile
$values = @{}
Get-Content $resolved | ForEach-Object {
  $line = $_.Trim()
  if ($line -and !$line.StartsWith('#') -and $line.Contains('=')) {
    $parts = $line.Split('=',2); $values[$parts[0].Trim()] = $parts[1].Trim()
  }
}
$required = 'PUBLIC_HOST','MYSQL_DATABASE','MYSQL_USER','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD','REDIS_PASSWORD','JWT_SECRET','MEDICAL_MASTER_KEY','CORS_ALLOWED_ORIGINS','MINIO_ROOT_USER','MINIO_ROOT_PASSWORD','STORAGE_ACCESS_KEY','STORAGE_SECRET_KEY','STORAGE_BUCKET'
$errors = @()
foreach ($name in $required) {
  $value = $values[$name]
  if ([string]::IsNullOrWhiteSpace($value)) { $errors += "$name is missing"; continue }
  if ($value -match 'replace-with|example-hospital|change-me') { $errors += "$name still contains a placeholder" }
}
if (($values['JWT_SECRET']).Length -lt 64) { $errors += 'JWT_SECRET must contain at least 64 characters' }
if (($values['MYSQL_PASSWORD']).Length -lt 16 -or ($values['REDIS_PASSWORD']).Length -lt 16 -or ($values['STORAGE_SECRET_KEY']).Length -lt 16) { $errors += 'Database, Redis and storage secrets must contain at least 16 characters' }
if ($values['CORS_ALLOWED_ORIGINS'] -match '\*') { $errors += 'CORS wildcard is forbidden' }
foreach ($origin in ($values['CORS_ALLOWED_ORIGINS'] -split ',')) { if ($origin -notmatch '^https://') { $errors += "CORS origin must use HTTPS: $origin" } }
if ($errors) { $errors | ForEach-Object { Write-Error $_ -ErrorAction Continue }; exit 1 }

$docker = Get-Command docker -ErrorAction SilentlyContinue
if ($docker) {
  & docker compose --env-file $resolved.Path -f (Join-Path $repoRoot 'docker-compose.prod.yml') config --quiet
  if ($LASTEXITCODE -ne 0) { throw 'Docker Compose validation failed' }
  Write-Host 'Docker Compose syntax: PASS'
} else { Write-Warning 'Docker is not installed; Compose runtime validation was skipped.' }
Write-Host 'PRODUCTION CONFIG PRECHECK PASSED' -ForegroundColor Green
