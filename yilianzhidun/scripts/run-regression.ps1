$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$javaHome = Resolve-Path (Join-Path $repoRoot '.tools\jdk17\jdk-17.0.20+8')
$maven = Resolve-Path (Join-Path $repoRoot '.tools\apache-maven-3.9.9\bin\mvn.cmd')
$mavenRepo = Join-Path $repoRoot '.tools\m2'
$env:JAVA_HOME = $javaHome.Path

Write-Host '[1/6] Mini-program source contract'
Push-Location (Join-Path $repoRoot 'miniprogram')
try { & npm.cmd run check:contract; if ($LASTEXITCODE -ne 0) { throw 'Mini-program contract failed' } } finally { Pop-Location }

Write-Host '[2/6] Backend tests and package'
& $maven.Path "-Dmaven.repo.local=$mavenRepo" -q -f (Join-Path $repoRoot 'backend\pom.xml') clean package
if ($LASTEXITCODE -ne 0) { throw 'Backend regression failed' }

Write-Host '[3/6] PC Web production build'
Push-Location (Join-Path $repoRoot 'frontend')
try { & npm.cmd run build; if ($LASTEXITCODE -ne 0) { throw 'PC Web build failed' } } finally { Pop-Location }

Write-Host '[4/6] WeChat mini-program production build'
$env:VITE_API_BASE_URL = 'http://localhost:8081/api'
$env:VITE_WECHAT_ADAPTER = 'mock'
Push-Location (Join-Path $repoRoot 'miniprogram')
try {
  & npm.cmd run build:mp-weixin
  if ($LASTEXITCODE -ne 0) { throw 'Mini-program build failed' }
} finally {
  Pop-Location
  Remove-Item Env:VITE_API_BASE_URL -ErrorAction SilentlyContinue
  Remove-Item Env:VITE_WECHAT_ADAPTER -ErrorAction SilentlyContinue
}

Write-Host '[5/6] Mini-program artifact check'
Push-Location (Join-Path $repoRoot 'miniprogram')
try { & npm.cmd run check:artifact; if ($LASTEXITCODE -ne 0) { throw 'Mini-program artifact check failed' } } finally { Pop-Location }

Write-Host '[6/6] Secret and repository checks'
$trackedEnv = & git -c "safe.directory=$repoRoot" -C $repoRoot ls-files '.env' '.env.*'
$unsafeEnv = $trackedEnv | Where-Object { $_ -notmatch '\.example$' }
if ($unsafeEnv) { throw "Tracked environment secret files found: $($unsafeEnv -join ', ')" }
& git -c "safe.directory=$repoRoot" -C $repoRoot diff --check
if ($LASTEXITCODE -ne 0) { throw 'Git diff check failed' }
Write-Host 'REGRESSION PASSED' -ForegroundColor Green
