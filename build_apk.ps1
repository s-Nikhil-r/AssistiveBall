$ErrorActionPreference = 'Stop'

$projDir = $PSScriptRoot
$sdkDir = "$env:LOCALAPPDATA\Android\Sdk"
$buildTools = "$sdkDir\build-tools\34.0.0"
$androidJar = "$sdkDir\platforms\android-34\android.jar"

$aapt2 = "$buildTools\aapt2.exe"
$d8 = "$buildTools\d8.bat"
$zipalign = "$buildTools\zipalign.exe"
$apksigner = "$buildTools\apksigner.bat"
$keytool = "$env:JAVA_HOME\bin\keytool.exe"
$javac = "$env:JAVA_HOME\bin\javac.exe"

$outDir = "$projDir\build"
$genDir = "$outDir\gen"
$objDir = "$outDir\obj"
$dexDir = "$outDir\dex"
$resZip = "$outDir\resources.zip"
$unsignedApk = "$outDir\app-unsigned.apk"
$alignedApk = "$outDir\app-aligned.apk"
$finalApk = "$projDir\AssistiveBall.apk"
$keystore = "$outDir\release.jks"

if (Test-Path $outDir) { Remove-Item $outDir -Recurse -Force }
New-Item -ItemType Directory -Path $genDir, $objDir, $dexDir -Force | Out-Null

Write-Host "1. Compiling resources (aapt2 compile)..."
& $aapt2 compile --dir "$projDir\res" -o $resZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "2. Linking resources & generating R.java (aapt2 link)..."
& $aapt2 link `
    -I $androidJar `
    --manifest "$projDir\AndroidManifest.xml" `
    --java $genDir `
    --min-sdk-version 26 `
    --target-sdk-version 34 `
    --version-code 2 `
    --version-name "1.1.0" `
    -o $unsignedApk `
    $resZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "3. Compiling Java sources (javac)..."
$javaFiles = @(Get-ChildItem -Path "$projDir\src", $genDir -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
& $javac -source 11 -target 11 -encoding UTF-8 -cp $androidJar -d $objDir @javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "4. Converting bytecode to DEX (d8)..."
$classFiles = @(Get-ChildItem -Path $objDir -Recurse -Filter '*.class' | ForEach-Object { $_.FullName })
& $d8 --min-api 26 --lib $androidJar --output $dexDir @classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "5. Adding classes.dex into APK..."
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($unsignedApk, [System.IO.Compression.ZipArchiveMode]::Update)
$dexEntry = $zip.CreateEntry('classes.dex', [System.IO.Compression.CompressionLevel]::Optimal)
$inStream = [System.IO.File]::OpenRead("$dexDir\classes.dex")
$outStream = $dexEntry.Open()
$inStream.CopyTo($outStream)
$outStream.Close()
$inStream.Close()
$zip.Dispose()

Write-Host "6. Aligning APK (zipalign)..."
& $zipalign -f -p 4 $unsignedApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "7. Generating signing key (keytool)..."
& $keytool -genkeypair -v `
    -keystore $keystore `
    -alias assistiveball `
    -keyalg RSA -keysize 2048 -validity 10000 `
    -storepass android123 -keypass android123 `
    -dname "CN=AssistiveBall, O=Local, C=IN" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "keytool failed" }

Write-Host "8. Signing APK (apksigner)..."
& $apksigner sign `
    --ks $keystore `
    --ks-key-alias assistiveball `
    --ks-pass pass:android123 `
    --key-pass pass:android123 `
    --out $finalApk `
    $alignedApk
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

Write-Host "DONE! Output: $finalApk ($([math]::Round((Get-Item $finalApk).Length / 1KB, 1)) KB)"
