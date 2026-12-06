param([string]$ConfigFile = '', [switch]$Initialize)
. "$PSScriptRoot/environment.ps1"
if (!$ConfigFile) { $ConfigFile = Join-Path $ProjectRoot '.env' }
Import-DuckyEnvironment $ConfigFile
Find-DuckyJava
Invoke-DuckyMaven @('-q','-DskipTests','compile','dependency:build-classpath','-Dmdep.outputFile=target/classpath.txt')
$classpath = (Get-Content "$ProjectRoot/target/classpath.txt" -Raw).Trim()
Push-Location $ProjectRoot
try {
    $parameters = @('-cp',"target/classes;$classpath",'com.ducky.booking.setup.DatabaseSetup')
    if ($Initialize) { $parameters += '--initialize' }
    & "$env:JAVA_HOME/bin/java.exe" @parameters
    if ($LASTEXITCODE -ne 0) { throw 'Database setup/check failed. Check private config locally.' }
} finally { Pop-Location }
