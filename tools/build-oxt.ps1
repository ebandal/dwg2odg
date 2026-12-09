param()
# Builds target/dist/dwg2odg.oxt in one step: the extension and jDwgParser (git submodule
# lib/jDwgParser) are compiled together from source into one jar for Java 8.
# To take a newer jDwgParser:  git submodule update --remote lib/jDwgParser  and build again.
# Needs a JDK 11 or later (javac --release 8 checks against the Java 8 API).
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$target = Join-Path $root "target"
$classes = Join-Path $target "classes"
$dist = Join-Path $target "dist"
New-Item -ItemType Directory -Force -Path $dist | Out-Null

# LibreOffice UNO jars, for compiling only (LibreOffice provides them at run time)
$libLo = Join-Path $root "lib\lo"
$loCandidates = @($libLo,
  (Join-Path ${env:ProgramFiles} "LibreOffice\program\classes"),
  (Join-Path ${env:ProgramFiles(x86)} "LibreOffice\program\classes"))
$loDir = $loCandidates | Where-Object { $_ -and (Test-Path $_) -and (Get-ChildItem $_ -Filter *.jar) } | Select-Object -First 1
if (-not $loDir) { throw "LibreOffice UNO jars not found. Install LibreOffice or copy its program\classes\*.jar into lib\lo." }
$cp = (Get-ChildItem $loDir -Filter *.jar | ForEach-Object { $_.FullName }) -join ';'

# jDwgParser source
$parser = Join-Path $root "lib\jDwgParser"
$parserSrc = Join-Path $parser "src"
if (-not (Test-Path (Join-Path $parserSrc "io\dwg\api\DwgReader.java"))) {
  throw "jDwgParser source not found in lib\jDwgParser. Run: git submodule update --init"
}
[xml]$parserPom = Get-Content -Raw -LiteralPath (Join-Path $parser "pom.xml")
$parserVersion = $parserPom.project.version
$parserCommit = (& git -C $parser rev-parse --short HEAD 2>$null)

# compile both sources together
$srcs = @(Get-ChildItem (Join-Path $root "src\main\java") -Recurse -Filter *.java) +
        @(Get-ChildItem $parserSrc -Recurse -Filter *.java)
if (Test-Path $classes) { Remove-Item -Recurse -Force $classes }
New-Item -ItemType Directory -Force -Path $classes | Out-Null
$argFile = Join-Path $target "javac-sources.txt"
$srcs | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' } | Set-Content -Encoding ASCII -LiteralPath $argFile
& javac -encoding UTF-8 --release 8 -nowarn -Xlint:-options -cp $cp -d $classes "@$argFile"
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

# jDwgParser's version resource (its Maven build fills it in; this build does the same)
$built = (Get-Date).ToUniversalTime().ToString("yyyy-MM-dd HH:mm 'UTC'")
$versionDir = Join-Path $classes "io\dwg"
New-Item -ItemType Directory -Force -Path $versionDir | Out-Null
"version=$parserVersion`nbuilt=$built`n" | Set-Content -Encoding ASCII -NoNewline -LiteralPath (Join-Path $versionDir "version.properties")
# license notices travel with the jar
$metaInf = Join-Path $classes "META-INF"
New-Item -ItemType Directory -Force -Path $metaInf | Out-Null
Copy-Item -LiteralPath (Join-Path $root "LICENSE") -Destination (Join-Path $metaInf "LICENSE")
Copy-Item -LiteralPath (Join-Path $parser "LICENSE") -Destination (Join-Path $metaInf "LICENSE-jDwgParser")

$manifest = Join-Path $target "MANIFEST.MF"
@"
Manifest-Version: 1.0
RegistrationClassName: ebandal.dwg2odg.uno.RegistrationHandler
Implementation-Title: dwg2odg (includes jDwgParser $parserVersion $parserCommit)

"@ | Set-Content -Encoding ASCII -LiteralPath $manifest

$jar = Join-Path $target "dwg2odg.jar"
if (Test-Path $jar) { Remove-Item -Force $jar }
& jar cfm $jar $manifest -C $classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }

$oxt = Join-Path $dist "dwg2odg.oxt"
if (Test-Path $oxt) { Remove-Item -Force $oxt }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($oxt, 'Create')
try {
  $entries = @(
    @{ src=$jar; name="dwg2odg.jar" },
    @{ src=(Join-Path $root "src\main\resources\META-INF\manifest.xml"); name="META-INF/manifest.xml" },
    @{ src=(Join-Path $root "src\main\resources\registry\Types.xcu"); name="registry/Types.xcu" },
    @{ src=(Join-Path $root "src\main\resources\registry\Filters.xcu"); name="registry/Filters.xcu" },
    @{ src=(Join-Path $root "src\main\resources\description.xml"); name="description.xml" },
    @{ src=(Join-Path $root "src\main\resources\description\desc_en.txt"); name="description/desc_en.txt" },
    @{ src=(Join-Path $root "src\main\resources\description\desc_ko.txt"); name="description/desc_ko.txt" },
    @{ src=(Join-Path $root "LICENSE"); name="LICENSE" },
    @{ src=(Join-Path $root "LICENSING.md"); name="LICENSING.md" },
    @{ src=(Join-Path $parser "LICENSE"); name="jDwgParser/LICENSE" }
  )
  foreach($e in $entries){
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $e.src, $e.name) | Out-Null
  }
} finally { $zip.Dispose() }

Write-Host "Built: $oxt (jDwgParser $parserVersion $parserCommit)"
