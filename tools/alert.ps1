# alert.ps1 : plays a sound when Claude needs you (keep it running in its own window: alert.bat)
#  - out\alert.txt written by Claude: its text is shown and a sound plays (then the file is removed)
#  - a UI step RUNNING for over 4 minutes, a build for over 20, or a request not picked up for 2: watch.bat is stuck or stopped
$out = Join-Path $PSScriptRoot 'out'
$warned = @{}
function Ring($msg) {
    $t = Get-Date -Format 'HH:mm:ss'
    Write-Host "[$t] $msg" -ForegroundColor Yellow
    for ($i = 0; $i -lt 3; $i++) { [System.Media.SystemSounds]::Exclamation.Play(); [console]::Beep(880, 300); [console]::Beep(660, 300); Start-Sleep -Milliseconds 300 }
}
function Age($f) { if (Test-Path $f) { ((Get-Date) - (Get-Item $f).LastWriteTime).TotalMinutes } else { 0 } }
function Check($key, $cond, $msg) {
    if ($cond) { if (-not $warned[$key]) { Ring $msg; $warned[$key] = $true } } else { $warned[$key] = $false }
}
Write-Host "Watching for Claude's alerts in $out (Ctrl+C to stop)"
while ($true) {
    $a = Join-Path $out 'alert.txt'
    if (Test-Path $a) { $m = (Get-Content $a -Raw); Remove-Item $a -Force; Ring ("Claude: " + $m.Trim()) }
    $ui = Join-Path $out 'ui.status'; $bs = Join-Path $out 'build.status'; $rq = Join-Path $out 'request.txt'
    Check 'ui' ((Test-Path $ui) -and ((Get-Content $ui -Raw) -match 'RUNNING') -and (Age $ui) -gt 4) 'A UI step has been running for over 4 minutes: watch.bat looks stuck. Please restart it.'
    Check 'build' ((Test-Path $bs) -and ((Get-Content $bs -Raw) -match 'RUNNING') -and (Age $bs) -gt 20) 'A build has been running for over 20 minutes: please check watch.bat.'
    Check 'req' ((Test-Path $rq) -and ((Get-Content $rq -Raw).Trim().Length -gt 0) -and (Age $rq) -gt 2) 'A request has waited over 2 minutes: watch.bat is stuck or not running. Please (re)start it.'
    Start-Sleep -Seconds 5
}
