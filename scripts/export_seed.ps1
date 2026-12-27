# 把 stock / stock_daily / sys_user 导成 sql/02_seed.sql（交付给老师的那份初始数据）
# 用法：pwsh -File scripts/export_seed.ps1 -Password 你的密码
param(
  [string]$MysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.4\bin',
  [string]$Server   = '127.0.0.1',
  [int]   $Port     = 3307,
  [string]$User     = 'root',
  [string]$Password = '123456',
  [string]$Db       = 'stock_ssm'
)

$out = Join-Path (Split-Path $PSScriptRoot -Parent) 'sql\02_seed.sql'
$dump = Join-Path $MysqlBin 'mysqldump.exe'

# cmd 重定向，避免 PowerShell 的编码把 dump 改写
$argv = "--default-character-set=utf8mb4 --no-create-info --skip-add-locks --skip-comments " +
        "--complete-insert --single-transaction -h $Server -P $Port -u $User -p$Password $Db stock stock_daily sys_user"
cmd /c "`"$dump`" $argv > `"$out`""
Write-Output "export exit=$LASTEXITCODE -> $out ($((Get-Item $out).Length) bytes)"
