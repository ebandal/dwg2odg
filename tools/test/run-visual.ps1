param(
  [string]$Dwg = "src/test/resources/samples/smoke/Line.dwg",
  [string]$Java11 = "java",
  [string]$JdwgParserJar = "D:\workspace\jDwgParser-main\target\jdwgparser-0.2.0.jar",
  [string]$Soffice = "C:\Program Files (x86)\LibreOffice\program\soffice.exe",
  [string]$OutDir = "target/test-reports/visual",
  [int]$TimeoutSec = 180
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not [System.IO.Path]::IsPathRooted($Dwg)) { $Dwg = Join-Path $root $Dwg }
if (-not [System.IO.Path]::IsPathRooted($OutDir)) { $OutDir = Join-Path $root $OutDir }
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$name = [System.IO.Path]::GetFileNameWithoutExtension($Dwg)
$logDir = Join-Path $OutDir "logs"; New-Item -ItemType Directory -Force -Path $logDir | Out-Null

function Invoke-External {
  param([string]$Exe, [string[]]$ArgList, [string]$LogPath, [int]$Timeout)
  $sw = [System.Diagnostics.Stopwatch]::StartNew()
  $outLog = $LogPath + ".out.txt"; $errLog = $LogPath + ".err.txt"
  $proc = Start-Process -FilePath $Exe -ArgumentList $ArgList -NoNewWindow -PassThru -RedirectStandardOutput $outLog -RedirectStandardError $errLog
  $exited = [bool]$proc.WaitForExit($Timeout * 1000)
  if (-not $exited) { try { $proc.Kill() | Out-Null } catch {}; try { $proc.WaitForExit(5000) | Out-Null } catch {} }
  $sw.Stop()
  $stdout = if (Test-Path $outLog) { [string](Get-Content -Raw -LiteralPath $outLog) } else { "" }
  $stderr = if (Test-Path $errLog) { [string](Get-Content -Raw -LiteralPath $errLog) } else { "" }
  return @{ exitCode = $(if ($exited) { [int]$proc.ExitCode } else { -1 }); ms=$sw.ElapsedMilliseconds; stdout=$stdout; stderr=$stderr; timedOut = (-not $exited) }
}

if (-not (Test-Path -LiteralPath $Dwg)) { throw "DWG not found: $Dwg" }

$refPng = Join-Path $OutDir ($name + ".ref.png")
$svg = Join-Path $OutDir ($name + ".svg")
if (Test-Path $refPng) { Remove-Item -Force $refPng }
if (Test-Path $svg) { Remove-Item -Force $svg }
$r1 = Invoke-External -Exe $Java11 -ArgList @("-jar",$JdwgParserJar,$Dwg,$refPng) -LogPath (Join-Path $logDir "$name.refpng") -Timeout $TimeoutSec
$r2 = Invoke-External -Exe $Java11 -ArgList @("-jar",$JdwgParserJar,$Dwg,$svg) -LogPath (Join-Path $logDir "$name.svg") -Timeout $TimeoutSec

$odg = Join-Path $OutDir ($name + ".odg")
$loPng = Join-Path $OutDir ($name + ".lo.png")
if (Test-Path $odg) { Remove-Item -Force $odg }
if (Test-Path $loPng) { Remove-Item -Force $loPng }
$hasSoffice = (Test-Path -LiteralPath $Soffice) -or [bool](Get-Command $Soffice -ErrorAction SilentlyContinue)
$r3 = $null; $r4 = $null
if ($hasSoffice) {
  $r3 = Invoke-External -Exe $Soffice -ArgList @("--headless","--norestore","--nofirststartwizard","--convert-to","odg","--outdir",$OutDir,$svg) -LogPath (Join-Path $logDir "$name.odg") -Timeout $TimeoutSec
  $r4 = Invoke-External -Exe $Soffice -ArgList @("--headless","--norestore","--nofirststartwizard","--convert-to","png","--outdir",$OutDir,$svg) -LogPath (Join-Path $logDir "$name.lopng") -Timeout $TimeoutSec
  $loOut = Join-Path $OutDir ($name + ".png")
  if ((Test-Path $loOut) -and ($loOut -ne $loPng)) { Copy-Item -Force $loOut $loPng }
}

$metrics = $null
$diffPng = Join-Path $OutDir ($name + ".diff.png")
$refNorm = Join-Path $OutDir ($name + ".ref.norm.png")
$loNorm = Join-Path $OutDir ($name + ".lo.norm.png")
$metricsJson = Join-Path $OutDir ($name + ".metrics.json")
if ((Test-Path $refPng) -and (Test-Path $loPng)) {
  $py = Get-Command python -ErrorAction SilentlyContinue
  $pyExe = if ($py) { $py.Source } else { "python" }
  $cmp = Join-Path $root "tools\test\compare_images.py"
  $p = Invoke-External -Exe $pyExe -ArgList @($cmp,$refPng,$loPng,$diffPng,$refNorm,$loNorm,$metricsJson) -LogPath (Join-Path $logDir "$name.compare") -Timeout 120
  if (Test-Path $metricsJson) { $metrics = Get-Content -Raw -LiteralPath $metricsJson | ConvertFrom-Json }
}

