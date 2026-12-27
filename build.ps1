#requires -Version 7.4
param([string]$Paper = $env:PAPER_JAR, [string]$Jdk = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
if (!$Jdk -or !(Test-Path "$Jdk/bin/javac.exe")) { throw "Set JAVA_HOME or pass -Jdk with a JDK 25 directory." }
$Jdk = (Resolve-Path -LiteralPath $Jdk).Path
if ((& "$Jdk/bin/javac" -version) -notmatch '^javac 25([. ]|$)') { throw "Use JDK 25." }
if (!$Paper) { $Paper = "$PSScriptRoot/paper-26.3-278.jar" }
if (!(Test-Path -LiteralPath $Paper)) { throw "Pass -Paper or set PAPER_JAR to the Paper 26.3 build 278 JAR." }
$Paper = (Resolve-Path -LiteralPath $Paper).Path
if ((Get-FileHash -LiteralPath $Paper).Hash -ne "4F241CA112AC83C862EF6CCB06FA9B6F89A2E65A3CA20D0D3E0AB90815683A80") {
    throw "Expected the official Paper 26.3 build 278 JAR."
}
New-Item -Force -ItemType Directory "$PSScriptRoot/build" | Out-Null
Push-Location "$PSScriptRoot/build"
try {
    if (!(Test-Path annotations.jar)) {
        Invoke-WebRequest https://repo.maven.apache.org/maven2/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar -OutFile annotations.jar
    }
    if ((Get-FileHash annotations.jar).Hash -ne "2037BE378980D3BA9333E97955F3B2CDE392AA124D04CA73CE2EEE6657199297") {
        throw "Incorrect annotations.jar checksum"
    }
    & "$Jdk/bin/java" "-Dpaperclip.patchonly=true" -jar $Paper
    if (!(Test-Path "versions/26.3/paper-26.3.jar")) { throw "Expected Paper 26.3" }
    $cp = (Get-ChildItem libraries -Recurse -Filter *.jar).FullName -join ';'
    $cp += ";annotations.jar"
    $out = "classes-$([guid]::NewGuid())"
    & "$Jdk/bin/javac" -proc:none -encoding UTF-8 -Xlint:deprecation -cp $cp -d $out @(Get-ChildItem ../src/*.java | ForEach-Object FullName)
    & "$Jdk/bin/javac" -proc:none -encoding UTF-8 -cp "$out;$cp" -d tests ../test/Checks.java
    & "$Jdk/bin/java" -ea -cp "tests;$out;$cp" dirtypeanut.xp.Checks
    $candidate = "$out.jar"
    & "$Jdk/bin/jar" --create --date=2026-12-27T00:00:00Z --file $candidate -C $out . -C .. plugin.yml -C .. config.yml -C .. LICENSE
    $testCp = "$candidate;versions/26.3/paper-26.3.jar;$cp"
    & "$Jdk/bin/javac" -proc:none -encoding UTF-8 -cp $testCp -d tests ../test/PaperChecks.java
    & "$Jdk/bin/java" -ea -cp "tests;$testCp" dirtypeanut.xp.PaperChecks
    $entries = & "$Jdk/bin/jar" tf $candidate
    $expected = @('META-INF/MANIFEST.MF','plugin.yml','config.yml','LICENSE') +
        @(Get-ChildItem ../src/*.java | ForEach-Object { "dirtypeanut/xp/$($_.BaseName).class" })
    if (Compare-Object $expected @($entries | Where-Object { !$_.EndsWith('/') })) {
        throw "Unexpected JAR contents"
    }
    $version = (Select-String -Path ../plugin.yml -Pattern "^version: '([0-9.]+)'$").Matches.Groups[1].Value
    if (!$version) { throw "Missing plugin version" }
    Copy-Item -LiteralPath $candidate -Destination "../DirtyPeanutXPBottles-$version.jar" -Force
} finally { Pop-Location }
