# Canli Servis Kabul Testi Sonuclari

Calistirma: 2026-12-18 18:20 - Ortam: https://lab.mykucukkara.com/s/<TOKEN>

| ID | Kural | Senaryo | Beklenen | Gerceklesen | Sonuc | Hata Adayi |
|---|---|---|---|---|---|---|
| CL-01 | R-1.5/1.6 | STANDARD hesap acma | 201, 10 haneli no, ACTIVE | 201, no=1762744915, ACTIVE | GECTI |  |
| CL-02 | R-1.4 | Negatif baslangic bakiyesi (-100) | 400 | 201 | HATA | H-01 |
| CL-03 | R-1.2 | Kucuk harf hesap turu (standard) | 400 | 400 | GECTI |  |
| CL-04 | R-10.2 | Olmayan hesabi sorgulama | 404 | 200 | HATA | H-13 |
| CL-05 | R-2.2 | 0 TL yatirma | 400, bakiye 100 | 200, bakiye 100 | HATA | H-02 |
| CL-06 | R-2.4 | STANDARD tam 10.000 TL yatirma | 200 | 200 | GECTI |  |
| CL-07 | R-2.4 | STANDARD 10.000,01 TL yatirma | 422 | 422 | GECTI |  |
| CL-08 | R-3.4 | Bakiyenin tamamini cekme (300/300) | 200, bakiye 0 | 422, bakiye 300 | HATA | H-06 |
| CL-09 | R-3.3 | FROZEN hesaptan 100 TL cekim | 409, bakiye 500 | 200, bakiye 400 | HATA | H-04 |
| CL-10 | R-3.5 | PREMIUM tam 20.000 TL gunluk cekim | 200 | 422 | HATA | H-05 |
| CL-11 | R-3.5 | STANDARD 5.000 + 0,01 TL cekim | 422 | 422 | GECTI |  |
| CL-12 | R-3.8 | Yetersiz bakiyeli cekim sonrasi FAILED kaydi | 1 adet WITHDRAWAL FAILED | 0 adet | HATA | H-11 |
| CL-13 | R-5.1 | FROZEN hesabi tekrar dondurma | 409 | 200 | HATA | H-08 |
| CL-14 | R-7.2 | Bakiyesi 500 TL olan hesabi kapatma | 409, ACTIVE | 200, CLOSED | HATA | H-07 |
| CL-15 | R-8.3 | STANDARD 1.000 TL aylik faiz | 1002.5 | 1002 | HATA | H-03 |
| CL-16 | R-8.3 | PREMIUM 2.500,50 TL aylik faiz | 2510.92 | 2510.5 | HATA | H-03 |
| CL-17 | R-4.6 | Gecerli transfer 250 TL | 200, 750 / 250 | 200, 750 / 250 | GECTI |  |
| CL-18 | R-4.3 | FROZEN hedef hesaba transfer | 409, kaynak 1000 | 200, kaynak 900 | HATA | H-10 |
| CL-19 | R-4.4 | Ayni hesaba transfer | 400 | 200 | HATA | H-09 |
| CL-20 | R-2.5/G-4 | 200 eszamanli 10 TL yatirma (200 basarili) | bakiye 2000 | bakiye 1970 | HATA | H-15 |
| CL-21 | G-5 | 100 eszamanli transfer, iki bakiye toplami (200x98 500x2) | 100000 | 99990 | HATA | H-15 |
| CL-22 | R-1.5 | 100 eszamanli hesap acma, benzersiz numara | 100 benzersiz | 100 benzersiz | GECTI | H-14 |

Toplam: 22 kontrol, 15 gereksinimden sapma.
