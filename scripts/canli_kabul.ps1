<#
  BIL 002 - Canli Servis Kabul ve Kesif Testi
  Kullanim (PowerShell, repo kok klasorunde):
    powershell -ExecutionPolicy Bypass -File scripts\canli_kabul.ps1 -Base "https://lab.mykucukkara.com/s/<TOKEN>"
  Ciktilar: docs/canli/canli_kabul_sonuc.md ve .csv  (token dosyalara yazilmaz)
#>
param(
    [Parameter(Mandatory = $true)][string]$Base
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
Add-Type -AssemblyName System.Net.Http
$Base = $Base.TrimEnd('/')
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(60)
$client.DefaultRequestHeaders.Add("User-Agent", "Mozilla/5.0")
$inv = [Globalization.CultureInfo]::InvariantCulture

function Req([string]$method, [string]$path, [string]$body) {
    $msg = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($method), ($Base + $path))
    if ($body) { $msg.Content = New-Object System.Net.Http.StringContent($body, [Text.Encoding]::UTF8, "application/json") }
    $resp = $client.SendAsync($msg).Result
    $text = $resp.Content.ReadAsStringAsync().Result
    $json = $null
    if ($text) { try { $json = $text | ConvertFrom-Json } catch { } }
    return [pscustomobject]@{ Code = [int]$resp.StatusCode; Json = $json; Text = $text }
}

function NewAcc([string]$type, [double]$bal) {
    $b = '{"ownerName":"Canli Test","accountType":"' + $type + '","initialBalance":' + $bal.ToString($inv) + '}'
    $r = Req "POST" "/api/accounts" $b
    if ($r.Code -ne 201 -and $r.Code -ne 200) { throw "Hesap acilamadi: $($r.Code) $($r.Text)" }
    return $r.Json.accountNumber
}
function Amt([double]$a) { return '{"amount":' + $a.ToString($inv) + '}' }
function Bal([string]$no) { return [double](Req "GET" "/api/accounts/$no" $null).Json.balance }

$results = New-Object System.Collections.ArrayList
function Check([string]$id, [string]$rule, [string]$desc, [string]$expected, [string]$actual, [bool]$ok, [string]$bug) {
    $durum = "GECTI"
    if (-not $ok) { $durum = "HATA" }
    [void]$results.Add([pscustomobject]@{
        ID = $id; Kural = $rule; Senaryo = $desc; Beklenen = $expected; Gerceklesen = $actual; Sonuc = $durum; Aday = $bug })
    $color = "Green"
    if (-not $ok) { $color = "Red" }
    Write-Host ("{0,-6} {1,-10} {2,-6} {3}" -f $id, $rule, $durum, $desc) -ForegroundColor $color
}

Write-Host "Canli servis kontrolu basliyor..." -ForegroundColor Cyan
$ping = Req "GET" "/api/accounts" $null
if ($ping.Code -ne 200) { throw "Servise ulasilamadi (HTTP $($ping.Code)). Ornegi portaldan baslat ve adresi kontrol et." }

# CL-01 Gecerli hesap acma
$r = Req "POST" "/api/accounts" '{"ownerName":"Ali","accountType":"STANDARD","initialBalance":1000}'
$no = $r.Json.accountNumber
$ok = ($r.Code -eq 201) -and ($no -match '^[1-9][0-9]{9}$') -and ($r.Json.status -eq "ACTIVE")
Check "CL-01" "R-1.5/1.6" "STANDARD hesap acma" "201, 10 haneli no, ACTIVE" "$($r.Code), no=$no, $($r.Json.status)" $ok ""

# CL-02 Negatif baslangic bakiyesi
$r = Req "POST" "/api/accounts" '{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-100}'
Check "CL-02" "R-1.4" "Negatif baslangic bakiyesi (-100)" "400" "$($r.Code)" ($r.Code -eq 400) "H-01"

