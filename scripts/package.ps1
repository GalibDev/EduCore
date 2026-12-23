param([switch]$SkipBuild)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (-not $SkipBuild) {
  & mvn.cmd clean verify
  if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
}
New-Item -ItemType Directory -Force dist,dist/config,dist/database | Out-Null
Copy-Item target/school-management-1.4.0.jar dist/school-management.jar
Copy-Item run.cmd,README.md,THIRD-PARTY-NOTICES.md,VERIFICATION.md dist
Copy-Item config/database.properties.example dist/config
Copy-Item database/*.sql dist/database
Copy-Item docs dist -Recurse -Force
# Optional self-contained Windows runtime: pass a JDK 21 installation in JAVA_HOME.
if ($env:JAVA_HOME -and -not (Test-Path dist/runtime)) {
  & "$env:JAVA_HOME/bin/jlink.exe" --add-modules java.desktop,java.sql,java.naming,java.management,java.security.jgss,jdk.crypto.ec --strip-debug --no-header-files --no-man-pages --output dist/runtime
  if ($LASTEXITCODE -ne 0) { throw 'Runtime creation failed' }
}
Compress-Archive -Path dist/* -DestinationPath SchoolManagementSystem-Windows.zip -Force
