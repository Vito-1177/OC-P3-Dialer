param(
    [Parameter(Mandatory=$true)][string]$JavaHome,
    [Parameter(Mandatory=$true)][string]$AndroidJar,
    [Parameter(Mandatory=$true)][string]$JsonJar
)
$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$output=Join-Path $root ('.build/update-checks-'+[Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force $output | Out-Null
$suffix=if([Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT){'.exe'}else{''}
$separator=[IO.Path]::PathSeparator
$classpath=$AndroidJar+$separator+$JsonJar
$sources=@(Get-ChildItem (Join-Path $root 'apps/phone/src') -Filter *.java | ForEach-Object {$_.FullName})
$sources+=Join-Path $root 'tests/UpdateChecks.java'
& (Join-Path $JavaHome ('bin/javac'+$suffix)) --release 8 -encoding UTF-8 -cp $classpath -d $output $sources
if($LASTEXITCODE -ne 0){throw 'Test compilation failed'}
& (Join-Path $JavaHome ('bin/java'+$suffix)) -cp ($output+$separator+$JsonJar+$separator+$AndroidJar) org.ocp3.callpilot.UpdateChecks
if($LASTEXITCODE -ne 0){throw 'Update checks failed'}
