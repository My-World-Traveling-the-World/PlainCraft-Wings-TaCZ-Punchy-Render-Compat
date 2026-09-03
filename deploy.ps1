param(
    [string]$Version = '0.1.6-local'
)

$ErrorActionPreference = 'Stop'

$project = Split-Path -Parent $MyInvocation.MyCommand.Path
$source = Join-Path $project "build\libs\plaincraft-wings-dimension-recovery-$Version.jar"
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$fileName = "[翅膀维度恢复]plaincraft-wings-dimension-recovery-$Version.jar"
$modRoot = 'D:\minecraft\修补mod'
$instanceMods = 'D:\minecraft\Plain Craft Launcher 2\.minecraft\versions\【云游四海】WAYFARING\mods'
$updateRoot = Join-Path $modRoot '1.6.05后续更新'

if (-not (Test-Path -LiteralPath $source)) {
    throw "Build output is missing: $source"
}

$targetDirectories = @(
    (Join-Path $modRoot '包含所有前置-CAIMEO自己写的mod\翅膀维度恢复'),
    (Join-Path $modRoot '不包含前置-CAIMEO自己写的mod\翅膀维度恢复'),
    $instanceMods,
    (Join-Path $updateRoot '翅膀维度恢复')
)

$rollbackDirectory = Join-Path $modRoot "回滚备份\wings-dimension-recovery-$stamp"
$historyDirectory = Join-Path $modRoot "1.6-RC1 构建产物\历史备份\wings-dimension-recovery-$stamp"
$backups = @()
$targets = @()

foreach ($directory in $targetDirectories) {
    New-Item -ItemType Directory -Force -Path $directory | Out-Null
}

$oldFiles = foreach ($directory in $targetDirectories) {
    Get-ChildItem -LiteralPath $directory -File -Filter '*plaincraft-wings-dimension-recovery*.jar' -ErrorAction SilentlyContinue
}

if ($oldFiles.Count -gt 0) {
    New-Item -ItemType Directory -Force -Path $rollbackDirectory | Out-Null
    New-Item -ItemType Directory -Force -Path $historyDirectory | Out-Null

    $index = 0
    foreach ($oldFile in $oldFiles) {
        $index++
        $prefix = '{0:D2}-' -f $index
        foreach ($backupRoot in @($rollbackDirectory, $historyDirectory)) {
            $backupPath = Join-Path $backupRoot ($prefix + $oldFile.Name)
            Copy-Item -LiteralPath $oldFile.FullName -Destination $backupPath -Force
            $backups += [ordered]@{
                path = $backupPath
                sha256 = (Get-FileHash -LiteralPath $backupPath -Algorithm SHA256).Hash
            }
        }
        Remove-Item -LiteralPath $oldFile.FullName -Force
    }
}

$sourceHash = (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash
foreach ($directory in $targetDirectories) {
    $target = Join-Path $directory $fileName
    Copy-Item -LiteralPath $source -Destination $target -Force
    $targetHash = (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash
    if ($targetHash -ne $sourceHash) {
        throw "SHA-256 mismatch after deployment: $target"
    }
    $targets += [ordered]@{
        path = $target
        sha256 = $targetHash
    }
}

$record = [ordered]@{
    modId = 'plaincraft_wings_dimension_recovery'
    version = $Version
    source = $source
    sha256 = $sourceHash
    backups = $backups
    targets = $targets
}
$recordPath = Join-Path $updateRoot "deployment-wings-dimension-recovery-$Version-$stamp.json"
$record | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $recordPath -Encoding utf8

Write-Host "Version: $Version"
Write-Host "SHA-256: $sourceHash"
Write-Host "Deployment record: $recordPath"
$targets | ForEach-Object { Write-Host "Deployed: $($_.path)" }
