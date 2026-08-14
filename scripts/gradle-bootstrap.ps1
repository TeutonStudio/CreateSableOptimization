$ErrorActionPreference = "Stop"
$Version = "9.2.1"
$Sha256 = "72f44c9f8ebcb1af43838f45ee5c4aa9c5444898b3468ab3f4af7b6076c5bc3f"
$GradleHomeRoot = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $HOME ".gradle" }
$Cache = Join-Path $GradleHomeRoot "cso-bootstrap/gradle-$Version"
$Zip = Join-Path $Cache "gradle-$Version-bin.zip"
$HomeDir = Join-Path $Cache "gradle-$Version"
$Bin = Join-Path $HomeDir "bin/gradle.bat"
if (-not (Test-Path $Bin)) {
    New-Item -ItemType Directory -Force -Path $Cache | Out-Null
    if (-not (Test-Path $Zip)) {
        Invoke-WebRequest -UseBasicParsing -Uri "https://services.gradle.org/distributions/gradle-$Version-bin.zip" -OutFile $Zip
    }
    $Actual = (Get-FileHash -Algorithm SHA256 $Zip).Hash.ToLowerInvariant()
    if ($Actual -ne $Sha256) { Remove-Item -Force $Zip; throw "Ungueltige Gradle-Pruefsumme: $Actual" }
    if (Test-Path $HomeDir) { Remove-Item -Recurse -Force $HomeDir }
    Expand-Archive -Path $Zip -DestinationPath $Cache
}
& $Bin @args
exit $LASTEXITCODE
