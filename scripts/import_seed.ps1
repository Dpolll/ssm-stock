# 一键建库 + 灌初始数据：01_schema.sql → 02_seed.sql，然后核对行数
# 用法：pwsh -File scripts/import_seed.ps1 -Password 你的密码
param(
  [string]$MysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.4\bin',
  [string]$Server   = '127.0.0.1',
  [int]   $Port     = 3307,
  [string]$User     = 'root',
  [string]$Password = '123456',
  [string]$Db       = 'stock_ssm'
)

$root  = Split-Path $PSScriptRoot -Parent
$mysql = Join-Path $MysqlBin 'mysql.exe'
$common = "--default-character-set=utf8mb4 -h $Server -P $Port -u $User -p$Password"

Write-Output '== 1/3 建表'
cmd /c "`"$mysql`" $common < `"$root\sql\01_schema.sql`""
if ($LASTEXITCODE -ne 0) { throw '01_schema.sql 失败' }

Write-Output '== 2/3 灌数据（15 万行，可能 10~30 秒）'
$t0 = Get-Date
cmd /c "`"$mysql`" $common $Db < `"$root\sql\02_seed.sql`""
if ($LASTEXITCODE -ne 0) { throw '02_seed.sql 失败' }
Write-Output ("   耗时 {0:N1}s" -f ((Get-Date) - $t0).TotalSeconds)

Write-Output '== 3/3 核对'
$argList = @('--default-character-set=utf8mb4', '-h', $Server, '-P', "$Port", '-u', $User, "-p$Password")
& $mysql @argList -e "SELECT (SELECT COUNT(*) FROM $Db.stock) AS stocks, (SELECT COUNT(*) FROM $Db.stock_daily) AS bars, (SELECT COUNT(*) FROM $Db.sys_user) AS users, (SELECT MAX(trade_date) FROM $Db.stock_daily) AS last_date;"