$summary = [ordered]@{
  dwg = $Dwg
  outDir = $OutDir
  refPng = @{ path=$refPng; exists=(Test-Path $refPng); exit=$r1.exitCode; ms=$r1.ms }
  svg    = @{ path=$svg; exists=(Test-Path $svg); exit=$r2.exitCode; ms=$r2.ms }
  odg    = @{ path=$odg; exists=(Test-Path $odg); exit=$(if($r3){$r3.exitCode}else{$null}); ms=$(if($r3){$r3.ms}else{$null}) }
  loPng  = @{ path=$loPng; exists=(Test-Path $loPng); exit=$(if($r4){$r4.exitCode}else{$null}); ms=$(if($r4){$r4.ms}else{$null}) }
  metrics = $metrics
  soffice = $hasSoffice
}

$refRel = [System.IO.Path]::GetFileName($refPng)
$loRel = [System.IO.Path]::GetFileName($loPng)
$svgRel = [System.IO.Path]::GetFileName($svg)
$diffRel = [System.IO.Path]::GetFileName($diffPng)
$refNormRel = [System.IO.Path]::GetFileName($refNorm)
$loNormRel = [System.IO.Path]::GetFileName($loNorm)
$metricsHtml = "<p>metrics unavailable (missing LO render)</p>"
if ($metrics) {
  $rows = $metrics.PSObject.Properties | ForEach-Object { "<tr><td>$($_.Name)</td><td>$($_.Value)</td></tr>" }
  $metricsHtml = "<table border='1' cellpadding='4' cellspacing='0'><tr><th>metric</th><th>value</th></tr>$($rows -join '')</table>"
}
$html = @"
<!doctype html><html><head><meta charset='utf-8'><title>dwg2odg visual report - $name</title>
<style>body{font-family:Segoe UI,Arial,sans-serif;margin:16px} .row{display:flex;gap:16px;align-items:flex-start;flex-wrap:wrap} .card{border:1px solid #ccc;padding:8px} img,object{max-width:32vw;max-height:75vh;border:1px solid #ddd;background:#f7f7f7} .meta{color:#444;font-size:13px;margin-bottom:12px} h2{margin:8px 0} table{border-collapse:collapse;font-size:13px}</style>
</head><body>
<h1>DWG Visual Report: $name</h1>
<div class='meta'>DWG: $Dwg<br/>Generated: $(Get-Date -Format o)</div>
$metricsHtml
<p><b>판정 기준(초기):</b> inkF1 &gt;= 0.90 && diffRatio &lt;= 0.10 => PASS (참고용)</p>
<div class='row' style='margin-top:16px'>
  <div class='card'><h2>Reference (jDwgParser PNG)</h2>$(if(Test-Path $refPng){"<img src='$refRel'/>"}else{"<p>missing</p>"})</div>
  <div class='card'><h2>LibreOffice render (PNG)</h2>$(if(Test-Path $loPng){"<img src='$loRel'/>"}else{"<p>missing</p>"})</div>
  <div class='card'><h2>Diff (green=match, blue=missing, red=extra)</h2>$(if(Test-Path $diffPng){"<img src='$diffRel'/>"}else{"<p>missing</p>"})</div>
</div>
<div class='row' style='margin-top:16px'>
  <div class='card'><h2>Normalized Ref</h2>$(if(Test-Path $refNorm){"<img src='$refNormRel'/>"}else{"<p>missing</p>"})</div>
  <div class='card'><h2>Normalized LO</h2>$(if(Test-Path $loNorm){"<img src='$loNormRel'/>"}else{"<p>missing</p>"})</div>
  <div class='card'><h2>SVG</h2>$(if(Test-Path $svg){"<object data='$svgRel' type='image/svg+xml'></object>"}else{"<p>missing</p>"})</div>
</div>
</body></html>
"@
$report = Join-Path $OutDir ($name + ".report.html")
$html | Set-Content -LiteralPath $report -Encoding UTF8
$summaryPath = Join-Path $OutDir ($name + ".summary.json")
$summary | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $summaryPath -Encoding UTF8
Write-Host "report: $report"
Write-Host "summary: $summaryPath"
if ($metrics) { Write-Host ("verdict=" + $metrics.verdict + " inkF1=" + $metrics.inkF1 + " diffRatio=" + $metrics.diffRatio + " psnr=" + $metrics.psnr) }
if ((Test-Path $refPng) -and (Test-Path $svg)) { exit 0 } else { exit 1 }
