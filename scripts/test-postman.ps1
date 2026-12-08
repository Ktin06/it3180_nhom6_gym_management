# Chạy một collection với timeout từng request lấy từ environment (mili giây).
param(
    [Parameter(Mandatory)][string]$Collection,
    [string]$Environment = "$PSScriptRoot/../postman/local.postman_environment.json",
    [string]$Folder
)

$ErrorActionPreference = 'Stop'
$config = Get-Content -LiteralPath $Environment -Raw -Encoding utf8 | ConvertFrom-Json
$setting = @($config.values | Where-Object { $_.key -eq 'testTimeout' -and $_.enabled -ne $false })
$timeoutMs = 0
if ($setting.Count -ne 1 -or -not [int]::TryParse($setting[0].value, [ref]$timeoutMs) -or $timeoutMs -le 0) {
    throw 'Expected one enabled testTimeout with a positive integer value in milliseconds.'
}

$arguments = @('--yes', 'newman@6.2.3', 'run', $Collection, '-e', $Environment, '--timeout-request', $timeoutMs)
if ($Folder) { $arguments += @('--folder', $Folder) }
$npx = Get-Command npx -CommandType Application | Select-Object -First 1
& $npx.Source @arguments
exit $LASTEXITCODE
