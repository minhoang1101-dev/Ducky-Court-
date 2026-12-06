. "$PSScriptRoot/environment.ps1"
$pidFile = Join-Path $ProjectRoot '.runtime/tomcat/ducky.pid'
if (!(Test-Path $pidFile)) { Write-Host 'Khong co tien trinh Ducky da ghi nhan.'; exit }
$id = [int](Get-Content $pidFile)
$process = Get-CimInstance Win32_Process -Filter "ProcessId = $id"
if ($process -and $process.CommandLine -like '*org.apache.catalina.startup.Bootstrap*' -and $process.CommandLine.Contains($ProjectRoot)) { Stop-Process -Id $id; Write-Host 'Da dung Ducky.' }
elseif ($process) { throw 'PID thuoc tien trinh khac; khong dung.' }
Remove-Item -LiteralPath $pidFile
