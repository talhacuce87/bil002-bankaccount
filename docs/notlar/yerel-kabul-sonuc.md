## Kabul scripti — YEREL doğrulama koşusu (canlı sonuç değildir)

Hedef: `http://localhost:8080`

| ID | Kural | Kontrol | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|
| K-01 | R-1.6, R-1.5 | Hesap aç (STANDARD, 1000): kod / durum / no biçimi | 201 ACTIVE evet | 201 ACTIVE evet | ✔ |
| K-02 | R-1.4 | Negatif başlangıç bakiyesi | 400 | 201 | ✘ |
| K-03 | R-1.2 | Küçük harf hesap türü | 400 | 400 | ✔ |
| K-04 | R-1.1 | Yalnızca boşluktan oluşan ad | 400 | 400 | ✔ |
| K-05 | §7 | Bozuk JSON | 400 | 400 | ✔ |
| K-06 | R-10.2 | Olmayan hesap sorgusu | 404 | 200 | ✘ |
| K-07 | R-1.7, R-9.4 | Yeni hesabın işlem geçmişi boş | [] | [] | ✔ |
| K-08 | R-2.2 | 0 TL yatırma | 400 | 200 | ✘ |
| K-09 | Bölüm 3, R-2.4 | STANDARD 10.000 / 10.000,01 yatırma | 200 422 | 200 422 | ✔ |
| K-10 | Bölüm 3, R-2.4 | PREMIUM 50.000 / 50.000,01 yatırma | 200 422 | 200 422 | ✔ |
| K-11 | R-2.7, §6 | Reddedilen yatırma → DEPOSIT/FAILED kaydı | DEPOSIT/FAILED | kayıt yok | ✘ |
| K-12 | R-3.4 | Bakiyenin tamamını çekme | 200 | 422 | ✘ |
| K-13 | R-3.4 | Bakiyeden 0,01 fazla çekme | 422 | 422 | ✔ |
| K-14 | Bölüm 3, R-3.5 | STANDARD günlük 3.000+2.000 (=5.000) sonra +0,01 | 200 200 422 | 200 200 422 | ✔ |
| K-15 | Bölüm 3, R-3.5 | PREMIUM günlük 15.000+5.000 (=20.000) | 200 200 | 200 422 | ✘ |
| K-16 | R-3.3 | FROZEN hesaptan çekme | 409 | 200 | ✘ |
| K-17 | R-2.3 | FROZEN hesaba yatırma | 409 | 409 | ✔ |
| K-18 | R-5.1, §4.2 | FROZEN hesabı tekrar dondurma | 409 | 200 | ✘ |
| K-19 | R-7.2, §4.2 | Bakiyeli (250 TL) hesabı kapatma | 409 | 200 | ✘ |
| K-20 | §4.2 | ACTIVE çöz / kapat (0 TL) / CLOSED çöz / CLOSED kapat | 409 200 409 409 | 409 200 409 409 | ✔ |
| K-21 | R-4.4, §7 | Aynı hesaba transfer | 400 | 200 | ✘ |
| K-22 | R-4.3 | FROZEN hedefe transfer | 409 | 200 | ✘ |
| K-23 | R-4.5, §7 | Yetersiz bakiyeli transfer | 422 | 422 | ✔ |
| K-24 | R-4.5, R-4.6 | Bakiyenin tamamını transfer → hedef bakiye | 200 1000.0 | 200 1000.0 | ✔ |
| K-25 | R-8.3 | Faiz STANDARD 1.000 → 1.002,50 | evet | hayır (1002.0) | ✘ |
| K-26 | R-8.3 | Faiz PREMIUM 1.000 → 1.004,17 | evet | hayır (1004.0) | ✘ |
| K-27 | R-2.5, G-4 | 100 eşzamanlı 10 TL yatırma (20 paralel, başarılı: 100): bakiye = 1000 + başarılı×10 | 2000 | 2000 | ✔ |
| K-28 | R-1.5 | 60 eşzamanlı hesap açılışından sonra tekrar eden hesap no sayısı | 0 | 0 | ✔ |

**Toplam:** 15 kontrol gereksinime uygun, 13 kontrol gereksinimden sapıyor (✘).
