$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$projectRoot = Split-Path -Parent (Split-Path -Parent $root)
$resources = Join-Path $projectRoot 'res'
$build = Join-Path $root '.test-build'
$pushedLocation = $false
if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Path $build | Out-Null
try {
    $main = @(Get-ChildItem -Path $root -Filter '*.java' -File | ForEach-Object { $_.FullName })
    $tests = @(Get-ChildItem -Path (Join-Path $root 'tests') -Filter '*.java' -File | ForEach-Object { $_.FullName })
    $sources = $main + $tests
    & javac -source 8 -target 8 -d $build $sources
    if ($LASTEXITCODE -ne 0) { throw 'javac failed.' }
    $suites = @('CardSystemTest', 'CardLoadoutTest', 'CardRewardTest', 'CardEffectTest', 'CardAdvancedMechanicsTest', 'CardStatusTest')
    Push-Location $root
    $pushedLocation = $true
    foreach ($suite in $suites) {
        Write-Host "=== $suite ==="
        & java -Djava.awt.headless=true -cp "$build;$resources" "cardsystem.tests.$suite"
        if ($LASTEXITCODE -ne 0) { throw "$suite failed." }
    }
} finally {
    if ($pushedLocation) { Pop-Location }
    if (Test-Path $build) { Remove-Item $build -Recurse -Force }
}
