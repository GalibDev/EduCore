# Convenience launcher for the already prepared, project-local development server.
# The portable distribution uses a separately installed MySQL server instead.
$ErrorActionPreference='Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$server=Join-Path (Get-Location) '.tools/mysql-8.4.13-winx64/bin/mysqld.exe'
$data=Join-Path (Get-Location) '.tools/mysql-data'
if (-not (Test-Path $server) -or -not (Test-Path $data)) { throw 'Local demo tools are absent. Follow README.md to set up MySQL.' }
if (-not (Get-NetTCPConnection -State Listen -LocalPort 3307 -ErrorAction SilentlyContinue)) {
    $base=(Join-Path (Get-Location) '.tools/mysql-8.4.13-winx64').Replace('\','/')
    $data=$data.Replace('\','/')
    Start-Process -FilePath $server -ArgumentList '--no-defaults',"--basedir=$base","--datadir=$data",'--port=3307','--bind-address=127.0.0.1','--mysqlx=OFF' -WindowStyle Hidden
    $ready=$false
    for ($attempt=0;$attempt -lt 30;$attempt++) {
        if (Get-NetTCPConnection -State Listen -LocalPort 3307 -ErrorAction SilentlyContinue) { $ready=$true; break }
        Start-Sleep -Milliseconds 500
    }
    if (-not $ready) { throw 'Local MySQL did not start. Inspect .tools/mysql-data/*.err.' }
}
& ./run.cmd
