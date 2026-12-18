# BIL 002 Dönem Projesi Test Raporu

**T.C. Sakarya Uygulamalı Bilimler Üniversitesi — Teknoloji Fakültesi — Bilgisayar Mühendisliği Bölümü**

BIL 002 — Yazılım Doğrulama ve Sınama

Kısım 1: BankAccount API Testleri · Kısım 2: Selenium + Cucumber Web Otomasyonu

| | |
|---|---|
| **Öğrenci Adı Soyadı** | Talha Cüce |
| **Öğrenci No** | 26010903003 |
| **Kısım 1 Repo** | ⟨KISIM1_URL⟩ |
| **Kısım 2 Repo** | ⟨KISIM2_URL⟩ |
| **Ders Sorumlusu** | Dr. Öğr. Üyesi Muhammed Yusuf KÜÇÜKKARA |
| **Teslim Tarihi** | 18 Aralık 2026 |

<!-- sayfa-sonu -->

## İçindekiler

**KISIM 1 — BankAccount API Testleri**
1. Statik Test Sonuçları
2. Kara Kutu Test Vakaları
3. Beyaz Kutu Test Sonuçları
4. TDD Uygulaması
5. BDD Senaryoları
6. Entegrasyon ve API Testleri
7. Performans Testi Sonuçları
8. CI/CD Pipeline
9. Bulunan Hatalar
10. Sonuç ve Değerlendirme

**KISIM 2 — Selenium + Cucumber (Web Otomasyonu)**
K2.1 – K2.6

> **Doldurma notu (teslimden önce sil):** `⟨...⟩` olan yerler test çalıştırıldıktan sonra doldurulacak. "Gerçekleşen" ve "Sonuç" sütunları yalnızca gerçek test çıktısına göre yazılacak. Test metodu adları bu rapordaki ID'lerle birebir aynı olacak şekilde kodlanmalı.

<!-- sayfa-sonu -->

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları

Araçlar: Checkstyle (`mvn checkstyle:check`) ⟨+ SonarQube/SpotBugs kullanıldıysa ekle⟩

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|---|---|---|---|---|
| 1 | Checkstyle | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ |
| 2 | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ |

⟨Kısa yorum: statik analiz kasıtlı hatalardan birini işaret etti mi?⟩

<!-- sayfa-sonu -->

## 2. Kara Kutu Test Vakaları

