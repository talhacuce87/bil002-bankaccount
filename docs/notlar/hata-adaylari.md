# Hata Adayları (Çalışma Notu)

Bu liste **yalnızca `docs/GEREKSINIMLER.md` okunarak** (kara kutu bakışıyla, kaynak koda bakmadan)
çıkarılmıştır. Her aday bir test ile doğrulanacak; doğrulanan adaylar rapor Bölüm 9'a `H-xx` olarak
taşınacaktır. Durum sütunu testler yazıldıkça güncellenir.

| # | Aday | Kural | Nasıl sınanacak | Durum |
|---|------|-------|-----------------|-------|
| A-01 | STANDARD hesaba tam 10.000,00 TL yatırma reddediliyor olabilir (`>=` / `>` karışıklığı) | Bölüm 3, R-2.4 | BVA 10.000 / 10.000,01 | |
| A-02 | PREMIUM hesaba tam 50.000,00 TL yatırma reddediliyor olabilir | Bölüm 3, R-2.4 | BVA 50.000 / 50.000,01 | |
| A-03 | 0 TL veya negatif tutar kabul ediliyor olabilir | R-2.2, R-3.2, R-4.1 | EP/BVA 0, -1, 0,01 | |
| A-04 | Bakiyenin tamamı çekilemiyor / transfer edilemiyor olabilir | R-3.4, R-4.5 | BVA tam bakiye, bakiye+0,01 | |
| A-05 | Günlük çekim limiti tam sınırda (5.000 / 20.000) hatalı | Bölüm 3, R-3.5 | BVA birden çok çekimin toplamı | |
| A-06 | Günlük limite transfer, FAILED deneme veya önceki gün çekimleri dahil ediliyor olabilir | Bölüm 3, R-4.8, §6 | Karar tablosu + beyaz kutu (geçmiş tarihli kayıt) | |
| A-07 | Hedef hesap FROZEN/CLOSED iken transfer kabul ediliyor olabilir | R-4.3 | Karar tablosu | |
| A-08 | Aynı hesaba transfer kabul ediliyor olabilir | R-4.4 | Karar tablosu | |
| A-09 | Transfer atomik değil (kaynak düşer, hedef artmaz) | G-5, R-4.6 | Yetersiz bakiye / geçersiz hedefte bakiye kontrolü | |
| A-10 | Durum geçişlerinden biri yanlış (ör. CLOSED → unfreeze kabul, FROZEN → close reddi) | §4.2, R-5..R-7 | 11 satırlık durum geçiş tablosu | |
| A-11 | Bakiyesi olan hesap kapatılabiliyor olabilir | R-7.2 | ST | |
| A-12 | FROZEN/CLOSED hesaba faiz uygulanıyor olabilir | R-8.1, §4.3 | ST + EP | |
| A-13 | Faiz yuvarlaması "yarım yukarı" değil (4,17 yerine 4,16) veya oranlar ters | R-8.2, R-8.3 | 5 örnek satır | |
| A-14 | Reddedilen yatırma/çekmede FAILED kaydı oluşmuyor veya balanceAfter yanlış | R-2.7, R-3.8, §6 | İşlem geçmişi kontrolü | |
| A-15 | Hesap açılışında işlem kaydı oluşuyor olabilir | R-1.7 | Geçmiş boş olmalı | |
| A-16 | Transferde iki yerine tek kayıt oluşuyor olabilir | R-4.7 | Her iki hesabın geçmişi | |
| A-17 | İşlem geçmişi en yeniden eskiye sıralı değil | R-9.3 | Sıralama kontrolü | |
| A-18 | Hesap numarası 10 hane / rakam / ilk hane ≠ 0 kuralına uymuyor, benzersiz değil | R-1.5 | Çok sayıda hesap + eşzamanlı açılış | |
| A-19 | Küçük harf hesap türü (`standard`) veya boşluklardan oluşan ad kabul ediliyor | R-1.1, R-1.2 | EP | |
| A-20 | `initialBalance = 0` reddediliyor ya da `null` 0.0 kabul edilmiyor | R-1.3, R-1.4 | EP/BVA | |
| A-21 | Yanlış HTTP kodu (ör. yetersiz bakiye 400, aynı hesaba transfer 409/422, bozuk JSON 500) | §7 | MockMvc / Postman | |
| A-22 | Eşzamanlı yatırmalarda kayıp güncelleme (bakiye toplamı tutmaz) | G-4, R-2.5 | JMeter, canlı servis | |
| A-23 | Reddedilen işlemde bakiye/durum değişiyor | G-4 | Her negatif testte bakiye kontrolü | |
