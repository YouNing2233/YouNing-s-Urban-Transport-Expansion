$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '../..')
try {
    $bin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin' } else { '' }
    $javac = if ($bin) { Join-Path $bin 'javac.exe' } else { 'javac.exe' }
    $java = if ($bin) { Join-Path $bin 'java.exe' } else { 'java.exe' }
    & $javac --release 17 -encoding UTF-8 -d build/beijing-route/classes common/src/main/java/younin/use/client/BeijingRouteCanvas.java tools/signpreview/signpreview/BeijingRoutePreview.java
    if ($LASTEXITCODE) { throw 'Preview compilation failed' }
    & $java '-Djava.awt.headless=true' -cp build/beijing-route/classes signpreview.BeijingRoutePreview
    if ($LASTEXITCODE) { throw 'Preview rendering failed' }
} finally {
    Pop-Location
}
