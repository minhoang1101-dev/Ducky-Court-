param([string]$ConfigFile = '')
. "$PSScriptRoot/environment.ps1"
if (!$ConfigFile) { $ConfigFile = Join-Path $ProjectRoot '.env' }
Import-DuckyEnvironment $ConfigFile
Find-DuckyJava
if (!$env:DEMO_ACCOUNT_PASSWORD) { throw 'Set DEMO_ACCOUNT_PASSWORD privately before running this explicit sample-data command.' }
Invoke-DuckyMaven @('-q','-DskipTests','compile','dependency:build-classpath','-Dmdep.outputFile=target/classpath.txt')
$classpath = (Get-Content "$ProjectRoot/target/classpath.txt" -Raw).Trim()
Push-Location $ProjectRoot
try {
    & "$env:JAVA_HOME/bin/java.exe" -cp "target/classes;$classpath" com.ducky.booking.setup.DemoDataSetup --seed-demo
    if ($LASTEXITCODE -ne 0) { throw 'Sample-data initialization failed. Check the error; sample inserts are transactional.' }
} finally { Pop-Location }
