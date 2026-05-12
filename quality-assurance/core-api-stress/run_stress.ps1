$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$scriptDir = Join-Path $root "core-api-stress"

Write-Host "== QA Smoke ==" -ForegroundColor Cyan
node (Join-Path $scriptDir "qa_smoke_and_seed.js")

Write-Host ""
Write-Host "== k6 Load Test ==" -ForegroundColor Cyan
Write-Host "如果本机未安装 k6，本步骤会失败，请在具备 k6 的环境中执行。"
k6 run (Join-Path $scriptDir "k6_core_api_load.js")
