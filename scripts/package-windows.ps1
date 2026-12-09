$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$buildId = Get-Date -Format 'yyyyMMdd-HHmmss-fffffff'
$workDirectory = Join-Path $projectRoot "out/package-work/$buildId"
$classes = Join-Path $workDirectory 'classes'
$inputDirectory = Join-Path $workDirectory 'input'
$release = Join-Path $projectRoot "out/releases/$buildId"
New-Item -ItemType Directory -Path $classes, $inputDirectory, $release | Out-Null

$sources = (Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src') -Recurse -Filter '*.java').FullName
& javac --release 17 -encoding UTF-8 -d $classes $sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }

$applicationJar = Join-Path $inputDirectory 'TaskOrTrouble.jar'
& jar --create --file $applicationJar --main-class Main -C $classes . -C $projectRoot assets -C $projectRoot ASSET_CREDITS.md
if ($LASTEXITCODE -ne 0) { throw 'Application JAR creation failed.' }

& jpackage --type app-image --name TaskOrTrouble --input $inputDirectory --main-jar 'TaskOrTrouble.jar' --dest $release
if ($LASTEXITCODE -ne 0) { throw 'Windows application packaging failed.' }

$appDirectory = Join-Path $release 'TaskOrTrouble'
Copy-Item -LiteralPath (Join-Path $projectRoot 'ASSET_CREDITS.md') -Destination $appDirectory
Copy-Item -LiteralPath (Join-Path $projectRoot 'assets/fonts/OFL.txt') -Destination (Join-Path $appDirectory 'PressStart2P-OFL.txt')

Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = Join-Path $release 'TaskOrTrouble-Windows.zip'
[System.IO.Compression.ZipFile]::CreateFromDirectory($appDirectory, $archive, [System.IO.Compression.CompressionLevel]::Optimal, $true)
Write-Output "Windows ZIP: $archive"
Write-Output "Windows launcher: $(Join-Path $appDirectory 'TaskOrTrouble.exe')"