Testler yalnızca Gereksinimler belgesine bakılarak tasarlandı (kaynak kod okunmadan). Konum: `src/test/java/tr/edu/sakarya/bil002/blackbox/`. Her testte yeni hesap açılır.

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test Metodu | Sınıf | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|---|
| EP-01 | `ep01_gecerliStandardHesapAcilir` | Geçerli ad/tür/bakiye | ("Ali", "STANDARD", 100) | Hesap ACTIVE, bakiye 100, 10 haneli no (R-1.5, R-1.6) | ⟨⟩ | ⟨✔/✘⟩ |
| EP-02 | `ep02_bosAdReddedilir` | Geçersiz ad | ownerName = "   " | 400 / istisna (R-1.1) | ⟨⟩ | ⟨⟩ |
| EP-03 | `ep03_nullAdReddedilir` | Geçersiz ad | ownerName = null | 400 / istisna (R-1.1) | ⟨⟩ | ⟨⟩ |
| EP-04 | `ep04_kucukHarfHesapTuruReddedilir` | Geçersiz tür | accountType = "standard" | 400 (R-1.2, birebir eşleşme) | ⟨⟩ | ⟨⟩ |
| EP-05 | `ep05_gecersizHesapTuruReddedilir` | Geçersiz tür | accountType = "GOLD" | 400 (R-1.2) | ⟨⟩ | ⟨⟩ |
| EP-06 | `ep06_nullBaslangicBakiyesiSifirOlur` | Bakiye null | initialBalance = null | Bakiye 0.0 (R-1.3) | ⟨⟩ | ⟨⟩ |
| EP-07 | `ep07_negatifBaslangicBakiyesiReddedilir` | Bakiye negatif | initialBalance = -1 | 400 (R-1.4) | ⟨⟩ | ⟨⟩ |
| EP-08 | `ep08_hesapAcilistaIslemKaydiOlusmaz` | Kayıt | Yeni hesap | İşlem geçmişi boş (R-1.7) | ⟨⟩ | ⟨⟩ |
| EP-09 | `ep09_gecerliTutarYatirilir` | Geçerli tutar | ACTIVE, 100 TL, deposit 500 | Bakiye 600, DEPOSIT SUCCESS kaydı (R-2.5, R-2.6) | ⟨⟩ | ⟨⟩ |
| EP-10 | `ep10_negatifTutarYatirmaReddedilir` | Geçersiz tutar | deposit -50 | 400, bakiye değişmez, DEPOSIT FAILED kaydı (R-2.2, R-2.7, G-4) | ⟨⟩ | ⟨⟩ |
| EP-11 | `ep11_olmayanHesabaYatirma404` | Hesap yok | deposit("0000000000"...) | 404, kayıt oluşmaz (R-2.1, §6) | ⟨⟩ | ⟨⟩ |
| EP-12 | `ep12_dondurulmusHesaptanCekimReddedilir` | Durum FROZEN | FROZEN, withdraw 10 | 409, bakiye değişmez (R-3.3) | ⟨⟩ | ⟨⟩ |
| EP-13 | `ep13_kapaliHesabaYatirmaReddedilir` | Durum CLOSED | CLOSED, deposit 10 | 409 (R-2.3) | ⟨⟩ | ⟨⟩ |
| EP-14 | `ep14_yetersizBakiyeCekimReddedilir` | Yetersiz bakiye | bakiye 100, withdraw 150 | 422, WITHDRAWAL FAILED, bakiye 100 (R-3.4, R-3.8) | ⟨⟩ | ⟨⟩ |
| EP-15 | `ep15_islemGecmisiYenidenEskiye` | Sıralama | deposit 100, sonra withdraw 50 | İlk eleman WITHDRAWAL (R-9.3) | ⟨⟩ | ⟨⟩ |
| EP-16 | `ep16_kapaliHesapGecmisiSorgulanabilir` | Durum CLOSED | CLOSED hesapta geçmiş | 200, liste döner (R-9.4) | ⟨⟩ | ⟨⟩ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Test Metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|---|---|
| BVA-01 | `bva01_sifirTutarYatirmaReddedilir` | deposit amount | 0 | 0,00 | 400 (R-2.2, 0 dahil red) | ⟨⟩ | ⟨⟩ |
| BVA-02 | `bva02_birKurusYatirilir` | deposit amount | 0 | 0,01 | Başarılı, +0,01 | ⟨⟩ | ⟨⟩ |
| BVA-03 | `bva03_standardTamLimitYatirilir` | STANDARD yatırma | 10.000 | 10.000,00 | Başarılı (limit dahil) | ⟨⟩ | ⟨⟩ |
| BVA-04 | `bva04_standardLimitUstuReddedilir` | STANDARD yatırma | 10.000 | 10.000,01 | 422, DEPOSIT FAILED (R-2.4) | ⟨⟩ | ⟨⟩ |
| BVA-05 | `bva05_premiumTamLimitYatirilir` | PREMIUM yatırma | 50.000 | 50.000,00 | Başarılı | ⟨⟩ | ⟨⟩ |
| BVA-06 | `bva06_premiumLimitUstuReddedilir` | PREMIUM yatırma | 50.000 | 50.000,01 | 422 | ⟨⟩ | ⟨⟩ |
| BVA-07 | `bva07_sifirTutarCekimReddedilir` | withdraw amount | 0 | 0,00 | 400 (R-3.2) | ⟨⟩ | ⟨⟩ |
| BVA-08 | `bva08_bakiyeninTamamiCekilir` | withdraw / bakiye | bakiye | bakiye 300, çek 300 | Başarılı, bakiye 0 (R-3.4) | ⟨⟩ | ⟨⟩ |
| BVA-09 | `bva09_bakiyeUstuBirKurusReddedilir` | withdraw / bakiye | bakiye | bakiye 300, çek 300,01 | 422 | ⟨⟩ | ⟨⟩ |
| BVA-10 | `bva10_standardGunlukTamLimitCekilir` | STANDARD günlük çekim | 5.000 | 3.000 + 2.000 | İkisi de başarılı | ⟨⟩ | ⟨⟩ |
| BVA-11 | `bva11_standardGunlukLimitUstuReddedilir` | STANDARD günlük çekim | 5.000 | 5.000 + 0,01 | İkinci 422 (R-3.5) | ⟨⟩ | ⟨⟩ |
| BVA-12 | `bva12_premiumGunlukTamLimitCekilir` | PREMIUM günlük çekim | 20.000 | 20.000,00 | Başarılı | ⟨⟩ | ⟨⟩ |
| BVA-13 | `bva13_premiumGunlukLimitUstuReddedilir` | PREMIUM günlük çekim | 20.000 | 20.000,01 | 422 | ⟨⟩ | ⟨⟩ |
| BVA-14 | `bva14_basarisizCekimLimiteSayilmaz` | günlük limit | 5.000 | 6.000 (red) sonra 5.000 | İkinci başarılı (Bölüm 3, §6¹) | ⟨⟩ | ⟨⟩ |
| BVA-15 | `bva15_transferGunlukLimiteSayilmaz` | günlük limit | 5.000 | transfer 8.000 sonra çekim 5.000 | Çekim başarılı (R-4.8) | ⟨⟩ | ⟨⟩ |
| BVA-16 | `bva16_baslangicBakiyesiSifirKabul` | initialBalance | 0 | 0 | Kabul (R-1.4) | ⟨⟩ | ⟨⟩ |
| BVA-17 | `bva17_faizYuvarlama` (Outline) | faiz | yarım yukarı | 1.000 STD → 2,50; 1.000 PRE → 4,17; 12.000 STD → 30,00; 2.500,50 PRE → 10,42; 0 STD → 0,00 | Tablodaki değerler (R-8.3) | ⟨⟩ | ⟨⟩ |

