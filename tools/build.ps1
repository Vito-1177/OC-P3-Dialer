param(
    [string]$JavaHome=$env:JAVA_HOME,
    [string]$AndroidJar,
    [string]$BuildToolsDirectory,
    [Parameter(Mandatory=$true)][string]$KeyStore,
    [string]$KeyAlias='callpilot-release',
    [string]$PasswordEnvironment='CALLPILOT_STOREPASS',
    [string]$OutputDirectory=(Join-Path $PSScriptRoot '../../OC-P3-CallPilot-1.0')
)
$ErrorActionPreference='Stop'
$projectRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$sdkRoot=$env:ANDROID_SDK_ROOT
if(!$sdkRoot){$sdkRoot=$env:ANDROID_HOME}
if(!$AndroidJar -and $sdkRoot){$AndroidJar=Join-Path $sdkRoot 'platforms/android-32/android.jar'}
if(!$BuildToolsDirectory -and $sdkRoot){
    $BuildToolsDirectory=(Get-ChildItem (Join-Path $sdkRoot 'build-tools') -Directory | Where-Object {$_.Name -match '^\d+\.\d+\.\d+$'} | Sort-Object {[version]$_.Name} -Descending | Select-Object -First 1).FullName
}
foreach($requiredPath in @($JavaHome,$AndroidJar,$BuildToolsDirectory,$KeyStore)){
    if(!$requiredPath -or !(Test-Path -LiteralPath $requiredPath)){throw 'Set JavaHome, AndroidJar, BuildToolsDirectory and KeyStore to existing paths.'}
}
if(![Environment]::GetEnvironmentVariable($PasswordEnvironment,'Process')){throw "Set the $PasswordEnvironment environment variable to the keystore password in this process."}
$windowsHost=[Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT
function Bin([string]$name){if($windowsHost){return "$name.exe"};return $name}
$java=Join-Path $JavaHome ('bin/'+(Bin 'java'))
$javac=Join-Path $JavaHome ('bin/'+(Bin 'javac'))
$jar=Join-Path $JavaHome ('bin/'+(Bin 'jar'))
$aapt=Join-Path $BuildToolsDirectory (Bin 'aapt2')
$align=Join-Path $BuildToolsDirectory (Bin 'zipalign')
function Checked {if($LASTEXITCODE -ne 0){throw "Build command failed with exit code $LASTEXITCODE"}}
New-Item -ItemType Directory -Force $OutputDirectory | Out-Null
$buildRoot=Join-Path $projectRoot ('.build/'+[Guid]::NewGuid().ToString('N'))
$apps=@(
    @{Name='phone';File='OC-P3-CallPilot-1.0.apk';Class='org/ocp3/callpilot/MainActivity.class'},
    @{Name='power';File='OC-P3-Ausschalten-1.0.apk';Class='org/ocp3/callpilot/power/MainActivity.class'},
    @{Name='phonekey';File='OC-P3-Telefontaste-1.0.apk';Class='org/ocp3/callpilot/phonekey/MainActivity.class'}
)
foreach($app in $apps){
    $source=Join-Path $projectRoot ('apps/'+$app.Name)
    $build=Join-Path $buildRoot $app.Name
    New-Item -ItemType Directory -Force "$build/classes","$build/dex" | Out-Null
    & $javac --release 8 -g:none -encoding UTF-8 -classpath $AndroidJar -d "$build/classes" (Get-ChildItem -LiteralPath "$source/src" -Filter *.java | ForEach-Object {$_.FullName});Checked
    if(!(Test-Path -LiteralPath (Join-Path "$build/classes" $app.Class))){throw 'Entry activity not compiled'}
    & $jar cf "$build/classes.jar" -C "$build/classes" .;Checked
    & $java -cp "$BuildToolsDirectory/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 29 --lib $AndroidJar --output "$build/dex" "$build/classes.jar";Checked
    & $aapt compile --dir "$source/res" -o "$build/resources.zip";Checked
    & $aapt link -I $AndroidJar --manifest "$source/AndroidManifest.xml" -o "$build/unsigned.apk" "$build/resources.zip";Checked
    & $jar uf "$build/unsigned.apk" -C "$build/dex" classes.dex;Checked
    & $align -f 4 "$build/unsigned.apk" "$build/aligned.apk";Checked
    $target=Join-Path $OutputDirectory $app.File
    & $java -jar "$BuildToolsDirectory/lib/apksigner.jar" sign --ks $KeyStore --ks-key-alias $KeyAlias --ks-pass "env:$PasswordEnvironment" --key-pass "env:$PasswordEnvironment" --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out $target "$build/aligned.apk";Checked
    & $java -jar "$BuildToolsDirectory/lib/apksigner.jar" verify --verbose --print-certs $target;Checked
    & $align -c 4 $target;Checked
    & $aapt dump badging $target;Checked
    Get-FileHash -LiteralPath $target -Algorithm SHA256
}
