$ErrorActionPreference = 'Stop'

$tcpPath = 'HKLM:\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL16.SQLEXPRESS\MSSQLServer\SuperSocketNetLib\Tcp'
$loopbackPath = Join-Path $tcpPath 'IP14'

Set-ItemProperty -LiteralPath $tcpPath -Name Enabled -Value 1
Set-ItemProperty -LiteralPath $tcpPath -Name ListenOnAllIPs -Value 0
Set-ItemProperty -LiteralPath $loopbackPath -Name Enabled -Value 1
Set-ItemProperty -LiteralPath $loopbackPath -Name TcpDynamicPorts -Value ''
Set-ItemProperty -LiteralPath $loopbackPath -Name TcpPort -Value '1433'

Restart-Service -Name 'MSSQL$SQLEXPRESS' -Force