### 2.3 Karar Tablosu

**a) Transfer kuralları** (`DecisionTableTransferTest`)

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 |
|---|---|---|---|---|---|---|---|---|---|
| Kaynak ACTIVE | E | H (FROZEN) | H (CLOSED) | E | E | E | E | E | E |
| Hedef mevcut | E | E | E | E | E | E | E | E | H |
| Hedef ACTIVE | E | E | E | H (FROZEN) | H (CLOSED) | E | E | E | – |
| Aynı hesap | H | H | H | H | H | E | H | H | H |
| Bakiye ≥ tutar | E | E | E | E | E | E | H | E | E |
| Tutar > 0 | E | E | E | E | E | E | E | H (0) | E |
| **Eylem** | Transfer, 2 SUCCESS kaydı | 409 | 409 | 409 | 409 | 400 | 422 | 400 | 404 |
| **Kural** | R-4.6, R-4.7 | R-4.3 | R-4.3 | R-4.3 | R-4.3 | R-4.4 | R-4.5 | R-4.1 | R-4.2 |
| **Test ID** | DT-T1 | DT-T2 | DT-T3 | DT-T4 | DT-T5 | DT-T6 | DT-T7 | DT-T8 | DT-T9 |
| **Sonuç** | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ |

Tüm reddedilen kurallarda iki hesabın bakiyesi de değişmemelidir (G-4, G-5).

**b) Limit kuralları** (`DecisionTableLimitTest`)

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---|---|---|---|---|---|---|---|---|
| Hesap türü | STD | STD | PRE | PRE | STD | STD | PRE | PRE |
| İşlem | Yatırma | Yatırma | Yatırma | Yatırma | Çekim (günlük) | Çekim (günlük) | Çekim (günlük) | Çekim (günlük) |
| Tutar | 10.000 | 10.000,01 | 50.000 | 50.000,01 | 5.000 | 5.000,01 | 20.000 | 20.000,01 |
| **Eylem** | Kabul | 422 | Kabul | 422 | Kabul | 422 | Kabul | 422 |
| **Test ID** | DT-L1 | DT-L2 | DT-L3 | DT-L4 | DT-L5 | DT-L6 | DT-L7 | DT-L8 |
| **Sonuç** | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ |

### 2.4 Durum Geçiş Tablosu

§4.2'deki 11 satırın tamamı (`StateTransitionTest`):

| Test ID | Başlangıç | Olay | Koşul | Beklenen Durum / Sonuç | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|---|
| ST-01 | ACTIVE | freeze | – | FROZEN, 200 | ⟨⟩ | ⟨⟩ |
| ST-02 | ACTIVE | unfreeze | – | ACTIVE, 409 | ⟨⟩ | ⟨⟩ |
| ST-03 | ACTIVE | close | bakiye = 0 | CLOSED, 200 | ⟨⟩ | ⟨⟩ |
| ST-04 | ACTIVE | close | bakiye ≠ 0 | ACTIVE, 409 (R-7.2) | ⟨⟩ | ⟨⟩ |
| ST-05 | FROZEN | freeze | – | FROZEN, 409 | ⟨⟩ | ⟨⟩ |
| ST-06 | FROZEN | unfreeze | – | ACTIVE, 200, bakiye korunur (R-6.2) | ⟨⟩ | ⟨⟩ |
| ST-07 | FROZEN | close | bakiye = 0 | CLOSED, 200 | ⟨⟩ | ⟨⟩ |
| ST-08 | FROZEN | close | bakiye ≠ 0 | FROZEN, 409 | ⟨⟩ | ⟨⟩ |
| ST-09 | CLOSED | freeze | – | CLOSED, 409 | ⟨⟩ | ⟨⟩ |
| ST-10 | CLOSED | unfreeze | – | CLOSED, 409 (R-7.4) | ⟨⟩ | ⟨⟩ |
| ST-11 | CLOSED | close | – | CLOSED, 409 | ⟨⟩ | ⟨⟩ |

