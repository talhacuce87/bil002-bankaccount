#!/usr/bin/env bash
# BIL 002 — Canlı servis kabul ve keşif testi (Gereksinimler'e karşı sistematik kontrol)
#
# Kullanım (Git Bash / Linux / macOS):
#   export BIL002_TOKEN=<token>            # token dosyaya YAZILMAZ, yalnızca ortam değişkeninden okunur
#   bash scripts/canli_kabul.sh | tee docs/canli/kabul_sonuc.md
# İsteğe bağlı: BASE_URL=http://localhost:8080 bash scripts/canli_kabul.sh   (yerel örneğe karşı)
#
# Her kontrol kendi yeni hesabını açar (veritabanı bellek içidir). Sonuç Markdown tablo olarak yazılır.
set -u

if [ -z "${BASE_URL:-}" ]; then
  if [ -z "${BIL002_TOKEN:-}" ]; then
    echo "BIL002_TOKEN ortam değişkeni tanımlı değil (veya BASE_URL verin)." >&2
    exit 2
  fi
  BASE_URL="https://lab.mykucukkara.com/s/${BIL002_TOKEN}"
fi
UA="Mozilla/5.0"
PY=""
for aday in python python3 py; do
  if command -v "$aday" > /dev/null 2>&1 && "$aday" -c "print(1)" > /dev/null 2>&1; then PY="$aday"; break; fi
done
if [ -z "$PY" ]; then echo "Python bulunamadı (JSON ayrıştırma için gerekli)." >&2; exit 2; fi
export PYTHONIOENCODING=utf-8
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
GECTI=0
KALDI=0

# req METOT YOL [GÖVDE] → $KOD ve $GOVDE
req() {
  local metot="$1" yol="$2" govde="${3:-}"
  if [ -n "$govde" ]; then
    KOD=$(curl -s -o "$TMP/yanit" -w '%{http_code}' -X "$metot" -A "$UA" -H 'Content-Type: application/json' \
      --data-binary "$govde" "$BASE_URL$yol")
  else
    KOD=$(curl -s -o "$TMP/yanit" -w '%{http_code}' -X "$metot" -A "$UA" "$BASE_URL$yol")
  fi
  GOVDE=$(cat "$TMP/yanit")
}

