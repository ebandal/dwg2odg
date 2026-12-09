param(
  [string]$Java11 = "java",
  [string]$JdwgParserJar = "D:\workspace\jDwgParser-main\target\jdwgparser-0.2.0.jar",
  [string]$Soffice = "soffice",
  [string]$Suite = "smoke"
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$smoke = Join-Path $root "tools\test\run-smoke.ps1"
$shell = if (Get-Command pwsh -ErrorAction SilentlyContinue) { "pwsh" } else { "powershell" }
switch ($Suite) {
  "smoke" { & $shell -NoProfile -ExecutionPolicy Bypass -File $smoke -Java11 $Java11 -JdwgParserJar $JdwgParserJar -Soffice $Soffice; exit $LASTEXITCODE }
  "nightly" { & $shell -NoProfile -ExecutionPolicy Bypass -File $smoke -Java11 $Java11 -JdwgParserJar $JdwgParserJar -Soffice $Soffice; exit $LASTEXITCODE }
  default { throw "Unknown suite: $Suite" }
}
