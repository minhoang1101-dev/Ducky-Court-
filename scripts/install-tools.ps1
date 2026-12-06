. "$PSScriptRoot/environment.ps1"
Find-DuckyJava
$tools = Join-Path $ProjectRoot '.tools'
New-Item -ItemType Directory -Force $tools | Out-Null
$packages = @(
    @{Name='apache-maven-3.9.11'; Url='https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.zip'},
    @{Name='apache-tomcat-10.1.61'; Url='https://repo.maven.apache.org/maven2/org/apache/tomcat/tomcat/10.1.61/tomcat-10.1.61.zip'}
)
foreach ($package in $packages) {
    if (Test-Path (Join-Path $tools $package.Name)) { continue }
    $archive = Join-Path $tools ($package.Name + '.zip')
    Invoke-WebRequest $package.Url -OutFile $archive
    Expand-Archive -LiteralPath $archive -DestinationPath $tools -Force
}
Write-Host 'Maven va Tomcat da san sang. Cau hinh .env theo README truoc khi chay.'