# CL-03 Kucuk harf hesap turu
$r = Req "POST" "/api/accounts" '{"ownerName":"Ali","accountType":"standard","initialBalance":10}'
Check "CL-03" "R-1.2" "Kucuk harf hesap turu (standard)" "400" "$($r.Code)" ($r.Code -eq 400) ""

# CL-04 Olmayan hesap sorgulama
$r = Req "GET" "/api/accounts/9999999999" $null
Check "CL-04" "R-10.2" "Olmayan hesabi sorgulama" "404" "$($r.Code)" ($r.Code -eq 404) "H-13"

# CL-05 Sifir tutar yatirma
$a = NewAcc "STANDARD" 100
$r = Req "POST" "/api/accounts/$a/deposit" (Amt 0)
$b = Bal $a
Check "CL-05" "R-2.2" "0 TL yatirma" "400, bakiye 100" "$($r.Code), bakiye $b" (($r.Code -eq 400) -and ($b -eq 100)) "H-02"

# CL-06/07 STANDARD yatirma limiti
$a = NewAcc "STANDARD" 0
$r = Req "POST" "/api/accounts/$a/deposit" (Amt 10000)
Check "CL-06" "R-2.4" "STANDARD tam 10.000 TL yatirma" "200" "$($r.Code)" ($r.Code -eq 200) ""
$r = Req "POST" "/api/accounts/$a/deposit" (Amt 10000.01)
Check "CL-07" "R-2.4" "STANDARD 10.000,01 TL yatirma" "422" "$($r.Code)" ($r.Code -eq 422) ""

# CL-08 Bakiyenin tamami cekilebilir
$a = NewAcc "STANDARD" 300
$r = Req "POST" "/api/accounts/$a/withdraw" (Amt 300)
$b = Bal $a
Check "CL-08" "R-3.4" "Bakiyenin tamamini cekme (300/300)" "200, bakiye 0" "$($r.Code), bakiye $b" (($r.Code -eq 200) -and ($b -eq 0)) "H-06"

# CL-09 Dondurulmus hesaptan cekim
$a = NewAcc "STANDARD" 500
[void](Req "POST" "/api/accounts/$a/freeze" $null)
$r = Req "POST" "/api/accounts/$a/withdraw" (Amt 100)
$b = Bal $a
Check "CL-09" "R-3.3" "FROZEN hesaptan 100 TL cekim" "409, bakiye 500" "$($r.Code), bakiye $b" (($r.Code -eq 409) -and ($b -eq 500)) "H-04"

# CL-10 PREMIUM gunluk limit tam 20.000
$a = NewAcc "PREMIUM" 30000
$r = Req "POST" "/api/accounts/$a/withdraw" (Amt 20000)
Check "CL-10" "R-3.5" "PREMIUM tam 20.000 TL gunluk cekim" "200" "$($r.Code)" ($r.Code -eq 200) "H-05"

# CL-11 STANDARD gunluk limit asimi
$a = NewAcc "STANDARD" 9000
[void](Req "POST" "/api/accounts/$a/withdraw" (Amt 5000))
$r = Req "POST" "/api/accounts/$a/withdraw" (Amt 0.01)
Check "CL-11" "R-3.5" "STANDARD 5.000 + 0,01 TL cekim" "422" "$($r.Code)" ($r.Code -eq 422) ""

# CL-12 Reddedilen cekimde FAILED kaydi
$a = NewAcc "STANDARD" 100
[void](Req "POST" "/api/accounts/$a/withdraw" (Amt 500))
$h = (Req "GET" "/api/accounts/$a/transactions" $null).Json
$failed = @($h | Where-Object { $_.type -eq "WITHDRAWAL" -and $_.status -eq "FAILED" }).Count
Check "CL-12" "R-3.8" "Yetersiz bakiyeli cekim sonrasi FAILED kaydi" "1 adet WITHDRAWAL FAILED" "$failed adet" ($failed -eq 1) "H-11"