§4.3 duruma göre izin verilen işlemler:

| Test ID | Durum | İşlem | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|
| ST-12 | FROZEN | deposit | 409 | ⟨⟩ | ⟨⟩ |
| ST-13 | FROZEN | faiz | 409 (R-8.1) | ⟨⟩ | ⟨⟩ |
| ST-14 | CLOSED | withdraw | 409 | ⟨⟩ | ⟨⟩ |
| ST-15 | CLOSED | faiz | 409 | ⟨⟩ | ⟨⟩ |
| ST-16 | FROZEN | hesap sorgulama + geçmiş | 200 | ⟨⟩ | ⟨⟩ |

<!-- sayfa-sonu -->

## 3. Beyaz Kutu Test Sonuçları

![JaCoCo](img/jacoco.png)

- **Branch Coverage (service paketi):** ⟨%⟩
- **Statement/Line Coverage (service paketi):** ⟨%⟩
- Ham veri: `docs/kapsama/jacoco.csv`

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|---|---|---|---|
| ⟨AccountService.createAccount⟩ | ⟨ownerName == null \|\| isBlank⟩ | ⟨⟩ | ⟨✔⟩ |
| ⟨...⟩ | | | |

**Kapsanamayan dallar ve nedenleri:** ⟨ör. savunma amaçlı, dışarıdan ulaşılamayan else dalı⟩

**Zamana bağlı kural (günlük limit, G-6):** ⟨Gün sınırı nasıl test edildi: geçmiş tarihli işlem kaydı ekleme / Clock vb.⟩

<!-- sayfa-sonu -->

## 4. TDD Uygulaması

**Özellik:** `GET /api/accounts/{no}/summary` — toplam yatırılan, toplam çekilen, işlem sayısı ⟨yalnızca SUCCESS işlemler mi sayıldı, belirt⟩

| Adım | Commit | Açıklama |
|---|---|---|
| Kırmızı (Red) | ⟨hash⟩ `test(red): hesap özeti için başarısız test` | ⟨test adı⟩ |
| Yeşil (Green) | ⟨hash⟩ `feat(green): hesap özeti endpoint'i` | ⟨eklenen en küçük kod⟩ |
| Refactor | ⟨hash⟩ `refactor: özet hesaplamasını TransactionService'e taşı` | ⟨iyileştirme⟩ |

**Kırmızı test çıktısı:**
```
⟨mvn test hata çıktısı⟩
```

<!-- sayfa-sonu -->

## 5. BDD Senaryoları

Konum: `src/test/resources/features/`, adım tanımları `tr.edu.sakarya.bil002.bdd`.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|---|---|---|---|
| para_yatirma.feature | ⟨⟩ | Geçerli yatırma, limit sınırları (Outline), FROZEN hesaba yatırma | ⟨⟩ |
| para_cekme.feature | ⟨⟩ | Tam bakiye çekme, yetersiz bakiye, günlük limit (Outline) | ⟨⟩ |
| transfer.feature | ⟨⟩ | Başarılı transfer, aynı hesap, yetersiz bakiye, kapalı hedef | ⟨⟩ |
| hesap_durumu.feature | ⟨⟩ | Dondurma/çözme/kapatma geçişleri (Outline) | ⟨⟩ |
| faiz.feature | ⟨⟩ | Faiz örnek tablosu (Outline), FROZEN hesaba faiz | ⟨⟩ |

`@hata` etiketli senaryolar: ⟨liste⟩

<!-- sayfa-sonu -->

## 6. Entegrasyon ve API Testleri

MockMvc: `AccountControllerIntegrationTest`, `TransactionControllerIntegrationTest`. Postman: `docs/postman/bankaccount.postman_collection.json` (yerel ve canlı environment ile).

