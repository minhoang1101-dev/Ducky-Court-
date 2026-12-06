param([string]$ConfigFile = '', [int]$Port = 8080, [switch]$SkipBuild)
. "$PSScriptRoot/environment.ps1"
if (!$ConfigFile) { $ConfigFile = Join-Path $ProjectRoot '.env' }
Import-DuckyEnvironment $ConfigFile
Find-DuckyJava
if (!$SkipBuild) { Invoke-DuckyMaven @('clean','verify') }
$tomcat = 'D:\DevTools\apache-tomcat-10.1.xx\bin\catalina.bat\apache-tomcat-10.1.62'
if (!(Test-Path (Join-Path $tomcat 'bin\bootstrap.jar'))) {
    throw "Khong tim thay Tomcat tai: $tomcat"}
$instance = Join-Path $ProjectRoot '.runtime/tomcat'
$pidFile = Join-Path $instance 'ducky.pid'
if (Test-Path $pidFile) {
    $running = Get-Process -Id ([int](Get-Content $pidFile)) -ErrorAction SilentlyContinue
    if ($running) { throw 'Ducky dang chay; dung scripts/stop.ps1 truoc khi khoi dong lai.' }
}
foreach ($folder in @('conf','logs','temp','webapps','work')) { New-Item -ItemType Directory -Force "$instance/$folder" | Out-Null }
Copy-Item "$tomcat/conf/*" "$instance/conf/" -Force
[xml]$server = Get-Content "$instance/conf/server.xml"
$server.Server.port = '-1'
$server.Server.Service.Connector | Where-Object { $_.protocol -eq 'HTTP/1.1' } | ForEach-Object { $_.port = "$Port"; $_.SetAttribute('address','127.0.0.1') }
$server.Save("$instance/conf/server.xml")
Copy-Item "$ProjectRoot/target/badminton-booking.war" "$instance/webapps/badminton-booking.war" -Force
$env:CATALINA_HOME = $tomcat; $env:CATALINA_BASE = $instance
$javaArgs = @('-Dfile.encoding=UTF-8',"`"-Dcatalina.home=$tomcat`"","`"-Dcatalina.base=$instance`"","`"-Djava.io.tmpdir=$instance/temp`"",'-Djava.util.logging.manager=org.apache.juli.ClassLoaderLogManager',"`"-Djava.util.logging.config.file=$instance/conf/logging.properties`"",'-cp',"`"$tomcat/bin/bootstrap.jar;$tomcat/bin/tomcat-juli.jar`"",'org.apache.catalina.startup.Bootstrap','start')
$process = Start-Process "$env:JAVA_HOME/bin/java.exe" -ArgumentList $javaArgs -WindowStyle Hidden -WorkingDirectory $ProjectRoot -RedirectStandardOutput "$instance/logs/console-out.log" -RedirectStandardError "$instance/logs/console-error.log" -PassThru
$process.Id | Set-Content $pidFile
Write-Host "Ducky dang khoi dong: http://localhost:$Port/badminton-booking/home"
Write-Host "Log: $instance/logs"
