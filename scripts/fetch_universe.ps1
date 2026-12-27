# 从新浪 hs300 接口拉 300 只成分股 → 生成 sql/03_universe.sql
# 用法：pwsh -File scripts/fetch_universe.ps1
$ErrorActionPreference = 'Stop'
$out = Join-Path (Split-Path $PSScriptRoot -Parent) 'sql\03_universe.sql'

$rows = @()
for ($page = 1; $page -le 4; $page++) {
  $u = "http://money.finance.sina.com.cn/quotes_service/api/json_v2.php/Market_Center.getHQNodeData?page=$page&num=100&sort=symbol&asc=1&node=hs300"
  $r = Invoke-WebRequest -Uri $u -UseBasicParsing -TimeoutSec 20 -Headers @{
    'User-Agent' = 'Mozilla/5.0'
    'Referer'    = 'http://finance.sina.com.cn/'
  }
  $page_rows = $r.Content | ConvertFrom-Json
  if (-not $page_rows) { break }
  foreach ($s in $page_rows) {
    $market = if ($s.symbol.StartsWith('sh')) { 1 } else { 0 }
    $rows += [pscustomobject]@{ code = $s.code; name = $s.name; market = $market }
  }
  if ($page_rows.Count -lt 100) { break }
  Start-Sleep -Milliseconds 400
}

$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine('-- 沪深300 成分股（来源：新浪 hs300 接口，共 ' + $rows.Count + ' 只）')
[void]$sb.AppendLine('USE stock_ssm;')
[void]$sb.AppendLine('INSERT INTO stock (code, name, market, is_hs300) VALUES')
$vals = @()
foreach ($r in $rows) {
  $name = $r.name.Replace("'", "''")
  $vals += "('$($r.code)','$name',$($r.market),1)"
}
[void]$sb.AppendLine((($vals -join ",`n")) + "`nON DUPLICATE KEY UPDATE name=VALUES(name), market=VALUES(market), is_hs300=VALUES(is_hs300);")

[IO.File]::WriteAllText($out, $sb.ToString(), (New-Object System.Text.UTF8Encoding($false)))
Write-Output "universe rows=$($rows.Count) -> $out"