| Test ID | Metot | Endpoint | Durum | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---|---|---|---|---|---|---|
| API-01 | POST | /api/accounts | geçerli | 201 | ⟨⟩ | ⟨⟩ |
| API-02 | POST | /api/accounts | negatif bakiye | 400 | ⟨⟩ | ⟨⟩ |
| API-03 | GET | /api/accounts | – | 200 (dizi) | ⟨⟩ | ⟨⟩ |
| API-04 | GET | /api/accounts/{no} | mevcut | 200 | ⟨⟩ | ⟨⟩ |
| API-05 | GET | /api/accounts/{no} | yok | 404 (R-10.2) | ⟨⟩ | ⟨⟩ |
| API-06 | POST | /{no}/deposit | geçerli | 200 | ⟨⟩ | ⟨⟩ |
| API-07 | POST | /{no}/deposit | limit üstü | 422 | ⟨⟩ | ⟨⟩ |
| API-08 | POST | /{no}/deposit | bozuk JSON / eksik amount | 400 | ⟨⟩ | ⟨⟩ |
| API-09 | POST | /{no}/withdraw | geçerli | 200 | ⟨⟩ | ⟨⟩ |
| API-10 | POST | /{no}/withdraw | yetersiz bakiye | 422 | ⟨⟩ | ⟨⟩ |
| API-11 | POST | /{no}/freeze | ACTIVE | 200 | ⟨⟩ | ⟨⟩ |
| API-12 | POST | /{no}/freeze | FROZEN | 409 | ⟨⟩ | ⟨⟩ |
| API-13 | POST | /{no}/unfreeze | FROZEN | 200 | ⟨⟩ | ⟨⟩ |
| API-14 | POST | /{no}/unfreeze | ACTIVE | 409 | ⟨⟩ | ⟨⟩ |
| API-15 | POST | /{no}/close | bakiye 0 | 200 | ⟨⟩ | ⟨⟩ |
| API-16 | POST | /{no}/close | bakiye ≠ 0 | 409 | ⟨⟩ | ⟨⟩ |
| API-17 | POST | /{no}/interest | ACTIVE | 200 | ⟨⟩ | ⟨⟩ |
| API-18 | POST | /{no}/interest | FROZEN | 409 | ⟨⟩ | ⟨⟩ |
| API-19 | GET | /{no}/transactions | mevcut | 200 | ⟨⟩ | ⟨⟩ |
| API-20 | GET | /{no}/transactions | yok | 404 | ⟨⟩ | ⟨⟩ |
| API-21 | POST | /api/transactions/transfer | geçerli | 200 | ⟨⟩ | ⟨⟩ |
| API-22 | POST | /api/transactions/transfer | aynı hesap | 400 | ⟨⟩ | ⟨⟩ |
| API-23 | GET | /api/transactions/{no} | mevcut | 200 | ⟨⟩ | ⟨⟩ |
| API-24 | GET | /api/transactions/{no} | yok | 404 | ⟨⟩ | ⟨⟩ |

**Canlı servis kabul/keşif testi:** ⟨Aynı koleksiyonun canlı ortamdaki sonucu (newman özeti), yerelden farklı davranan noktalar⟩

<!-- sayfa-sonu -->

## 7. Performans Testi Sonuçları

Ortam: canlı servis (`https://lab.mykucukkara.com/s/<TOKEN>`), Apache JMeter ⟨sürüm⟩. Plan: `performans/bankaccount-yuk-testi.jmx`, sonuçlar: `performans/sonuclar/`.

