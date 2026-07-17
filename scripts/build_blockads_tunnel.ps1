$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$tunnel = Join-Path $root 'third_party\blockads-android\tunnel'
$outputDir = Join-Path $root 'android\app\libs'
$ndk = if ($env:ANDROID_NDK_HOME) { $env:ANDROID_NDK_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\sdk\ndk\26.3.11579264' }

if (-not (Test-Path -LiteralPath $tunnel)) { throw 'Vendored BlockAds tunnel source is missing' }
if (-not (Test-Path -LiteralPath $outputDir)) { New-Item -ItemType Directory -Path $outputDir | Out-Null }
if (-not (Get-Command gomobile -ErrorAction SilentlyContinue)) { throw 'Install gomobile before building the tunnel AAR' }
$env:ANDROID_NDK_HOME = $ndk
$env:ANDROID_HOME = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\sdk' }

Push-Location $tunnel
try {
    go mod download
    gomobile bind -target=android -androidapi 24 -o (Join-Path $outputDir 'tunnel.aar') .
} finally {
    Pop-Location
}
