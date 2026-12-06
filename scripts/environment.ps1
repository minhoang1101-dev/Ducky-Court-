$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path $PSScriptRoot -Parent
function Import-DuckyEnvironment([string]$File) {
    if (!(Test-Path -LiteralPath $File)) { throw "Khong tim thay file cau hinh: $File" }
    foreach ($line in Get-Content -LiteralPath $File -Encoding UTF8) {
        $entry = $line.Trim()
        if (!$entry -or $entry.StartsWith('#')) { continue }
        if ($entry -notmatch '^([A-Za-z_][A-Za-z0-9_]*)=(.*)$') { throw 'Dong cau hinh khong hop le; can TEN=gia_tri.' }
        $name = $Matches[1]; $value = $Matches[2].Trim()
        if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) { $value = $value.Substring(1,$value.Length-2) }
        [Environment]::SetEnvironmentVariable($name,$value,'Process')
    }
}
function Find-DuckyJava {
    if (!$env:JAVA_HOME) {
        $jdk = Get-ChildItem 'C:/Program Files/Java' -Directory -ErrorAction SilentlyContinue | Where-Object Name -Like 'jdk-21*' | Sort-Object Name -Descending | Select-Object -First 1
        if ($jdk) { $env:JAVA_HOME = $jdk.FullName }
    }
    if (!$env:JAVA_HOME -or !(Test-Path "$env:JAVA_HOME/bin/java.exe")) { throw 'Hay cai JDK21 va dat JAVA_HOME.' }
    $env:PATH = "$env:JAVA_HOME/bin;$env:PATH"
}
function Invoke-DuckyMaven([string[]]$Arguments) {
    $maven = Join-Path $ProjectRoot '.tools/apache-maven-3.9.11/bin/mvn.cmd'
    if (!(Test-Path $maven)) { $maven = (Get-Command mvn.cmd -ErrorAction Stop).Source }
    Push-Location $ProjectRoot
    try { & $maven @Arguments; if ($LASTEXITCODE -ne 0) { throw 'Maven build failed. See output above.' } } finally { Pop-Location }
}