| Senaryo | Kullanıcı Sayısı | Süre | Ort. Yanıt (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---|---|---|---|---|---|---|
| Eşzamanlı yatırma + bakiye sorgulama | 50 | 60 sn | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ |
| Eşzamanlı transfer (A↔B) | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ | ⟨⟩ |

**Tutarlılık kontrolü:**

| Senaryo | Beklenen | Gerçekleşen | Tutarlı mı? |
|---|---|---|---|
| Yatırma | başlangıç + (başarılı deposit sayısı × tutar) = ⟨⟩ | ⟨⟩ | ⟨⟩ |
| Transfer | A + B toplamı sabit = ⟨⟩ | ⟨⟩ | ⟨⟩ |

**Yorum:** ⟨Darboğaz var mı? 90p ile ortalama farkı, hata yüzdesinin nedeni (kapasite/502 mi, uygulama hatası mı), eşzamanlılık bakiye tutarsızlığına yol açtı mı?⟩

![JMeter rapor](img/jmeter.png)

<!-- sayfa-sonu -->

## 8. CI/CD Pipeline

GitHub Actions (`.github/workflows/ci.yml`): `main` ve `develop` dallarına push'ta çalışır. Zorunlu adım `@hata` hariç testleri çalıştırır (yeşil olmalı), ayrı adım `@hata` testlerini çalıştırıp özetler.

![CI çalışması](img/ci.png)
![@hata özeti](img/ci-hata-ozet.png)

Son commit pipeline durumu: ⟨yeşil, çalışma linki⟩

<!-- sayfa-sonu -->

## 9. Bulunan Hatalar

| Hata No | Açıklama | İhlal Edilen Kural | Hangi Teknikle Bulundu | Etki Seviyesi | Canlı Serviste |
|---|---|---|---|---|---|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | R-1.4 | EP | Yüksek | Doğrulandı (CL-02) |
| H-02 | 0 TL para yatırma kabul ediliyor | R-2.2 | BVA | Orta | Doğrulandı (CL-05) |
| H-03 | Dondurulmuş hesaptan para çekilebiliyor | R-3.3, §4.3 | EP / Durum geçişi | Yüksek | Doğrulandı (CL-09) |
| H-04 | Bakiyenin tamamı çekilemiyor | R-3.4 | BVA | Orta | Doğrulandı (CL-08) |
| H-05 | PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor | Bölüm 3, R-3.5 | BVA / Karar tablosu | Orta | Doğrulandı (CL-10) |
| H-06 | Günlük çekim limiti önceki günlerin çekimlerini de sayıyor | Bölüm 3, G-6 | Beyaz kutu | Orta | Canlıda tetiklenemez |
| H-07 | Reddedilen yatırma/çekim için FAILED kaydı oluşmuyor | R-2.7, R-3.8, §6 | EP / Beyaz kutu | Düşük | Doğrulandı (CL-12) |
| H-08 | Dondurulmuş/kapalı hedef hesaba transfer yapılabiliyor | R-4.3 | Karar tablosu | Yüksek | Doğrulandı (CL-18) |
| H-09 | Bir hesaptan aynı hesaba transfer kabul ediliyor | R-4.4 | Karar tablosu | Yüksek | Doğrulandı (CL-19) |
| H-10 | Zaten dondurulmuş hesap tekrar dondurulabiliyor | R-5.1, §4.2 | Durum geçişi | Orta | Doğrulandı (CL-13) |
| H-11 | Bakiyesi olan hesap kapatılabiliyor | R-7.2, §4.2 | Durum geçişi | Kritik | Doğrulandı (CL-14) |
| H-12 | Aylık faiz tamsayıya kırpılarak yanlış hesaplanıyor | R-8.3 | BVA / Scenario Outline | Kritik | Doğrulandı (CL-15, CL-16) |
| H-13 | Olmayan hesap sorgusu 404 yerine 200 dönüyor | R-10.2, §7 | API | Orta | Doğrulandı (CL-04) |
| H-14 | Hesap numarası benzersizliği garanti edilmiyor (rastgele üretim, unique kısıt yok) | R-1.5 | Beyaz kutu / Statik | Orta | Tetiklenmedi (CL-22: 100 eşzamanlı hesapta çakışma yok) |
| H-15 | Eşzamanlı işlemlerde bakiye güncellemeleri kayboluyor (kilit/@Version yok) | R-2.5, G-4, G-5 | Performans / Eşzamanlılık | Kritik | **Yalnızca canlıda** (CL-20, CL-21) |

Etki seviyeleri: **Kritik** para kaybı/yanlış bakiye · **Yüksek** iş kuralının atlanması · **Orta** sınır değerde yanlış davranış veya yanlış hata kodu · **Düşük** kayıt/log/tutarlılık eksikleri.

### H-01 — Negatif başlangıç bakiyesiyle hesap açılabiliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-1.4 |
| Yeniden üretme | createAccount("Ali","STANDARD",-100) |
| Beklenen | 400, hesap açılmaz |
| Gerçekleşen | 201, bakiye -100 |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | EP |
| Etki | Yüksek |

### H-02 — 0 TL para yatırma kabul ediliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-2.2 |
| Yeniden üretme | 100 TL hesaba deposit(0) |
| Beklenen | 400 |
| Gerçekleşen | 200, DEPOSIT SUCCESS kaydı |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | BVA |
| Etki | Orta |

### H-03 — Dondurulmuş hesaptan para çekilebiliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-3.3, §4.3 |
| Yeniden üretme | 500 TL hesap → freeze → withdraw(100) |
| Beklenen | 409, bakiye 500 |
| Gerçekleşen | 200, bakiye 400 |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | EP / Durum geçişi |
| Etki | Yüksek |

### H-04 — Bakiyenin tamamı çekilemiyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-3.4 |
| Yeniden üretme | 300 TL hesap → withdraw(300) |
| Beklenen | 200, bakiye 0 |
| Gerçekleşen | 422 Yetersiz bakiye |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | BVA |
| Etki | Orta |

### H-05 — PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | Bölüm 3, R-3.5 |
| Yeniden üretme | PREMIUM 30.000 TL → withdraw(20000) |
| Beklenen | 200 (limit dahil) |
| Gerçekleşen | 422 Günlük limit aşıldı |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | BVA / Karar tablosu |
| Etki | Orta |

### H-06 — Günlük çekim limiti önceki günlerin çekimlerini de sayıyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | Bölüm 3, G-6 |
| Yeniden üretme | Dün tarihli 5.000 TL SUCCESS çekim kaydı + bugün withdraw(100) |
| Beklenen | 200 |
| Gerçekleşen | 422 Günlük limit aşıldı |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Beyaz kutu |
| Etki | Orta |

### H-07 — Reddedilen yatırma/çekim için FAILED kaydı oluşmuyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-2.7, R-3.8, §6 |
| Yeniden üretme | 100 TL hesap → withdraw(500) → işlem geçmişi |
| Beklenen | 1 WITHDRAWAL FAILED kaydı |
| Gerçekleşen | Kayıt yok |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | EP / Beyaz kutu |
| Etki | Düşük |

### H-08 — Dondurulmuş/kapalı hedef hesaba transfer yapılabiliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-4.3 |
| Yeniden üretme | A 1.000 TL, B FROZEN → transfer(A,B,100) |
| Beklenen | 409, bakiyeler değişmez |
| Gerçekleşen | 200, A 900 |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Karar tablosu |
| Etki | Yüksek |

### H-09 — Bir hesaptan aynı hesaba transfer kabul ediliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-4.4 |
| Yeniden üretme | transfer(A,A,100) |
| Beklenen | 400 |
| Gerçekleşen | 200, 2 TRANSFER kaydı |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Karar tablosu |
| Etki | Yüksek |

### H-10 — Zaten dondurulmuş hesap tekrar dondurulabiliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-5.1, §4.2 |
| Yeniden üretme | freeze → freeze |
| Beklenen | 409 |
| Gerçekleşen | 200 |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Durum geçişi |
| Etki | Orta |

### H-11 — Bakiyesi olan hesap kapatılabiliyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-7.2, §4.2 |
| Yeniden üretme | 500 TL hesap → close |
| Beklenen | 409, ACTIVE |
| Gerçekleşen | 200, CLOSED (500 TL erişilemez) |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Durum geçişi |
| Etki | Kritik |

### H-12 — Aylık faiz tamsayıya kırpılarak yanlış hesaplanıyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-8.3 |
| Yeniden üretme | STANDARD 1.000 TL → interest |
| Beklenen | 1.002,50 TL |
| Gerçekleşen | 1.002,00 TL (PREMIUM 2.500,50 → 2.510,92 yerine 2.510,50) |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | BVA / Scenario Outline |
| Etki | Kritik |

### H-13 — Olmayan hesap sorgusu 404 yerine 200 dönüyor

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-10.2, §7 |
| Yeniden üretme | GET /api/accounts/9999999999 |
| Beklenen | 404 + hata JSON |
| Gerçekleşen | 200, boş gövde |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | API |
| Etki | Orta |

### H-14 — Hesap numarası benzersizliği garanti edilmiyor (rastgele üretim, unique kısıt yok)

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-1.5 |
| Yeniden üretme | Random sabit değere zorlanıp iki hesap açılır |
| Beklenen | Farklı numaralar |
| Gerçekleşen | Aynı numara; sonra sorgu 500 |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Beyaz kutu / Statik |
| Etki | Orta |

### H-15 — Eşzamanlı işlemlerde bakiye güncellemeleri kayboluyor (kilit/@Version yok)

| Alan | |
|---|---|
| İhlal edilen gereksinim | R-2.5, G-4, G-5 |
| Yeniden üretme | Aynı hesaba 200 eşzamanlı 10 TL yatırma; 100 eşzamanlı çift yönlü transfer |
| Beklenen | Bakiye 2.000 TL; iki hesap toplamı 100.000 |
| Gerçekleşen | ⟨CL-20 bakiye⟩; ⟨CL-21 toplam⟩, 2 istek 500 |
| Yakalayan test | ⟨Sinif.metot⟩ |
| Teknik | Performans / Eşzamanlılık |
| Etki | Kritik |

<!-- sayfa-sonu -->

## 10. Sonuç ve Değerlendirme

| Teknik | Bulduğu hatalar | Gözlem |
|---|---|---|
| EP | ⟨H-..⟩ | ⟨⟩ |
| BVA | ⟨⟩ | ⟨⟩ |
| Karar tablosu | ⟨⟩ | ⟨⟩ |
| Durum geçişi | ⟨⟩ | ⟨⟩ |
| Beyaz kutu | ⟨⟩ | ⟨⟩ |
| BDD | ⟨⟩ | ⟨⟩ |
| API/entegrasyon | ⟨⟩ | ⟨⟩ |
| Performans/eşzamanlılık | ⟨⟩ | ⟨⟩ |

- **Yalnızca belirli bir teknikle bulunabilen hatalar:** ⟨⟩
- **Projeye yeniden başlasam:** ⟨⟩

<!-- sayfa-sonu -->

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Repo: ⟨Kısım 2 repo linki⟩

## K2.1 Seçilen Uygulama
- **Site:** https://www.saucedemo.com
- **Neden seçildi:** Otomasyona açık, kararlı, herkese açık demo e-ticaret sitesi; CAPTCHA/2FA/gerçek ödeme yok, demo hesapları site tarafından veriliyor. Giriş → ürün → sepet → ödeme zinciri tek sitede uçtan uca test edilebiliyor.
- **Test edilen akışlar:** (1) Giriş, (2) Ürün listeleme ve sıralama, (3) Sepete ekleme/çıkarma, (4) Ödeme (bilgi formu, özet, onay).

## K2.2 Senaryo Tablosu
| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|---|---|---|---|---|
| giris.feature | 5 (1 + 4 örnek) | 1 P / 4 N | Evet | Geçerli giriş; kilitli kullanıcı, yanlış şifre, boş kullanıcı adı, boş şifre |
| sepet.feature | 5 | 5 P | Hayır | Ürün ekleme, çıkarma, sayaç, fiyata göre artan/azalan sıralama |
| odeme.feature | 4 (1 + 3 örnek) | 1 P / 3 N | Evet | Sipariş tamamlama; ad / soyad / posta kodu eksik hataları |
| **Toplam** | **14** | **7 P / 7 N** | 2 adet | |

## K2.3 Page Object Model Yapısı
| Page Sınıfı | Sorumluluğu |
|---|---|
| BasePage | Ortak `WebDriverWait` ve yardımcı metotlar (visible, click, type) |
| LoginPage | Giriş formu (kullanıcı adı, şifre, giriş butonu, hata mesajı) |
| InventoryPage | Ürün listesi: sepete ekle/çıkar, sepet sayacı, sıralama, fiyatlar |
| CartPage | Sepet: ürün adları, ödemeye geç |
| CheckoutPage | Ödeme formu, özet, siparişi bitir, onay ve hata mesajları |

Adım tanımları (LoginSteps, CartSteps, CheckoutSteps) `driver.findElement` çağırmaz; yalnızca page metotlarını kullanır.

## K2.4 Bekleme (Wait) Stratejisi
Tüm etkileşimler `BasePage` içinde 10 sn'lik `WebDriverWait` ile yapılır: `visibilityOfElementLocated` (okuma/yazma öncesi), `elementToBeClickable` (tıklama öncesi), `invisibilityOfElementLocated` (ürün çıkarılınca sepet sayacının kaybolması), `visibilityOfAllElementsLocatedBy` (sıralama sonrası fiyat listesi). `Thread.sleep` kullanılmadı.

## K2.5 Karşılaşılan Sorunlar ve Çözümler
| Sorun | Çözüm |
|---|---|
| Chrome'un "parolanız sızdırıldı" penceresi giriş sonrası tıklamaları engelleyebiliyor | ChromeOptions ile parola yöneticisi ve sızıntı kontrolü kapatıldı, `--guest` profili kullanıldı |
| Ürün butonu locator'ları ürüne göre değişiyor | Ürün adından `data-test` kimliği üreten tek yardımcı metot yazıldı |
| Ürün çıkarılınca sayaç elementi DOM'dan siliniyor | Sayaç yoksa 0 dönüldü, kaybolması `invisibilityOfElementLocated` ile beklendi |
| Senaryolar arası durum taşınması | Her senaryoda `@Before` ile yeni tarayıcı, `@After` ile kapatma |
| CI'da ekran yok | Varsayılan headless Chrome; başarısız senaryoda ekran görüntüsü |
| ⟨Çalıştırırken çıkan ek sorun varsa⟩ | ⟨⟩ |

## K2.6 Çalıştırma Sonucu
⟨`mvn test` çıktısı: Tests run: 14, Failures: 0 ...⟩

![Cucumber raporu](img/kisim2-cucumber-rapor.png)