# CL-13 Zaten dondurulmus hesabi dondurma
$a = NewAcc "STANDARD" 0
[void](Req "POST" "/api/accounts/$a/freeze" $null)
$r = Req "POST" "/api/accounts/$a/freeze" $null
Check "CL-13" "R-5.1" "FROZEN hesabi tekrar dondurma" "409" "$($r.Code)" ($r.Code -eq 409) "H-08"

# CL-14 Bakiyeli hesabi kapatma
$a = NewAcc "STANDARD" 500
$r = Req "POST" "/api/accounts/$a/close" $null
$st = (Req "GET" "/api/accounts/$a" $null).Json.status
Check "CL-14" "R-7.2" "Bakiyesi 500 TL olan hesabi kapatma" "409, ACTIVE" "$($r.Code), $st" (($r.Code -eq 409) -and ($st -eq "ACTIVE")) "H-07"

# CL-15/16 Faiz
$a = NewAcc "STANDARD" 1000
[void](Req "POST" "/api/accounts/$a/interest" $null)
$b = Bal $a
Check "CL-15" "R-8.3" "STANDARD 1.000 TL aylik faiz" "1002.5" "$b" ([math]::Abs($b - 1002.5) -lt 0.001) "H-03"
$a = NewAcc "PREMIUM" 2500.50
[void](Req "POST" "/api/accounts/$a/interest" $null)
$b = Bal $a
Check "CL-16" "R-8.3" "PREMIUM 2.500,50 TL aylik faiz" "2510.92" "$b" ([math]::Abs($b - 2510.92) -lt 0.001) "H-03"

# CL-17 Gecerli transfer
$s = NewAcc "STANDARD" 1000; $t = NewAcc "STANDARD" 0
$r = Req "POST" "/api/transactions/transfer" ('{"fromAccount":"' + $s + '","toAccount":"' + $t + '","amount":250}')
$bs = Bal $s; $bt = Bal $t
Check "CL-17" "R-4.6" "Gecerli transfer 250 TL" "200, 750 / 250" "$($r.Code), $bs / $bt" (($r.Code -eq 200) -and ($bs -eq 750) -and ($bt -eq 250)) ""

# CL-18 Dondurulmus hedefe transfer
$s = NewAcc "STANDARD" 1000; $t = NewAcc "STANDARD" 0
[void](Req "POST" "/api/accounts/$t/freeze" $null)
$r = Req "POST" "/api/transactions/transfer" ('{"fromAccount":"' + $s + '","toAccount":"' + $t + '","amount":100}')
$bs = Bal $s
Check "CL-18" "R-4.3" "FROZEN hedef hesaba transfer" "409, kaynak 1000" "$($r.Code), kaynak $bs" (($r.Code -eq 409) -and ($bs -eq 1000)) "H-10"

# CL-19 Ayni hesaba transfer
$s = NewAcc "STANDARD" 1000
$r = Req "POST" "/api/transactions/transfer" ('{"fromAccount":"' + $s + '","toAccount":"' + $s + '","amount":100}')
Check "CL-19" "R-4.4" "Ayni hesaba transfer" "400" "$($r.Code)" ($r.Code -eq 400) "H-09"

# CL-20 Eszamanli para yatirma (bakiye tutarliligi)
Write-Host "Eszamanli yatirma testi (4 tur x 50 istek)..." -ForegroundColor Cyan
$a = NewAcc "PREMIUM" 0
$okCount = 0
for ($round = 0; $round -lt 4; $round++) {
    $tasks = @()
    for ($i = 0; $i -lt 50; $i++) {
        $content = New-Object System.Net.Http.StringContent((Amt 10), [Text.Encoding]::UTF8, "application/json")
        $tasks += $client.PostAsync("$Base/api/accounts/$a/deposit", $content)
    }
    [Threading.Tasks.Task]::WaitAll([Threading.Tasks.Task[]]$tasks)
    foreach ($tk in $tasks) { if ([int]$tk.Result.StatusCode -eq 200) { $okCount++ } }
}
$b = Bal $a
$exp = $okCount * 10
Check "CL-20" "R-2.5/G-4" "200 eszamanli 10 TL yatirma ($okCount basarili)" "bakiye $exp" "bakiye $b" ([math]::Abs($b - $exp) -lt 0.001) "H-15"

