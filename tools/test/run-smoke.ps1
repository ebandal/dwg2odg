param(
  [string]$Java11 = "java",
  [string]$JdwgParserJar = "D:\workspace\jDwgParser-main\target\jdwgparser-0.2.0.jar",
  [string]$Soffice = "soffice",
  [string]$Manifest = "src/test/resources/samples/manifest.csv",
  [string]$OutDir = "target/test-reports/smoke",
  [int]$TimeoutSec = 120
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not [System.IO.Path]::IsPathRooted($Manifest)) { $Manifest = Join-Path $root $Manifest }
if (-not [System.IO.Path]::IsPathRooted($OutDir)) { $OutDir = Join-Path $root $OutDir }
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$svgDir = Join-Path $OutDir "svg"; $odgDir = Join-Path $OutDir "odg"; $logDir = Join-Path $OutDir "logs"
New-Item -ItemType Directory -Force -Path $svgDir,$odgDir,$logDir | Out-Null

function Invoke-External {
  param([string]$Exe, [string[]]$ArgList, [string]$LogPath, [int]$Timeout)
  $sw = [System.Diagnostics.Stopwatch]::StartNew()
  $outLog = $LogPath + ".out.txt"
  $errLog = $LogPath + ".err.txt"
  $proc = Start-Process -FilePath $Exe -ArgumentList $ArgList -NoNewWindow -PassThru -RedirectStandardOutput $outLog -RedirectStandardError $errLog
  $exited = [bool]$proc.WaitForExit($Timeout * 1000)
  if (-not $exited) {
    try { $proc.Kill() | Out-Null } catch {}
    try { $proc.WaitForExit(5000) | Out-Null } catch {}
    $sw.Stop()
    $stdout = if (Test-Path $outLog) { [string](Get-Content -Raw -LiteralPath $outLog) } else { "" }
    $stderr = if (Test-Path $errLog) { [string](Get-Content -Raw -LiteralPath $errLog) } else { "" }
    return @{ exitCode = -1; ms = $sw.ElapsedMilliseconds; stdout = $stdout; stderr = ($stderr + "`n[TIMEOUT after ${Timeout}s]"); timedOut = $true }
  }
  $sw.Stop()
  $stdout = if (Test-Path $outLog) { [string](Get-Content -Raw -LiteralPath $outLog) } else { "" }
  $stderr = if (Test-Path $errLog) { [string](Get-Content -Raw -LiteralPath $errLog) } else { "" }
  return @{ exitCode = [int]$proc.ExitCode; ms = $sw.ElapsedMilliseconds; stdout = $stdout; stderr = $stderr; timedOut = $false }
}

$rows = Import-Csv -LiteralPath $Manifest
$results = @()
foreach ($r in $rows) {
  $id = $r.id
  $rel = $r.rel_path
  $dwg = if ([System.IO.Path]::IsPathRooted($rel)) { $rel } else { Join-Path $root $rel }
  $case = [ordered]@{ id=$id; dwg=$dwg; expect=$r.expect; profile=$r.profile; dwgToSvg="skip"; svgToOdg="skip"; mode="unknown"; reason=""; ms=0; svg=""; odg=""; log=""; svgBytes=0; odgBytes=0 }
  $logBase = Join-Path $logDir $id
  $case.log = $logBase
  $swAll = [System.Diagnostics.Stopwatch]::StartNew()
  try {
    if (-not (Test-Path -LiteralPath $dwg)) { throw "DWG not found: $dwg" }
    $size = (Get-Item -LiteralPath $dwg).Length
    if ($size -ge 104857600) { $case.mode = "LARGE" } elseif ($size -ge 10485760) { $case.mode = "MEDIUM" } else { $case.mode = "SMALL" }

    $svg = Join-Path $svgDir ($id + ".svg")
    $case.svg = $svg
    $p1 = Invoke-External -Exe $Java11 -ArgList @("-jar", $JdwgParserJar, $dwg, $svg) -LogPath ($logBase + ".dwg2svg") -Timeout $TimeoutSec
    Set-Content -LiteralPath ($logBase + ".dwg2svg.exit.txt") -Value ([string]$p1.exitCode)
    if ([int]$p1.exitCode -ne 0 -or -not (Test-Path -LiteralPath $svg)) {
      $case.dwgToSvg = "fail"; $case.reason = "dwg2svg exit=$($p1.exitCode) $($p1.stderr)".Trim(); $swAll.Stop(); $case.ms=$swAll.ElapsedMilliseconds; $results += [pscustomobject]$case; continue
    }
    $case.dwgToSvg = "pass"
    $case.svgBytes = (Get-Item -LiteralPath $svg).Length

    $sofficeExe = $Soffice
    $hasSoffice = $false
    if (Test-Path -LiteralPath $sofficeExe) { $hasSoffice = $true }
    elseif (Get-Command $sofficeExe -ErrorAction SilentlyContinue) { $hasSoffice = $true }
    if ($hasSoffice) {
      $p2 = Invoke-External -Exe $sofficeExe -ArgList @("--headless","--norestore","--nofirststartwizard","--convert-to","odg","--outdir",$odgDir,$svg) -LogPath ($logBase + ".svg2odg") -Timeout $TimeoutSec
      $odg = Join-Path $odgDir ([System.IO.Path]::GetFileNameWithoutExtension($svg) + ".odg")
      $case.odg = $odg
      if ([int]$p2.exitCode -ne 0 -or -not (Test-Path -LiteralPath $odg)) {
        $case.svgToOdg = "fail"; $case.reason = "svg2odg exit=$($p2.exitCode) $($p2.stderr)".Trim()
      } else {
        $case.svgToOdg = "pass"
        $case.odgBytes = (Get-Item -LiteralPath $odg).Length
      }
    } else {
      $case.svgToOdg = "skip"; $case.reason = "soffice not found"
    }
  } catch {
    $case.reason = $_.Exception.Message
    if ($case.dwgToSvg -ne "pass") { $case.dwgToSvg = "fail" }
  } finally {
    $swAll.Stop(); $case.ms = $swAll.ElapsedMilliseconds
    $results += [pscustomobject]$case
  }
}

$summary = [ordered]@{
  suite = "smoke"
  timestamp = (Get-Date).ToString("o")
  manifest = $Manifest
  outDir = $OutDir
  totals = [ordered]@{
    total = $results.Count
    pass = @($results | Where-Object { $_.dwgToSvg -eq "pass" -and ($_.svgToOdg -eq "pass" -or $_.svgToOdg -eq "skip") }).Count
    fail = @($results | Where-Object { $_.dwgToSvg -eq "fail" -or $_.svgToOdg -eq "fail" }).Count
    skip = @($results | Where-Object { $_.svgToOdg -eq "skip" -and $_.dwgToSvg -eq "pass" }).Count
  }
  cases = $results
}
$jsonPath = Join-Path $OutDir "summary.json"
$summary | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $jsonPath -Encoding UTF8
$summary.totals | Format-Table -AutoSize | Out-String | Write-Host
Write-Host "summary: $jsonPath"
if ($summary.totals.fail -gt 0) { exit 1 } else { exit 0 }
