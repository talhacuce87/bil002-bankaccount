# Sunum Notları (randevulu sunum, ~10 dk)

## 1. Açılış (30 sn)
- Konu: BankAccount API. Gereksinim belgesine göre davranmayan yerleri test teknikleriyle bulmak.
- Sonuç tek cümlede: **15 hata, 220 test (57'si hatayı yakalıyor), service dal kapsamı %100, CI yeşil.**

## 2. Nasıl çalıştım (1 dk)
1. Önce yalnızca `GEREKSINIMLER.md`'yi okuyup 23 hata adayı listesi çıkardım (`docs/notlar/hata-adaylari.md`).
2. Her adayı bir testle doğruladım veya eledim. Gereksinime uyan davranışı hata saymadım
   (örn. 10.000 TL yatırma sınırı doğru çalışıyor).
3. Kırmızı testleri `@Tag("hata")` / `@hata` ile etiketledim. Her testte `// R-x.y ... Rapor: H-xx` yorumu var.
   - CI'da etiketsiz testler yeşil, etiketli 57 test kırmızı.
   - Bu sayı Summary sayfasında görünüyor: `toplam=57, kirmizi=57`.

## 3. Teknik → hata eşlemesi (3 dk), gösterilecek dosyalar
| Teknik | Göster | Hatalar |
|--------|--------|---------|
| EP / BVA | `AccountServiceBlackBoxTest`: BVA-07 tam bakiye, BVA-13 PREMIUM 20.000, BVA-19..22 faiz | H-01, H-02, H-03, H-05, H-06 |
| Karar tablosu | Rapor §2.3 a): K4/K5/K7 sütunları | H-09, H-10 |
| Durum geçişi | Rapor §2.4: ST-04, ST-05, ST-08 | H-07, H-08 |
| Beyaz kutu | `TransactionServiceWhiteBoxTest` TWB-03 (geçmiş tarihli kayıt), `AccountServiceWhiteBoxTest` WB-05 (Random değiştirme) | H-12, H-14 |
| API | `AccountControllerIntegrationTest` API-08 (`ok(null)` → 200) | H-13 |
| Eşzamanlılık / JMeter | `EsZamanlilikTest`, `tutarlilik_kontrol.py` çıktısı | H-15 |
| Statik analiz | SpotBugs `ICAST_IDIV_CAST_TO_DOUBLE` (faiz), PMD `UnusedFormalParameter target` | H-03, H-10 |

## 4. En ilginç 3 bulgu (2 dk)
- **H-12 (zaman):** Testte bir gün bekleyemem.
  - `Transaction.timestamp` yalnızca `null` iken `@PrePersist` ile doluyor. Bu yüzden repository'ye
    dünün tarihiyle kayıt yazdım.
  - Dünkü 5.000 TL çekim bugünü kilitliyor; limiti bir kez dolduran hesap bir daha hiç çekim yapamaz.
- **H-14 (rastgelelik):** Çakışma olasılığı 9·10⁹'da bir, kara kutuyla bulunamaz.
  - `random` alanını aynı sayıyı dönen bir üreteçle değiştirdim (ReflectionTestUtils).
  - İki hesap aynı numarayı aldı; kontrol de unique kısıt da yok.
- **H-15 (eşzamanlılık):** JMeter S1'de 6.323 yatırmanın hepsi 200 döndü, ama paranın ~%70'i bakiyeye yansımadı.
  - S2'de toplam para arttı ve ~%16 istek deadlock yüzünden 500 döndü.
  - Neden: `@Version` yok, bakiye oku-değiştir-yaz ile güncelleniyor.

## 5. TDD (1 dk)
- Özellik: `GET /api/accounts/{no}/summary`.
- Commit'ler: `f7aec28` red (404) → `2340eda` green (controller'da döngü) → `82c01ec` refactor (servis + record DTO).
- Mevcut koda dokunmadım, yalnızca yeni sınıflar ekledim.

## 6. Kapsama dersi (30 sn)
- %100 dal kapsamı var, ama H-05/H-06 ancak tam sınır değeriyle kırmızıya döndü.
- Kapsama "nereye ulaştım"ı ölçer, "doğru mu"yu değil.

## 7. Canlı servis (1 dk)
- `scripts/canli_kabul.sh`: 28 kontrol. Token ortam değişkeninden okunuyor ve çıktıda maskeleniyor.
- Canlı ve yerel sonuçları karşılaştır (rapor §6.3, §7).

## 8. Muhtemel sorular
- **"Bu neden hata?"** → Her H-xx için kural kodunu söyle. Örn. H-06: R-3.4 "bakiyenin tamamı çekilebilir".
- **"FROZEN hesaba yatırma reddi hata mı?"** → Hayır, R-2.3 gereği doğru davranış (EP-14 yeşil).
- **"CLOSED hesaptan çekim neden 422?"** → H-04'ün yan etkisi.
  - Durum kontrolü olmadığı için yetersiz bakiye kontrolü devreye giriyor.
  - Beklenen 409 (R-3.3, §7).
- **"Testler birbirini etkiler mi?"** → Her test yeni hesap açıyor, sabit hesap numarası yok.
- **"Neden 500 aldınız?"** → H2'de satır kilidi çakışması (deadlock).
  - Eşzamanlılık kontrolü olmadığının belirtisi, H-15'in parçası.
  - Ayrı bir hata olarak saymadım.
- **"CI neden yeşil, testler kırmızıyken?"** → Etiketsiz testler zorunlu adımda yeşil.
  Etiketli testler `continue-on-error` ile ayrı adımda çalışıyor.
