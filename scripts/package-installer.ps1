param(
    [switch]$SkipBuild,
    [string]$WixHome = $env:WIX
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$projectRoot = (Get-Location).Path
$version = '1.4.0'
if (-not $env:JAVA_HOME) { throw 'Set JAVA_HOME to a Windows x64 JDK 21 installation.' }
$jdk = (Resolve-Path $env:JAVA_HOME).Path
if (-not (Test-Path "$jdk/bin/jpackage.exe")) { throw 'jpackage.exe was not found in JAVA_HOME.' }
if (-not $WixHome -and (Test-Path '.tools/wix314/candle.exe')) { $WixHome = Join-Path $projectRoot '.tools/wix314' }
if ($WixHome) { $env:PATH = "$WixHome;$env:PATH" }
if (-not (Get-Command candle.exe -ErrorAction SilentlyContinue) -or -not (Get-Command light.exe -ErrorAction SilentlyContinue)) {
    throw 'WiX Toolset 3.14.1 is required on the build PC. Put candle.exe and light.exe on PATH or pass -WixHome.'
}
if (-not $SkipBuild) {
    & mvn.cmd clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Build or tests failed.' }
}
$jar = "target/school-management-$version.jar"
if (-not (Test-Path $jar)) { throw "Build artifact missing: $jar" }
$stage = Join-Path $projectRoot 'target/installer-input'
$images = Join-Path $projectRoot 'target/windows-image'
$output = Join-Path $projectRoot 'target/windows-installer'
# Only remove checked, project-local generated staging directories.
foreach ($generated in @($stage, $images, $output)) {
    $full = [IO.Path]::GetFullPath($generated)
    $allowed = [IO.Path]::GetFullPath((Join-Path $projectRoot 'target')) + [IO.Path]::DirectorySeparatorChar
    if (-not $full.StartsWith($allowed, [StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe staging path.' }
    if (Test-Path -LiteralPath $full) { Remove-Item -LiteralPath $full -Recurse -Force }
    New-Item -ItemType Directory -Path $full | Out-Null
}
Copy-Item $jar "$stage/school-management.jar"
Copy-Item README.md,THIRD-PARTY-NOTICES.md,VERIFICATION.md $stage
Copy-Item docs $stage -Recurse -Force
Copy-Item assets/educore.ico $stage
New-Item -ItemType Directory -Path "$stage/database","$stage/config" | Out-Null
Copy-Item database/*.sql "$stage/database"
Copy-Item config/database.properties.example "$stage/config"
$runtime = Join-Path $projectRoot 'dist/runtime'
if (-not (Test-Path "$runtime/bin/java.exe")) {
    & "$jdk/bin/jlink.exe" --add-modules java.desktop,java.sql,java.naming,java.management,java.security.jgss,jdk.crypto.ec --strip-debug --no-header-files --no-man-pages --output $runtime
    if ($LASTEXITCODE -ne 0) { throw 'Runtime creation failed.' }
}
& "$jdk/bin/jpackage.exe" --type app-image --name EduCore --app-version $version --vendor GalibDev --description 'School Management System' --input $stage --main-jar school-management.jar --main-class school.App --runtime-image $runtime --java-options '-Dschool.installed=true' --icon assets/educore.ico --dest $images
if ($LASTEXITCODE -ne 0) { throw 'Application image creation failed.' }
& "$jdk/bin/jpackage.exe" --type exe --name EduCore --app-version $version --vendor GalibDev --description 'School Management System' --app-image "$images/EduCore" --dest $output --icon assets/educore.ico --win-per-user-install --win-dir-chooser --win-shortcut --win-menu --win-menu-group EduCore --win-upgrade-uuid '3ed6c59c-1ddd-4397-a668-5e50d53f1558'
if ($LASTEXITCODE -ne 0) { throw 'Windows installer creation failed.' }
$installer = Get-ChildItem $output -Filter *.exe | Select-Object -First 1
if (-not $installer) { throw 'Installer output missing.' }
Copy-Item $installer.FullName "EduCore-Setup-$version.exe" -Force
Get-FileHash "EduCore-Setup-$version.exe" -Algorithm SHA256 | ForEach-Object { "$($_.Hash.ToLower())  EduCore-Setup-$version.exe" } | Set-Content "EduCore-Setup-$version.exe.sha256" -Encoding ascii
Write-Host "Created EduCore-Setup-$version.exe (Windows x64, bundled Java runtime)."