# alan JSON_IFADESI  (örn. ['balance'] veya [0]['type'])  — $GOVDE üzerinde
alan() { printf '%s' "$GOVDE" | "$PY" -c "import sys,json
try:
    print(json.load(sys.stdin)$1)
except Exception:
    print('-')"; }

hesap() { # hesap TÜR BAKİYE → $NO
  req POST /api/accounts "{\"ownerName\":\"Canli Kabul\",\"accountType\":\"$1\",\"initialBalance\":$2}"
  NO=$(alan "['accountNumber']")
}

sonuc() { # sonuc ID KURAL AÇIKLAMA BEKLENEN GERÇEKLEŞEN
  local isaret="✔"
  if [ "$4" = "$5" ]; then GECTI=$((GECTI + 1)); else isaret="✘"; KALDI=$((KALDI + 1)); fi
  printf '| %s | %s | %s | %s | %s | %s |\n' "$1" "$2" "$3" "$4" "$5" "$isaret"
}

esit() { "$PY" -c "import sys; print('evet' if abs(float(sys.argv[1]) - float(sys.argv[2])) < 0.001 else 'hayır')" "$1" "$2"; }

echo "## Canlı servis kabul testi — $(date '+%Y-%m-%d %H:%M:%S')"
echo
echo "Hedef: \`${BASE_URL/${BIL002_TOKEN:-__yok__}/<TOKEN>}\`"
echo
echo "| ID | Kural | Kontrol | Beklenen | Gerçekleşen | Sonuç |"
echo "|---|---|---|---|---|---|"

# ---------------------------------------------------------------- hesap açma
req POST /api/accounts '{"ownerName":"Canli Kabul","accountType":"STANDARD","initialBalance":1000}'
NO=$(alan "['accountNumber']")
sonuc K-01 "R-1.6, R-1.5" "Hesap aç (STANDARD, 1000): kod / durum / no biçimi" \
  "201 ACTIVE evet" "$KOD $(alan "['status']") $(printf '%s' "$NO" | grep -Eq '^[1-9][0-9]{9}$' && echo evet || echo hayır)"
req POST /api/accounts '{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-50}'
sonuc K-02 "R-1.4" "Negatif başlangıç bakiyesi" "400" "$KOD"
req POST /api/accounts '{"ownerName":"Ali","accountType":"standard"}'
sonuc K-03 "R-1.2" "Küçük harf hesap türü" "400" "$KOD"
req POST /api/accounts '{"ownerName":"   ","accountType":"STANDARD"}'
sonuc K-04 "R-1.1" "Yalnızca boşluktan oluşan ad" "400" "$KOD"
req POST /api/accounts '{"ownerName":"Ali","accountType":'
sonuc K-05 "§7" "Bozuk JSON" "400" "$KOD"

# ---------------------------------------------------------------- sorgulama
req GET /api/accounts/1999999999
sonuc K-06 "R-10.2" "Olmayan hesap sorgusu" "404" "$KOD"
hesap STANDARD 10
req GET "/api/accounts/$NO/transactions"
sonuc K-07 "R-1.7, R-9.4" "Yeni hesabın işlem geçmişi boş" "[]" "$(printf '%s' "$GOVDE" | tr -d ' \n')"

# ---------------------------------------------------------------- para yatırma
hesap STANDARD 1000
req POST "/api/accounts/$NO/deposit" '{"amount":0}'
sonuc K-08 "R-2.2" "0 TL yatırma" "400" "$KOD"
hesap STANDARD 0
req POST "/api/accounts/$NO/deposit" '{"amount":10000}'; K1=$KOD
req POST "/api/accounts/$NO/deposit" '{"amount":10000.01}'
sonuc K-09 "Bölüm 3, R-2.4" "STANDARD 10.000 / 10.000,01 yatırma" "200 422" "$K1 $KOD"
hesap PREMIUM 0
req POST "/api/accounts/$NO/deposit" '{"amount":50000}'; K1=$KOD
req POST "/api/accounts/$NO/deposit" '{"amount":50000.01}'
sonuc K-10 "Bölüm 3, R-2.4" "PREMIUM 50.000 / 50.000,01 yatırma" "200 422" "$K1 $KOD"
hesap STANDARD 100
req POST "/api/accounts/$NO/deposit" '{"amount":20000}'
req GET "/api/accounts/$NO/transactions"
IK=$(alan "[0]['type']")/$(alan "[0]['status']"); [ "$IK" = "-/-" ] && IK="kayıt yok"
sonuc K-11 "R-2.7, §6" "Reddedilen yatırma → DEPOSIT/FAILED kaydı" "DEPOSIT/FAILED" "$IK"

# ---------------------------------------------------------------- para çekme
hesap STANDARD 750
req POST "/api/accounts/$NO/withdraw" '{"amount":750}'
sonuc K-12 "R-3.4" "Bakiyenin tamamını çekme" "200" "$KOD"
hesap STANDARD 750
req POST "/api/accounts/$NO/withdraw" '{"amount":750.01}'
sonuc K-13 "R-3.4" "Bakiyeden 0,01 fazla çekme" "422" "$KOD"
hesap STANDARD 9000
req POST "/api/accounts/$NO/withdraw" '{"amount":3000}'; K1=$KOD
req POST "/api/accounts/$NO/withdraw" '{"amount":2000}'; K2=$KOD
req POST "/api/accounts/$NO/withdraw" '{"amount":0.01}'
sonuc K-14 "Bölüm 3, R-3.5" "STANDARD günlük 3.000+2.000 (=5.000) sonra +0,01" "200 200 422" "$K1 $K2 $KOD"
hesap PREMIUM 30000
req POST "/api/accounts/$NO/withdraw" '{"amount":15000}'; K1=$KOD
req POST "/api/accounts/$NO/withdraw" '{"amount":5000}'
sonuc K-15 "Bölüm 3, R-3.5" "PREMIUM günlük 15.000+5.000 (=20.000)" "200 200" "$K1 $KOD"
hesap STANDARD 500
req POST "/api/accounts/$NO/freeze"
req POST "/api/accounts/$NO/withdraw" '{"amount":100}'
sonuc K-16 "R-3.3" "FROZEN hesaptan çekme" "409" "$KOD"
req POST "/api/accounts/$NO/deposit" '{"amount":100}'
sonuc K-17 "R-2.3" "FROZEN hesaba yatırma" "409" "$KOD"

# ---------------------------------------------------------------- durum geçişleri
req POST "/api/accounts/$NO/freeze"
sonuc K-18 "R-5.1, §4.2" "FROZEN hesabı tekrar dondurma" "409" "$KOD"
hesap STANDARD 250
req POST "/api/accounts/$NO/close"
sonuc K-19 "R-7.2, §4.2" "Bakiyeli (250 TL) hesabı kapatma" "409" "$KOD"
hesap STANDARD 0
req POST "/api/accounts/$NO/unfreeze"; K1=$KOD
req POST "/api/accounts/$NO/close"; K2=$KOD
req POST "/api/accounts/$NO/unfreeze"; K3=$KOD
req POST "/api/accounts/$NO/close"
sonuc K-20 "§4.2" "ACTIVE çöz / kapat (0 TL) / CLOSED çöz / CLOSED kapat" "409 200 409 409" "$K1 $K2 $K3 $KOD"

# ---------------------------------------------------------------- transfer
hesap STANDARD 1000; A=$NO
hesap STANDARD 200; B=$NO
req POST /api/transactions/transfer "{\"fromAccount\":\"$A\",\"toAccount\":\"$A\",\"amount\":10}"
sonuc K-21 "R-4.4, §7" "Aynı hesaba transfer" "400" "$KOD"
req POST "/api/accounts/$B/freeze"
req POST /api/transactions/transfer "{\"fromAccount\":\"$A\",\"toAccount\":\"$B\",\"amount\":10}"
sonuc K-22 "R-4.3" "FROZEN hedefe transfer" "409" "$KOD"
hesap STANDARD 1000; A=$NO   # önceki adımlar A'nın bakiyesini değiştirmiş olabilir; yeni kaynak hesap
hesap STANDARD 0; C=$NO
req POST /api/transactions/transfer "{\"fromAccount\":\"$A\",\"toAccount\":\"$C\",\"amount\":1000.01}"
sonuc K-23 "R-4.5, §7" "Yetersiz bakiyeli transfer" "422" "$KOD"
req POST /api/transactions/transfer "{\"fromAccount\":\"$A\",\"toAccount\":\"$C\",\"amount\":1000}"; K1=$KOD
req GET "/api/accounts/$C"
sonuc K-24 "R-4.5, R-4.6" "Bakiyenin tamamını transfer → hedef bakiye" "200 1000.0" "$K1 $(alan "['balance']")"

# ---------------------------------------------------------------- faiz
hesap STANDARD 1000
req POST "/api/accounts/$NO/interest"
sonuc K-25 "R-8.3" "Faiz STANDARD 1.000 → 1.002,50" "evet" "$(esit "$(alan "['balance']")" 1002.50) ($(alan "['balance']"))"
hesap PREMIUM 1000
req POST "/api/accounts/$NO/interest"
sonuc K-26 "R-8.3" "Faiz PREMIUM 1.000 → 1.004,17" "evet" "$(esit "$(alan "['balance']")" 1004.17) ($(alan "['balance']"))"

# ---------------------------------------------------------------- eşzamanlılık
hesap PREMIUM 1000; Y=$NO
seq 1 100 | xargs -P 20 -I{} curl -s -o /dev/null -w '%{http_code}\n' -X POST -A "$UA" \
  -H 'Content-Type: application/json' --data-binary '{"amount":10}' "$BASE_URL/api/accounts/$Y/deposit" > "$TMP/kodlar"
BASARILI=$(grep -c '^200$' "$TMP/kodlar")
req GET "/api/accounts/$Y"
BEKLENEN=$("$PY" -c "print(1000 + $BASARILI * 10)")
sonuc K-27 "R-2.5, G-4" "100 eşzamanlı 10 TL yatırma (20 paralel, başarılı: $BASARILI): bakiye = 1000 + başarılı×10" \
  "$BEKLENEN" "$("$PY" -c "print(int(float('$(alan "['balance']")')))")"

seq 1 60 | xargs -P 20 -I{} curl -s -o /dev/null -X POST -A "$UA" -H 'Content-Type: application/json' \
  --data-binary '{"ownerName":"Eszamanli","accountType":"STANDARD","initialBalance":0}' "$BASE_URL/api/accounts"
req GET /api/accounts
TEKRAR=$(printf '%s' "$GOVDE" | "$PY" -c "import sys,json
n=[a['accountNumber'] for a in json.load(sys.stdin)]
print(len(n)-len(set(n)))")
sonuc K-28 "R-1.5" "60 eşzamanlı hesap açılışından sonra tekrar eden hesap no sayısı" "0" "$TEKRAR"

echo
echo "**Toplam:** ${GECTI} kontrol gereksinime uygun, ${KALDI} kontrol gereksinimden sapıyor (✘)."