# CL-21 Eszamanli transfer (toplam sabit kalmali)
Write-Host "Eszamanli transfer testi (100 istek, iki yonlu)..." -ForegroundColor Cyan
$x = NewAcc "PREMIUM" 50000; $y = NewAcc "PREMIUM" 50000
$tasks = @()
for ($i = 0; $i -lt 100; $i++) {
    $from = $x; $to = $y
    if ($i % 2 -eq 1) { $from = $y; $to = $x }
    $body = '{"fromAccount":"' + $from + '","toAccount":"' + $to + '","amount":10}'
    $content = New-Object System.Net.Http.StringContent($body, [Text.Encoding]::UTF8, "application/json")
    $tasks += $client.PostAsync("$Base/api/transactions/transfer", $content)
}
[Threading.Tasks.Task]::WaitAll([Threading.Tasks.Task[]]$tasks)
$codes = ($tasks | ForEach-Object { [int]$_.Result.StatusCode } | Group-Object | ForEach-Object { "$($_.Name)x$($_.Count)" }) -join " "
$total = (Bal $x) + (Bal $y)
Check "CL-21" "G-5" "100 eszamanli transfer, iki bakiye toplami ($codes)" "100000" "$total" ([math]::Abs($total - 100000) -lt 0.001) "H-15"

# CL-22 Eszamanli hesap acma - numara benzersizligi
$tasks = @()
for ($i = 0; $i -lt 100; $i++) {
    $content = New-Object System.Net.Http.StringContent('{"ownerName":"Es","accountType":"STANDARD"}', [Text.Encoding]::UTF8, "application/json")
    $tasks += $client.PostAsync("$Base/api/accounts", $content)
}
[Threading.Tasks.Task]::WaitAll([Threading.Tasks.Task[]]$tasks)
$nums = @($tasks | ForEach-Object { try { ($_.Result.Content.ReadAsStringAsync().Result | ConvertFrom-Json).accountNumber } catch { } } | Where-Object { $_ })
$uniq = @($nums | Sort-Object -Unique).Count
Check "CL-22" "R-1.5" "100 eszamanli hesap acma, benzersiz numara" "$($nums.Count) benzersiz" "$uniq benzersiz" ($uniq -eq $nums.Count) "H-14"

# Ciktilar
$outDir = Join-Path (Get-Location) "docs\canli"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$stamp = Get-Date -Format "yyyy-MM-dd HH:mm"
$results | Export-Csv -Path (Join-Path $outDir "canli_kabul_sonuc.csv") -NoTypeInformation -Encoding UTF8
$md = @("# Canli Servis Kabul Testi Sonuclari", "", "Calistirma: $stamp - Ortam: https://lab.mykucukkara.com/s/<TOKEN>", "",
    "| ID | Kural | Senaryo | Beklenen | Gerceklesen | Sonuc | Hata Adayi |", "|---|---|---|---|---|---|---|")
foreach ($r in $results) { $md += "| $($r.ID) | $($r.Kural) | $($r.Senaryo) | $($r.Beklenen) | $($r.Gerceklesen) | $($r.Sonuc) | $($r.Aday) |" }
$fails = @($results | Where-Object { $_.Sonuc -eq "HATA" }).Count
$md += ""; $md += "Toplam: $($results.Count) kontrol, $fails gereksinimden sapma."
$md | Set-Content -Path (Join-Path $outDir "canli_kabul_sonuc.md") -Encoding UTF8
Write-Host ""
Write-Host "Bitti: $($results.Count) kontrol, $fails sapma. Sonuclar: docs\canli\canli_kabul_sonuc.md" -ForegroundColor Cyan