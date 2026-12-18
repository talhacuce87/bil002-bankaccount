# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Talha Cüce
**Öğrenci No:** 26010903003
**Tarih:** 18.12.2026
**Kısım 1 Repo URL (BankAccount):** https://github.com/talhacuce87/bil002-bankaccount
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/talhacuce87/bil002-selenium-cucumber

> Bu rapor **tek bir PDF** olarak **BYS üzerinden** teslim edilir (son tarih: **18 Aralık 2026 Cuma**;
> dosya adı `OgrenciNo_AdSoyad_BIL002.pdf`). Yukarıdaki kapak bilgileri, özellikle **iki repo linki**,
> PDF'in ilk sayfasında bulunmalıdır. Rapor ayrıca reponuzda `docs/RAPOR.md` olarak da kalmalıdır. Aşağıdaki
> **Bölüm 1–10 Kısım 1**'i, en sondaki **Kısım 2** başlığı ise Selenium/Cucumber çalışmasını kapsar.

---

# KISIM 1 — BankAccount API Testleri

**Özet:** Gereksinimlerden sapan **15 hata** (H-01 … H-15) bulundu ve her biri en az bir otomatik testle
kanıtlandı. Toplam **220 test** var: 163'ü geçiyor, hatayı yakalayan **57 test** kırmızı ve hepsi
`@Tag("hata")` veya `@hata` ile etiketli. `service` paketinde dal kapsamı **%100** (52/52). CI
pipeline'ı son commit'te yeşil.

| Test grubu | Konum | Test sayısı | Geçen | Hata yakalayan (kırmızı, etiketli) |
|------------|-------|------------:|------:|-----------------------------------:|
| Kara kutu (EP, BVA, karar tablosu, durum geçişi) | `blackbox/AccountServiceBlackBoxTest` | 73 | 56 | 17 |
| Kara kutu (işlem kaydı, §6) | `blackbox/IslemKaydiBlackBoxTest` | 12 | 6 | 6 |
| Beyaz kutu | `whitebox/AccountServiceWhiteBoxTest`, `whitebox/TransactionServiceWhiteBoxTest` | 34 | 25 | 9 |
| TDD | `tdd/HesapOzetiTddTest` | 5 | 5 | 0 |
| BDD (Cucumber, 7 feature) | `src/test/resources/features/` + `bdd/` | 61 | 46 | 15 |
| API / entegrasyon (MockMvc) | `integration/*ControllerIntegrationTest` | 33 | 25 | 8 |
| Eşzamanlılık | `integration/EsZamanlilikTest` | 2 | 0 | 2 |
| **Toplam** | | **220** | **163** | **57** |

Yerelde doğrulama komutları:

```bash
mvn test -DexcludedGroups=hata   # 163 test, hepsi yeşil (CI'daki zorunlu adım)
mvn test -Dgroups=hata           # 57 test, hepsi kırmızı (bulunan hatalar)
mvn checkstyle:check             # 0 ihlal
```

---

## 1. Statik Test Sonuçları
(SonarQube / Checkstyle bulguları)

Kaynak kod üç araçla ve elle kod incelemesiyle tarandı. Araçların çıktılarında **hiçbir düzeltme
yapılmadı**: `src/main/` altındaki mevcut kod değiştirilmedi.

| Araç | Komut | Kapsam | Bulgu |
|------|-------|--------|------:|
| Checkstyle 10 (projenin `checkstyle.xml`'i) | `mvn checkstyle:check` | `src/main` | 0 |
| PMD 7 (quickstart kural seti) | `mvn org.apache.maven.plugins:maven-pmd-plugin:3.25.0:pmd -Dformat=xml` | `src/main` | 1 |
| SpotBugs 4.8 (effort=Max, threshold=Low) | `mvn com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:spotbugs -Dspotbugs.effort=Max -Dspotbugs.threshold=Low` | `src/main` | 1 |
| Elle kod incelemesi | Kaynak kod GEREKSINIMLER.md ile satır satır karşılaştırıldı | `service`, `controller`, `model` | 9 |

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle | — | Projenin kural setine göre 0 ihlal | — | Stil kuralları sağlanıyor; CI'daki Checkstyle adımı yeşil. Stil temizliği davranış doğruluğunu göstermez (aşağıdaki bulgular). |
| 2 | SpotBugs | `service/AccountService.java:171` | `ICAST_IDIV_CAST_TO_DOUBLE`: tam sayı bölmesinin sonucu `double`'a dönüştürülüyor | Yüksek | `getBalance().longValue() * annualRate / 100 / 12` önce kuruşları atıyor, sonra tam sayı bölmesi yapıyor. Faiz kuruşa yuvarlanmak yerine aşağı kesiliyor → **H-03** (R-8.3). |
| 3 | PMD | `service/AccountService.java:193` | `UnusedFormalParameter`: `validateTransferParties` metodundaki `target` parametresi hiç kullanılmıyor | Yüksek | Hedef hesabın durumu hiç kontrol edilmiyor. FROZEN/CLOSED hesaba transfer yapılabiliyor → **H-10** (R-4.3). Kaynak ve hedefin aynı olup olmadığı da kontrol edilmiyor → **H-09** (R-4.4). |
| 4 | Kod incelemesi | `service/AccountService.java:51` | `initialBalance` için negatiflik kontrolü yok, yalnızca `null` kontrolü var | Yüksek | → **H-01** (R-1.4) |
| 5 | Kod incelemesi | `service/AccountService.java:79` | `amount < 0` koşulu 0'ı kabul ediyor; `<= 0` olmalı | Orta | → **H-02** (R-2.2). `withdraw` ve `transfer`'de koşul doğru (`<= 0`). |
| 6 | Kod incelemesi | `service/AccountService.java:93-99` | `withdraw` metodunda `requireActive` çağrısı yok (`deposit` ve `calculateInterest`'te var) | Yüksek | → **H-04** (R-3.3) |
| 7 | Kod incelemesi | `service/AccountService.java:200` | `ensureSufficientBalance`: `amount >= balance` koşulu tam bakiyeyi reddediyor; `amount > balance` olmalı | Orta | → **H-06** (R-3.4) |
| 8 | Kod incelemesi | `service/AccountService.java:216` | PREMIUM günlük limit `total >= 20000`; STANDARD dalında doğru olarak `>` kullanılmış | Orta | → **H-05** (Bölüm 3, kapsayıcı limit) |
| 9 | Kod incelemesi | `service/AccountService.java:135, 157` | `freezeAccount` yalnızca CLOSED'u, `closeAccount` yalnızca CLOSED'u reddediyor; FROZEN→dondur ve bakiye ≠ 0 kontrolleri yok | Yüksek | → **H-08** (R-5.1), **H-07** (R-7.2) |
| 10 | Kod incelemesi | `service/TransactionService.java:30, 42-48` | `record` her zaman `SUCCESS` yazıyor, FAILED yazan bir yol yok. `getDailyWithdrawalTotal` tarih filtresi uygulamıyor | Yüksek | → **H-11** (R-2.7, R-3.8), **H-12** (G-6, Bölüm 3) |
| 11 | Kod incelemesi | `controller/AccountController.java:50` | `.orElse(ResponseEntity.ok(null))`: olmayan hesap için 200 dönüyor | Orta | → **H-13** (R-10.2) |
| 12 | Kod incelemesi | `service/AccountService.java:226-229`, `model/Account.java:24` | Rastgele hesap numarası üretiliyor, ama çakışma kontrolü/yeniden deneme yok ve sütunda `unique` kısıtı yok | Yüksek | → **H-14** (R-1.5) |
| 13 | Kod incelemesi | `model/Account.java` (tüm sınıf) | `@Version` (iyimser kilit) yok; bakiye "oku-değiştir-yaz" ile güncelleniyor | Kritik | Eşzamanlı isteklerde kayıp güncelleme → **H-15** (G-4, G-5) |

**Değerlendirme:** Otomatik araçlar 15 hatanın yalnızca ikisini (H-03, H-10) doğrudan işaret etti.
Projenin Checkstyle kuralları yalnızca biçime bakıyor. Hataların çoğu "kodun gereksinimle
karşılaştırılması" ile (elle inceleme) bulunabildi. Statik analizle bulunan her şüphe dinamik bir
testle doğrulandı (Bölüm 9'daki "Yakalayan test" sütunu).

---

## 2. Kara Kutu Test Vakaları

Testler **yalnızca `GEREKSINIMLER.md`'ye bakılarak** tasarlandı (kaynak kod okunmadan; çalışma notu:
[notlar/hata-adaylari.md](notlar/hata-adaylari.md)).

- Test sınıfları: [`AccountServiceBlackBoxTest`](../src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java)
  (73 test) ve [`IslemKaydiBlackBoxTest`](../src/test/java/tr/edu/sakarya/bil002/blackbox/IslemKaydiBlackBoxTest.java)
  (12 test).
- Her test metodunun `@DisplayName` değeri tablodaki Test ID ile başlar.
- Her testte yeni hesap açılıyor. Her reddedilen işlemden sonra G-4 gereği bakiye ve durumun
  değişmediği de doğrulanıyor.
- Hata kodları: servis katmanında istisna türü doğrulanıyor. İstisnaların HTTP kodları §7'ye göre
  şöyle eşleşir: `IllegalArgumentException` → 400, `AccountNotFoundException` → 404,
  `InvalidAccountStateException` → 409, `InsufficientBalanceException` / `LimitExceededException` → 422.

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test metodu | Giriş (denklik sınıfı) | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|------------------------|----------|-------------|-------|
| EP-01 | `createAccount_gecerliStandart_basarili` | Geçerli ad + STANDARD + pozitif bakiye | Hesap açılır, ACTIVE | ACTIVE | ✔ |
| EP-02 | `createAccount_gecerliPremium_basarili` | Geçerli ad + PREMIUM | Hesap açılır, ACTIVE | ACTIVE | ✔ |
| EP-03 | `createAccount_adNull_reddedilmeli` | `ownerName = null` | 400 | 400 | ✔ |
| EP-04 | `createAccount_adBos_reddedilmeli` | `ownerName = ""` | 400 | 400 | ✔ |
| EP-05 | `createAccount_adYalnizcaBosluk_reddedilmeli` | `ownerName = "   "` | 400 | 400 | ✔ |
| EP-06 | `createAccount_turKucukHarf_reddedilmeli` | `accountType = "standard"` | 400 | 400 | ✔ |
| EP-07 | `createAccount_turGecersiz_reddedilmeli` | `accountType = "GOLD"` | 400 | 400 | ✔ |
| EP-08 | `createAccount_turNull_reddedilmeli` | `accountType = null` | 400 | 400 | ✔ |
| EP-09 | `createAccount_baslangicBakiyesiNull_sifirKabulEdilir` | `initialBalance = null` | Bakiye 0.0 | 0.0 | ✔ |
| EP-10 | `createAccount_negatifBaslangicBakiyesi_reddedilmeli` | `initialBalance` negatif | 400 | Hesap açıldı, bakiye negatif | ✘ **H-01** |
| EP-11 | `deposit_gecerliMiktar_basarili` | ACTIVE hesap, limit altı pozitif tutar | Bakiye artar | Bakiye arttı | ✔ |
| EP-12 | `deposit_sifirMiktar_reddedilmeli` | `amount = 0` | 400, bakiye değişmez | Kabul edildi | ✘ **H-02** |
| EP-13 | `deposit_negatifMiktar_reddedilmeli` | `amount` negatif | 400, bakiye değişmez | 400 | ✔ |
| EP-14 | `deposit_dondurulmusHesap_reddedilmeli` | FROZEN hesaba yatırma | 409, bakiye değişmez | 409 | ✔ |
| EP-15 | `deposit_kapaliHesap_reddedilmeli` | CLOSED hesaba yatırma | 409, bakiye 0 | 409 | ✔ |
| EP-16 | `deposit_olmayanHesap_bulunamadi` | Olmayan hesap no | 404 | 404 | ✔ |
| EP-17 | `withdraw_gecerliMiktar_basarili` | ACTIVE hesap, geçerli tutar | Bakiye azalır | Bakiye azaldı | ✔ |
| EP-18 | `withdraw_sifirVeNegatif_reddedilmeli` | `amount` 0 ve negatif | 400 | 400 | ✔ |
| EP-19 | `withdraw_dondurulmusHesap_reddedilmeli` | FROZEN hesaptan çekme | 409, bakiye değişmez | Kabul edildi, bakiye azaldı | ✘ **H-04** |
| EP-20 | `withdraw_kapaliHesap_reddedilmeli` | CLOSED hesaptan çekme | 409 | 422 (yetersiz bakiye): durum kontrol edilmiyor | ✘ **H-04** |
| EP-21 | `olmayanHesap_bulunamadi` | Olmayan hesapta çekme / sorgulama / geçmiş | 404 | 404 | ✔ |
| EP-22 | `createAccount_hesapNumarasiFormati` | Çok sayıda açılış | 10 hane, rakam, ilk hane ≠ 0, benzersiz | Uygun | ✔ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | Yatırma tutarı | > 0 (R-2.2) | 0 ; −0,01 | 400 ; 400 | 0 → **kabul** ; −0,01 → 400 | ✘ **H-02** |
| BVA-02 | Yatırma tutarı | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-03 | STANDARD yatırma | ≤ 10.000 | 9.999,99 ; 10.000,00 | Kabul | Kabul | ✔ |
| BVA-04 | STANDARD yatırma | ≤ 10.000 | 10.000,01 | 422 | 422 | ✔ |
| BVA-05 | PREMIUM yatırma | ≤ 50.000 | 50.000,00 | Kabul | Kabul | ✔ |
| BVA-06 | PREMIUM yatırma | ≤ 50.000 | 50.000,01 | 422 | 422 | ✔ |
| BVA-07 | Çekim tutarı | ≤ bakiye (R-3.4) | = bakiye | Kabul, bakiye 0 | 422 "Yetersiz bakiye" | ✘ **H-06** |
| BVA-08 | Çekim tutarı | ≤ bakiye | bakiye + 0,01 | 422 | 422 | ✔ |
| BVA-09 | Çekim tutarı | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-10 | STANDARD günlük çekim | ≤ 5.000 | 3.000 + 2.000 | Kabul | Kabul | ✔ |
| BVA-11 | STANDARD günlük çekim | ≤ 5.000 | 3.000 + 2.000,01 | 422 | 422 | ✔ |
| BVA-12 | STANDARD tek çekim | ≤ 5.000 | 5.000,00 ; 5.000,01 | Kabul ; 422 | Kabul ; 422 | ✔ |
| BVA-13 | PREMIUM günlük çekim | ≤ 20.000 | 15.000 + 5.000 | Kabul | 422 "Günlük çekim limiti aşıldı" | ✘ **H-05** |
| BVA-14 | PREMIUM günlük çekim | ≤ 20.000 | 15.000 + 5.000,01 | 422 | 422 | ✔ |
| BVA-15 | Transfer tutarı | ≤ kaynak bakiye (R-4.5) | = bakiye | Kabul | Kabul | ✔ |
| BVA-16 | Transfer tutarı | ≤ kaynak bakiye | bakiye + 0,01 | 422, iki bakiye değişmez | 422 | ✔ |
| BVA-17 | Transfer tutarı | > 0 | 0 ; 0,01 | 400 ; kabul | 400 ; kabul | ✔ |
| BVA-18 | Başlangıç bakiyesi | ≥ 0 (R-1.4) | 0 ; −0,01 | Kabul ; 400 | Kabul ; **kabul** | ✘ **H-01** |
| BVA-19 | Faiz (STANDARD) | Örnek tablo (R-8.3) | 1.000,00 | Faiz 2,50, bakiye 1.002,50 | 1.002,00 | ✘ **H-03** |
| BVA-20 | Faiz (PREMIUM, yarım yukarı) | Örnek tablo | 1.000,00 | Faiz 4,17, bakiye 1.004,17 | 1.004,00 | ✘ **H-03** |
| BVA-21 | Faiz (STANDARD) | Örnek tablo | 12.000,00 | Faiz 30,00, bakiye 12.030,00 | 12.030,00 | ✔ |
| BVA-22 | Faiz (PREMIUM, kuruşlu) | Örnek tablo | 2.500,50 | Faiz 10,42, bakiye 2.510,92 | 2.510,50 | ✘ **H-03** |
| BVA-23 | Faiz (sıfır bakiye) | Örnek tablo | 0,00 | 0,00 | 0,00 | ✔ |

### 2.3 Karar Tablosu

**a) Transfer kuralları** (R-4.1 – R-4.5). "–" = önemsiz (değerlendirilmeyen koşul).

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 | K10 |
|---------------|----|----|----|----|----|----|----|----|----|-----|
| **Koşul:** Tutar > 0 | E | E | E | E | E | E | E | H | E | E |
| **Koşul:** Kaynak mevcut | E | E | E | E | E | E | E | – | E | H |
| **Koşul:** Hedef mevcut | E | E | E | E | E | E | E | – | H | E |
| **Koşul:** Kaynak durumu | ACTIVE | ACTIVE | FROZEN | ACTIVE | ACTIVE | CLOSED | ACTIVE | – | ACTIVE | – |
| **Koşul:** Hedef durumu | ACTIVE | ACTIVE | ACTIVE | FROZEN | CLOSED | ACTIVE | – | – | – | ACTIVE |
| **Koşul:** Kaynak ≠ hedef | E | E | E | E | E | E | H | – | E | E |
| **Koşul:** Bakiye yeterli | E | H | E | E | E | – | E | – | – | – |
| **Eylem:** Beklenen | Transfer, 200 | 422 | 409 | 409 | 409 | 409 | 400 | 400 | 404 | 404 |
| **Eylem:** Bakiyeler | Değişir | Değişmez | Değişmez | Değişmez | Değişmez | Değişmez | Değişmez | Değişmez | Değişmez | Değişmez |
| Test ID | DT-01 | DT-02 | DT-03 | DT-04 | DT-05 | DT-06 | DT-07 | DT-08 | DT-09 | DT-10 |
| Gerçekleşen | 200 | 422 | 409 | **200, para aktarıldı** | **200, para aktarıldı** | 409 | **200** | 400 | 404 | 404 |
| Sonuç | ✔ | ✔ | ✔ | ✘ H-10 | ✘ H-10 | ✔ | ✘ H-09 | ✔ | ✔ | ✔ |

**b) Limit kuralları** (Bölüm 3: hesap türü × tutar × işlem türü)

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 |
|---------------|----|----|----|----|----|----|
| **Koşul:** Hesap türü | STANDARD | PREMIUM | STANDARD | PREMIUM | STANDARD | STANDARD |
| **Koşul:** İşlem | Yatırma 20.000 | Yatırma 20.000 | Günlük çekim 6.000 | Günlük çekim 6.000 | Transfer + çekim (transferler limite sayılmaz) | FAILED deneme + çekim (FAILED limite sayılmaz) |
| **Koşul:** Limit içinde mi? | H (10.000) | E (50.000) | H (5.000) | E (20.000) | E | E |
| **Eylem:** Beklenen | 422 | Kabul | 422 | Kabul | Kabul | Kabul |
| Test ID | DT-11 | DT-11 | DT-12 | DT-12 | DT-13 | DT-14 |
| Sonuç | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |

Limit sınırlarının tam değerleri (10.000 / 50.000 / 5.000 / 20.000) BVA-03 … BVA-14'te sınanmıştır.

### 2.4 Durum Geçiş Tablosu

§4.2'deki tablonun **tüm satırları** (geçerli ve geçersiz geçişler) ile §4.3 (duruma göre izin
verilen işlemler) sınanmıştır.

| Test ID | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|------------------|------|----------------|-------------------|-------|
| ST-01 | ACTIVE | freeze | FROZEN (bakiye korunur) | FROZEN | ✔ |
| ST-02 | ACTIVE | unfreeze | 409, ACTIVE kalır | 409, ACTIVE | ✔ |
| ST-03 | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | ACTIVE (bakiye ≠ 0) | close | 409, ACTIVE kalır | **200, CLOSED** | ✘ **H-07** |
| ST-05 | FROZEN | freeze | 409, FROZEN kalır | **200, FROZEN** (geçiş kabul edildi) | ✘ **H-08** |
| ST-06 | FROZEN | unfreeze | ACTIVE (bakiye korunur) | ACTIVE | ✔ |
| ST-07 | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-08 | FROZEN (bakiye ≠ 0) | close | 409, FROZEN kalır | **200, CLOSED** | ✘ **H-07** |
| ST-09 | CLOSED | freeze | 409, CLOSED kalır | 409, CLOSED | ✔ |
| ST-10 | CLOSED | unfreeze | 409, CLOSED kalır | 409, CLOSED | ✔ |
| ST-11 | CLOSED | close | 409, CLOSED kalır | 409, CLOSED | ✔ |
| ST-12 | FROZEN | calculateInterest | 409, bakiye değişmez | 409 | ✔ |
| ST-13 | CLOSED | calculateInterest | 409 | 409 | ✔ |
| ST-14 | FROZEN / CLOSED | Sorgulama ve işlem geçmişi | İzin verilir (200) | 200 | ✔ |

Bunlara ek olarak FROZEN/CLOSED hesapta yatırma (EP-14/15), çekme (EP-19/20) ve transfer (DT-03 … DT-06)
yukarıdaki tablolarda yer alır.

### 2.5 İşlem Kaydı Testleri (EP — §6 tablosu)

| Test ID | Test metodu | Durum | Beklenen kayıt | Gerçekleşen | Sonuç |
|---------|-------------|-------|----------------|-------------|-------|
| TR-01 | `hesapAcilisi_islemKaydiOlusmaz` | Hesap açılışı | Kayıt yok, geçmiş `[]` | `[]` | ✔ |
| TR-02 | `basariliYatirma_successKaydi` | Başarılı yatırma | DEPOSIT/SUCCESS, `balanceAfter` = yeni bakiye | Uygun | ✔ |
| TR-03 | `basariliCekme_successKaydi` | Başarılı çekme | WITHDRAWAL/SUCCESS | Uygun | ✔ |
| TR-04 | `reddedilenYatirma_failedKaydi` | Yatırma (limit aşımı) reddi | DEPOSIT/FAILED, `balanceAfter` değişmemiş | Kayıt yok | ✘ **H-11** |
| TR-05 | `reddedilenYatirmaNegatifTutar_failedKaydi` | Yatırma (negatif tutar) reddi | DEPOSIT/FAILED | Kayıt yok | ✘ **H-11** |
| TR-06 | `reddedilenYatirmaDondurulmus_failedKaydi` | Yatırma (FROZEN hesap) reddi | DEPOSIT/FAILED | Kayıt yok | ✘ **H-11** |
| TR-07 | `reddedilenCekme_failedKaydi` | Çekme (yetersiz bakiye) reddi | WITHDRAWAL/FAILED | Kayıt yok | ✘ **H-11** |
| TR-08 | `reddedilenCekmeLimit_failedKaydi` | Çekme (günlük limit) reddi | WITHDRAWAL/FAILED | Kayıt yok | ✘ **H-11** |
| TR-09 | `basariliTransfer_ikiKayit` | Başarılı transfer | İki hesapta TRANSFER/SUCCESS | Uygun | ✔ |
| TR-10 | `faiz_interestKaydi` | Faiz | INTEREST/SUCCESS, `amount` = faiz | Uygun | ✔ |
| TR-11 | `durumDegisiklikleri_kayitOlusturmaz` | Dondurma/çözme/kapatma | Kayıt yok | Kayıt yok | ✔ |
| TR-12 | `gecmis_azalanSiraVeTumKayitlar` | Geçmiş | SUCCESS + FAILED, azalan sıra (4 kayıt) | 3 kayıt (FAILED yok) | ✘ **H-11** |

---

## 3. Beyaz Kutu Test Sonuçları
(JaCoCo ekran görüntüsü ve açıklama)

`AccountService` ve `TransactionService`'in her `if`/`else` dalı, kısa devre koşulu (`||`) ve üçlü
operatörü için test yazıldı:
[`AccountServiceWhiteBoxTest`](../src/test/java/tr/edu/sakarya/bil002/whitebox/AccountServiceWhiteBoxTest.java)
(WB-01 … WB-29) ve
[`TransactionServiceWhiteBoxTest`](../src/test/java/tr/edu/sakarya/bil002/whitebox/TransactionServiceWhiteBoxTest.java)
(TWB-01 … TWB-05). Kapsama verisi: [kapsama/jacoco.csv](kapsama/jacoco.csv) (tüm testlerle, `mvn test`).

- **Branch Coverage (`service` paketi): %100** (52/52 dal)
- **Statement (Line) Coverage (`service` paketi): %100** (135/135 satır, komut kapsamı %100)
- Proje geneli: dal %98,2 (55/56), satır %84,8 (290/342)

| Sınıf | Dal (kapsanan/toplam) | Satır (kapsanan/toplam) |
|-------|----------------------:|------------------------:|
| `AccountService` | 48/48 | 107/107 |
| `TransactionService` | dal yok | 14/14 |
| `AccountSummaryService` (TDD) | 4/4 | 14/14 |

![JaCoCo service paketi](img/jacoco.png)

![JaCoCo proje geneli](img/jacoco-genel.png)

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `createAccount` | `ownerName == null` (‖ ilk koşul true) | WB-01 `createAccount_adNullDali` | ✔ |
| `createAccount` | `ownerName.isBlank()` (‖ ikinci koşul true) | WB-02 `createAccount_adBoslukDali` | ✔ |
| `createAccount` | `!STANDARD && !PREMIUM`: STANDARD (kısa devre), PREMIUM, geçersiz | WB-03 `createAccount_turKontrolununTumDallari` | ✔ |
| `createAccount` | `initialBalance != null ? … : 0.0` iki dal | WB-04 `createAccount_baslangicBakiyesiTernary` | ✔ |
| `generateAccountNumber` | Çakışan numara (benzersizlik) | WB-05 `createAccount_hesapNumarasiCakismasi_benzersizOlmali` | ✔ (✘ **H-14**) |
| `deposit` | `amount == null` | WB-06 `deposit_tutarNullDali` | ✔ |
| `deposit` | `amount < 0` | WB-07 `deposit_negatifTutarDali` | ✔ |
| `deposit` / `requireActive` | `status != ACTIVE` true/false | WB-08 `deposit_aktifDegilDali` | ✔ |
| `checkDepositLimit` | PREMIUM/STANDARD üçlü + `amount > limit` | WB-09 `deposit_limitDallari` | ✔ |
| `getAccount` | `orElseThrow` (hesap yok) | WB-10 `deposit_olmayanHesapDali` | ✔ |
| `withdraw` | `amount == null`, `amount <= 0` | WB-11 `withdraw_tutarKontrolDallari` | ✔ |
| `ensureSufficientBalance` | `amount >= balance` true | WB-12 `withdraw_yetersizBakiyeDali` | ✔ |
| `checkDailyWithdrawalLimit` | STANDARD dalı `total > 5000` true/false | WB-13 `withdraw_gunlukLimitKontrol_standart` | ✔ |
| `checkDailyWithdrawalLimit` | PREMIUM dalı `total >= 20000`: tam sınır | WB-14 `withdraw_gunlukLimitKontrol_premium` | ✔ (✘ **H-05**) |
| `checkDailyWithdrawalLimit` | PREMIUM dalı limit altı / üstü | WB-15 `withdraw_gunlukLimitPremiumDallari` | ✔ |
| `ensureSufficientBalance` | `amount == balance` (eşitlik sınırı) | WB-16 `withdraw_tamBakiyeKosulu` | ✔ (✘ **H-06**) |
| `withdraw` | Durum kontrolü eksik (FROZEN hesap) | WB-17 `withdraw_durumKontroluEksik` | ✔ (✘ **H-04**) |
| `transfer` | `amount == null`, `amount <= 0` | WB-18 `transfer_tutarKontrolDallari` | ✔ |
| `validateTransferParties` | `source.status != ACTIVE` | WB-19 `transfer_kaynakAktifDegilDali` | ✔ |
| `transfer` | `source.balance < amount` true/false | WB-20 `transfer_bakiyeKontrolDallari` | ✔ |
| `validateTransferParties` | Hedef durumu / aynı hesap kontrolü yok | WB-21 `transfer_hedefVeAyniHesapKontroluEksik` | ✔ (✘ **H-09/H-10**) |
| `freezeAccount` | `status == CLOSED` true/false | WB-22 `freeze_dallar` | ✔ |
| `unfreezeAccount` | `status != FROZEN` true/false | WB-23 `unfreeze_dallar` | ✔ |
| `closeAccount` | `status == CLOSED` true/false | WB-24 `close_dallar` | ✔ |
| `calculateInterest` | `requireActive` false | WB-25 `faiz_aktifDegilDali` | ✔ |
| `calculateInterest` | `PREMIUM ? 5 : 3` iki dal | WB-26 `faiz_oranDallari` | ✔ |
| `calculateInterest` | `long` aritmetiği, STANDARD 1.000 | WB-27 `calculateInterest_standartHesap_dogruFaiz` | ✔ (✘ **H-03**) |
| `calculateInterest` | Kuruşlu bakiye, PREMIUM 1.000,99 | WB-28 `calculateInterest_premiumHesap_dogruFaiz` | ✔ (✘ **H-03**) |
| `findAccount` / `getAllAccounts` / `getTransactionHistory` | Optional dolu/boş, liste | WB-29 `sorgu_dallari` | ✔ |
| `TransactionService.record` | `balanceAfter` ve durum | TWB-01 `record_bakiyeVeDurum` | ✔ |
| `getDailyWithdrawalTotal` | Yalnızca WITHDRAWAL + SUCCESS | TWB-02 `gunlukToplam_yalnizcaBasariliCekimler` | ✔ |
| `getDailyWithdrawalTotal` | Önceki günlerin kayıtları (tarih filtresi yok) | TWB-03 `gunlukToplam_oncekiGunlerDahilEdilmemeli` | ✔ (✘ **H-12**) |
| `withdraw` + `getDailyWithdrawalTotal` | Dünkü çekimler bugünü etkilememeli | TWB-04 `withdraw_dunkuCekimlerBugunuEtkilememeli` | ✔ (✘ **H-12**) |
| `getHistory` | Zaman azalan, eşit zamanda id azalan | TWB-05 `gecmis_siralama` | ✔ |

**Beyaz kutuya özgü teknikler:**

- **Zamana bağlı kural (H-12):** Testte bir gün beklenemeyeceği için `TransactionRepository` ile
  **geçmiş tarihli** WITHDRAWAL/SUCCESS kayıtları doğrudan veritabanına yazıldı. `@PrePersist`,
  `timestamp` yalnızca `null` ise doldurduğu için bu mümkün oldu. Ardından bugünkü günlük toplam
  ölçüldü (TWB-03/04).
- **Rastgelelik (H-14):** `AccountService`'in özel `random` alanı, test süresince her çağrıda aynı
  sayıyı dönen bir `Random` alt sınıfıyla değiştirildi. Bunun için `AopTestUtils.getTargetObject` ve
  `ReflectionTestUtils` kullanıldı. Alan `finally` bloğunda eski haline getirildi. Bu şekilde
  9·10⁹'da bir olasılıklı çakışma deterministik olarak üretildi (WB-05).

**Kapsanamayan dallar:** `service` paketinde kapsanmayan dal **yoktur**. Proje genelinde kalan tek dal
`GlobalExceptionHandler.handleOther`'ın `ErrorResponse` olmayan (beklenmeyen hata → 500) koludur
(satır 65-66). Bu kol, normal API kullanımında yalnızca altyapı hatasında (örn. veritabanı
kilitlenmesi) tetiklenir. MockMvc testlerinde bunu üretmek için servis katmanını mock'lamak
gerekirdi; `service` paketi hedefinin dışında kaldığı için bilinçli olarak bırakıldı. Bu kolun gerçekte
çalıştığı yük testinde görüldü: JMeter S2'de 500 yanıtları (Bölüm 7).

**Önemli gözlem:** %100 dal kapsamına rağmen H-12, H-14 ve H-15, yalnızca "doğru veri/doğru koşul"
seçildiğinde ortaya çıktı. Örneğin dal kapsamı `total >= 20000` koşulunun iki kolunu da çalıştırır,
ancak `=` sınırını özel olarak denemezseniz H-05'i görmezsiniz. Kapsama, testlerin **yeterliliğinin**
değil, yalnızca **ulaştığı yerlerin** ölçüsüdür.

---

## 4. TDD Uygulaması
(Hangi özellik için, nasıl uygulandı)

- **Özellik:** `GET /api/accounts/{accountNumber}/summary`. Toplam yatırılan, toplam çekilen ve işlem
  sayısını döner. Tanım:
  - Yalnızca `SUCCESS` işlemler sayılır.
  - `totalDeposited` = DEPOSIT tutarları, `totalWithdrawn` = WITHDRAWAL tutarları.
  - Transfer ve faiz toplamlara girmez, ama işlem sayısına girer.
  - Olmayan hesap için 404 döner.

  Yanıt örneği:

  ```json
  {"accountNumber":"1234567890","totalDeposited":700.0,"totalWithdrawn":200.0,"transactionCount":3}
  ```

- **Kırmızı (Red):** [`HesapOzetiTddTest`](../src/test/java/tr/edu/sakarya/bil002/tdd/HesapOzetiTddTest.java)
  önce yazıldı (MockMvc). Endpoint olmadığı için istek 404'e düştü ve 3 test kırmızı oldu. Olmayan hesap
  testi ise tesadüfen geçti. Tam çıktı: [notlar/tdd-red-cikti.txt](notlar/tdd-red-cikti.txt)

  ```text
  [ERROR] Tests run: 4, Failures: 3, Errors: 0, Skipped: 0
  [ERROR]   HesapOzetiTddTest.ozet_islemsizHesap:57 Status expected:<200> but was:<404>
  [ERROR]   HesapOzetiTddTest.ozet_transferVeFaizToplamaGirmez:72 Status expected:<200> but was:<404>
  [ERROR]   HesapOzetiTddTest.ozet_yatirmaCekmeToplamlari:44 Status expected:<200> but was:<404>
  [INFO] BUILD FAILURE
  ```

- **Yeşil (Green):** Testleri geçiren en küçük değişiklik yapıldı: **yeni** bir
  `AccountSummaryController` eklendi. Geçmiş, `AccountService.getTransactionHistory` ile alındı
  (olmayan hesapta 404 buradan geliyor), toplamlar controller içinde bir döngüyle `Map` olarak
  döndürüldü. Mevcut sınıfların hiçbiri değiştirilmedi.
- **Yeniden düzenleme (Refactor):** Hesaplama, controller'dan yeni `AccountSummaryService`'e taşındı.
  `Map` yerine tip güvenli `AccountSummary` record DTO kullanıldı. Döngü, stream + yardımcı `total()`
  metoduyla sadeleştirildi. Testler değiştirilmeden yeşil kaldı.
- **Ek döngü:** Sonradan "FAILED işlemler sayılmamalı" testi (TDD-05) eklendi. Servis zaten
  `SUCCESS` filtresi uyguladığı için yeşil geçti.
- **İlgili commit'ler:**

  | Adım | Commit | Mesaj |
  |------|--------|-------|
  | Red | [`f7aec28`](https://github.com/talhacuce87/bil002-bankaccount/commit/f7aec28) | `test(red): hesap özeti için başarısız test` |
  | Green | [`2340eda`](https://github.com/talhacuce87/bil002-bankaccount/commit/2340eda) | `feat(green): hesap özeti endpoint'i` |
  | Refactor | [`82c01ec`](https://github.com/talhacuce87/bil002-bankaccount/commit/82c01ec) | `refactor: özet hesaplamasını AccountSummaryService'e taşı` |
  | Ek test | [`006c17c`](https://github.com/talhacuce87/bil002-bankaccount/commit/006c17c) | `test(tdd): özet FAILED işlemleri saymamalı` |

> Not: Mevcut uygulama FAILED kaydı hiç oluşturmadığı için (H-11) TDD-05 bu koşulu, kaydı doğrudan
> `TransactionRepository` ile yazarak sınar.

---

## 5. BDD Senaryoları
(Feature dosyalarının listesi ve açıklamaları)

Adım tanımları `tr.edu.sakarya.bil002.bdd` paketindedir ve her cümle yalnızca bir sınıfta tanımlıdır:

- `OrtakAdimlar` (Given/Then)
- `ParaYatirmaAdimlari`, `ParaCekmeAdimlari`, `TransferAdimlari`, `HesapDurumuAdimlari`, `FaizAdimlari`,
  `HesapAcmaAdimlari` (When)

Senaryolar arası durum `@ScenarioScope` `SenaryoBaglami` ile taşınır. `@hata` etiketi yalnızca ilgili
senaryoya veya `Examples` bloğuna konmuştur (feature dosyasının tamamına değil).

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| `hesap_acma.feature` | 10 (3 senaryo / outline) | Geçerli açılış (STANDARD/PREMIUM), bakiyesiz açılış, geçersiz ad/tür, negatif başlangıç bakiyesi | 8 ✔, 2 ✘ (@hata, H-01) |
| `para_yatirma.feature` | 10 (6) | Geçerli yatırma, tür bazlı tek seferlik limit (outline), negatif/0 tutar, FROZEN hesap, FAILED kaydı | 8 ✔, 2 ✘ (H-02, H-11) |
| `para_cekme.feature` | 10 (6) | Geçerli çekme, bakiye aşımı, tam bakiye, günlük limit toplamı (outline), transferlerin limite sayılmaması, FROZEN hesap | 7 ✔, 3 ✘ (H-06, H-05, H-04) |
| `transfer.feature` | 10 (6) | Başarılı transfer, tutar/bakiye (outline), FROZEN kaynak, olmayan hedef + atomiklik, FROZEN hedef, aynı hesap | 8 ✔, 2 ✘ (H-10, H-09) |
| `hesap_durumu.feature` | 12 (2) | §4.2'nin 11 satırı (outline) + CLOSED hesabın tekrar açılamaması | 9 ✔, 3 ✘ (H-07 ×2, H-08) |
| `faiz.feature` | 7 (2) | Gereksinimlerdeki 5 faiz örneği (outline) + FROZEN/CLOSED hesaba faiz | 4 ✔, 3 ✘ (H-03) |
| `ornek_senaryo.feature` (şablon) | 2 | Örnek dosya (sayıma dahil değil) | 2 ✔ |
| **Toplam** | **61** | | **46 ✔, 15 ✘ (hepsi @hata)** |

Örnek (iş diliyle, kod ayrıntısı yok):

```gherkin
@hata
Scenario: Bakiyenin tamamı çekilebilir
  Given bakiyesi 500 TL olan aktif bir STANDARD hesap mevcut
  When hesaptan 500 TL çekilir
  Then işlem başarılı olmalı
  And bakiye 0 TL olmalı
```

---

## 6. Entegrasyon ve API Testleri
(Postman koleksiyonu özeti)

### 6.1 MockMvc entegrasyon testleri

Sınıflar: [`AccountControllerIntegrationTest`](../src/test/java/tr/edu/sakarya/bil002/integration/AccountControllerIntegrationTest.java)
ve [`TransactionControllerIntegrationTest`](../src/test/java/tr/edu/sakarya/bil002/integration/TransactionControllerIntegrationTest.java).

- Her endpoint için en az bir başarılı ve bir hatalı istek vardır.
- Hata yanıtlarında §7 gövdesi (`timestamp`, `status`, `error`, `message`, `path`) JsonPath ile
  doğrulanır.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | POST | `/api/accounts` (geçerli) | 201 | 201 | ✔ |
| API-02 | POST | `/api/accounts` (geçersiz tür / boş ad / eksik alan) | 400 | 400 | ✔ |
| API-03 | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✔ |
| API-04 | POST | `/api/accounts` (negatif başlangıç bakiyesi) | 400 | 201 | ✘ **H-01** |
| API-05 | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-06 | DELETE | `/api/accounts` (desteklenmeyen metot) | 405 + JSON gövde | 405 | ✔ |
| API-07 | GET | `/api/accounts/{no}` (mevcut) | 200 | 200 | ✔ |
| API-08 | GET | `/api/accounts/{no}` (olmayan) | 404 | 200 (boş gövde) | ✘ **H-13** |
| API-09 | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| API-10 | POST | `/deposit` (eksik tutar, bozuk JSON, yok, FROZEN, limit) | 400 / 400 / 404 / 409 / 422 | Aynı | ✔ |
| API-11 | POST | `/deposit` (`amount = 0`) | 400 | 200 | ✘ **H-02** |
| API-12 | POST | `/api/accounts/{no}/withdraw` | 200 | 200 | ✔ |
| API-13 | POST | `/withdraw` (0 tutar, yok, yetersiz bakiye, günlük limit) | 400 / 404 / 422 / 422 | Aynı | ✔ |
| API-14 | POST | `/withdraw` (FROZEN hesap) | 409 | 200 | ✘ **H-04** |
| API-15 | POST | `/freeze`, `/unfreeze`, `/close` (bakiye 0) | 200 | 200 | ✔ |
| API-16 | POST | Durum işlemleri hataları (yok, ACTIVE unfreeze, CLOSED freeze/close) | 404 / 409 / 409 | Aynı | ✔ |
| API-17 | POST | `/freeze` (zaten FROZEN) | 409 | 200 | ✘ **H-08** |
| API-18 | POST | `/close` (bakiyeli hesap) | 409 | 200 | ✘ **H-07** |
| API-19 | POST | `/api/accounts/{no}/interest` | 200 | 200 | ✔ |
| API-20 | POST | `/interest` (yok, FROZEN) | 404 / 409 | Aynı | ✔ |
| API-21 | GET | `/api/accounts/{no}/transactions` | 200, en yeni ilk | 200 | ✔ |
| API-22 | GET | `/api/accounts/{no}/transactions` (yok) | 404 | 404 | ✔ |
| API-23 | GET | `/api/accounts/{no}/summary` (TDD) | 200 / 404 | 200 / 404 | ✔ |
| API-24 | POST | `/api/accounts` (çok sayıda) | Benzersiz, 10 hane | Uygun | ✔ |
| API-30 | POST | `/api/transactions/transfer` (geçerli) | 200 | 200 | ✔ |
| API-31 | POST | `/transfer` (geçersiz tutar, eksik alan, bozuk JSON) | 400 | 400 | ✔ |
| API-32 | POST | `/transfer` (olmayan hesap) | 404 | 404 | ✔ |
| API-33 | POST | `/transfer` (kaynak FROZEN) | 409 | 409 | ✔ |
| API-34 | POST | `/transfer` (yetersiz bakiye) | 422 | 422 | ✔ |
| API-35 | POST | `/transfer` (aynı hesap) | 400 | 200 | ✘ **H-09** |
| API-36 | POST | `/transfer` (hedef FROZEN) | 409 | 200 | ✘ **H-10** |
| API-37 | GET | `/api/transactions/{no}` | 200 | 200 | ✔ |
| API-38 | GET | `/api/transactions/{no}` (olmayan) | 404 | 404 | ✔ |

### 6.2 Postman koleksiyonu

[`postman/bankaccount.postman_collection.json`](postman/bankaccount.postman_collection.json) (v2.1):

- 4 klasörde **38 istek** ve **67 `pm.test` doğrulaması** var.
- Hesap numaraları `hesapNo`, `hesapNo2` ve `hesapNo3` ortam değişkenleriyle istekler arasında taşınır.
- Adres `{{baseUrl}}` ile verilir. Ortamlar: [`yerel`](postman/yerel.postman_environment.json) ve
  [`canli`](postman/canli.postman_environment.json). Canlı ortam dosyasında token yerine `<TOKEN>`
  yazılıdır.
- Adında `(H-xx)` geçen istekler bilinen bir hatayı gösterir ve kırmızı olması beklenir.
- Koleksiyon, [`scripts/postman_olustur.py`](../scripts/postman_olustur.py) ile üretilir.

```bash
# yerel
newman run docs/postman/bankaccount.postman_collection.json -e docs/postman/yerel.postman_environment.json
# canlı (token yalnızca komut satırında, repoda yok)
newman run docs/postman/bankaccount.postman_collection.json -e docs/postman/canli.postman_environment.json \
  --env-var baseUrl=https://lab.mykucukkara.com/s/<TOKEN>
```

| Ortam | İstek | Doğrulama | Başarısız doğrulama | Başarısız olanlar |
|-------|------:|----------:|--------------------:|-------------------|
| Yerel (`localhost:8080`) | 38 | 67 | 9 | 04 (H-01), 08 (H-13), 12 (H-02), 17 (H-03), 32 (H-09), 41 (H-08), 43 (H-04), 44 (H-10), 47 (H-07). Hepsi beklenen hatalar. Çıktı: [notlar/newman-yerel.txt](notlar/newman-yerel.txt) |
| Canlı (`lab.mykucukkara.com`) | — | — | — | Canlı ortamda aynı kuralları kapsayan kontroller `scripts/canli_kabul.ps1` ile çalıştırıldı: 22 kontrol, 15 sapma (bkz. 6.3). |

### 6.3 Canlı servis kabul ve keşif testi (§5.9)

Canlı servise yalnızca API üzerinden erişen iki kabul scripti var. Her kontrolde yeni hesap açılır
ve token dosyalara yazılmaz (`<TOKEN>` olarak maskelenir).

| Script | Ortam | Kontrol |
|--------|-------|---------|
| [`scripts/canli_kabul.ps1`](../scripts/canli_kabul.ps1) | Windows PowerShell | CL-01 … CL-22; eşzamanlı yatırma, transfer ve hesap açılışı dahil |
| [`scripts/canli_kabul.sh`](../scripts/canli_kabul.sh) | Bash | K-01 … K-28; aynı kurallar, yerel doğrulama için de kullanıldı |

```powershell
powershell -ExecutionPolicy Bypass -File scripts\canli_kabul.ps1 -Base "https://lab.mykucukkara.com/s/<TOKEN>"
```

**Canlı servis sonucu (18.12.2026 18:20):**
[canli/canli_kabul_sonuc.md](canli/canli_kabul_sonuc.md) ([CSV](canli/canli_kabul_sonuc.csv)).
22 kontrolün 7'si gereksinime uygun, **15'i sapıyor**.

| ID | Kural | Kontrol | Beklenen | Canlıda gerçekleşen | Sonuç |
|----|-------|---------|----------|---------------------|-------|
| CL-01 | R-1.5, R-1.6 | STANDARD hesap açma | 201, 10 haneli no, ACTIVE | 201, 10 haneli no, ACTIVE | ✔ |
| CL-02 | R-1.4 | Negatif başlangıç bakiyesi (−100) | 400 | 201 | ✘ **H-01** |
| CL-03 | R-1.2 | Küçük harf hesap türü | 400 | 400 | ✔ |
| CL-04 | R-10.2 | Olmayan hesabı sorgulama | 404 | 200 | ✘ **H-13** |
| CL-05 | R-2.2 | 0 TL yatırma | 400, bakiye 100 | 200, bakiye 100 | ✘ **H-02** |
| CL-06 | R-2.4 | STANDARD tam 10.000 TL yatırma | 200 | 200 | ✔ |
| CL-07 | R-2.4 | STANDARD 10.000,01 TL yatırma | 422 | 422 | ✔ |
| CL-08 | R-3.4 | Bakiyenin tamamını çekme (300/300) | 200, bakiye 0 | 422, bakiye 300 | ✘ **H-06** |
| CL-09 | R-3.3 | FROZEN hesaptan 100 TL çekim | 409, bakiye 500 | 200, bakiye 400 | ✘ **H-04** |
| CL-10 | R-3.5 | PREMIUM tam 20.000 TL günlük çekim | 200 | 422 | ✘ **H-05** |
| CL-11 | R-3.5 | STANDARD 5.000 + 0,01 TL çekim | 422 | 422 | ✔ |
| CL-12 | R-3.8 | Yetersiz bakiyeli çekimden sonra FAILED kaydı | 1 WITHDRAWAL/FAILED | 0 kayıt | ✘ **H-11** |
| CL-13 | R-5.1 | FROZEN hesabı tekrar dondurma | 409 | 200 | ✘ **H-08** |
| CL-14 | R-7.2 | Bakiyesi 500 TL olan hesabı kapatma | 409, ACTIVE | 200, CLOSED | ✘ **H-07** |
| CL-15 | R-8.3 | STANDARD 1.000 TL aylık faiz | 1.002,50 | 1.002,00 | ✘ **H-03** |
| CL-16 | R-8.3 | PREMIUM 2.500,50 TL aylık faiz | 2.510,92 | 2.510,50 | ✘ **H-03** |
| CL-17 | R-4.6 | Geçerli 250 TL transfer | 200, 750 / 250 | 200, 750 / 250 | ✔ |
| CL-18 | R-4.3 | FROZEN hedef hesaba transfer | 409, kaynak 1.000 | 200, kaynak 900 | ✘ **H-10** |
| CL-19 | R-4.4 | Aynı hesaba transfer | 400 | 200 | ✘ **H-09** |
| CL-20 | R-2.5, G-4 | 200 eşzamanlı 10 TL yatırma (200'ü de başarılı) | Bakiye 2.000 | **1.970** | ✘ **H-15** |
| CL-21 | G-5 | 100 eşzamanlı transfer (98 × 200, 2 × 500): iki bakiyenin toplamı | 100.000 | **99.990** | ✘ **H-15** |
| CL-22 | R-1.5 | 100 eşzamanlı hesap açılışında benzersiz numara | 100 benzersiz | 100 benzersiz | ✔ (H-14 canlıda tetiklenmedi) |

| Ortam | Uygun | Sapma (✘) | Sapan kontroller → hata |
|-------|------:|----------:|-------------------------|
| Yerel doğrulama ([notlar/yerel-kabul-sonuc.md](notlar/yerel-kabul-sonuc.md)) | 15 | 13 | K-02→H-01, K-06→H-13, K-08→H-02, K-11→H-11, K-12→H-06, K-15→H-05, K-16→H-04, K-18→H-08, K-19→H-07, K-21→H-09, K-22→H-10, K-25/26→H-03 |
| **Canlı servis** ([canli/canli_kabul_sonuc.md](canli/canli_kabul_sonuc.md)) | 7 | 15 | CL-02→H-01, CL-04→H-13, CL-05→H-02, CL-08→H-06, CL-09→H-04, CL-10→H-05, CL-12→H-11, CL-13→H-08, CL-14→H-07, CL-15/16→H-03, CL-18→H-10, CL-19→H-09, CL-20/21→H-15 |

H-12 (önceki günlerin çekimleri) ve H-14 (numara çakışması) API üzerinden deterministik olarak
üretilemez. Bunlar yalnızca beyaz kutu testleriyle kanıtlanmıştır. Yerelde bulunan diğer 13 hatanın
hepsi canlı serviste de doğrulandı.

**Yalnızca canlı servis ve eşzamanlılık altında görülen bulgu: H-15.** CL-20'de 200 eşzamanlı yatırmanın
hepsi `200` döndü, ama bakiyeye 197'si yansıdı (30 TL kayıp). CL-21'de eşzamanlı transferlerden sonra
iki hesabın toplamı 10 TL eksildi ve 2 istek `500` döndü. Tek iş parçacıklı hiçbir kontrol bu hatayı
göstermez.


![Canlı kabul testinin terminal çıktısı](img/canli.png)

![Canlı kabul testinin sonuç dosyası (docs/canli/canli_kabul_sonuc.md)](img/canli_sonuc.png)

---

## 7. Performans Testi Sonuçları
(JMeter raporu özeti, grafik)

Test planı: [`performans/bankaccount-yuk-testi.jmx`](../performans/bankaccount-yuk-testi.jmx) (JMeter 5.6.3).
İş parçacığı grupları sırayla çalışır (`serialize_threadgroups`).

| Grup | Ne yapar |
|------|----------|
| **setUp** | Yeni hesaplar açar: Y (PREMIUM, 1.000 TL) yatırma hedefi, A ve B (STANDARD, 10.000'er TL) transfer çifti |
| **S1** | 50 eşzamanlı kullanıcı, 60 sn boyunca Y hesabına 10 TL yatırma + bakiye sorgulama |
| **S2** | 20 eşzamanlı kullanıcı, 60 sn boyunca A→B ve B→A 5 TL transfer (aynı iki hesap, çift yönlü) |
| **tearDown** | Y, A ve B'nin son bakiyelerini `son_bakiyeler.json` dosyasına yazar |

[`performans/tutarlilik_kontrol.py`](../performans/tutarlilik_kontrol.py) sonuç CSV'sinden şunları
hesaplar:

- örnekleyici başına ortalama / 90p / min / maks / throughput / hata %
- HTTP kod dağılımı
- **bakiye tutarlılığı:**
  - S1: `1.000 + başarılı yatırma sayısı × 10` = Y'nin son bakiyesi
  - S2: A + B = 20.000

Kullanıcı sayısı, süre ve hedef `-J` özellikleriyle değiştirilebilir. Token yalnızca komut satırında
verilir.

```bash
jmeter -n -t performans/bankaccount-yuk-testi.jmx -JTOKEN=<token> \
  -l performans/sonuclar/sonuc.csv -e -o performans/sonuclar/html
python performans/tutarlilik_kontrol.py performans/sonuclar/sonuc.csv performans/sonuclar/son_bakiyeler.json
```

**Canlı servis eşzamanlılık sonuçları** (`scripts/canli_kabul.ps1`, .NET `HttpClient` ile paralel istekler, 18.12.2026 18:20; ham çıktı: [canli/canli_kabul_sonuc.md](canli/canli_kabul_sonuc.md)):

| Senaryo | Eşzamanlı istek | HTTP sonuçları | Hata % |
|---------|----------------:|----------------|-------:|
| Aynı hesaba 10 TL yatırma (4 tur × 50) | 200 | 200 × HTTP 200 | 0,00 |
| İki hesap arasında çift yönlü 10 TL transfer | 100 | 98 × HTTP 200, 2 × HTTP 500 | 2,00 |
| Eşzamanlı hesap açma | 100 | 100 × HTTP 201 | 0,00 |

| Tutarlılık (canlı) | Beklenen | Gerçekleşen | Sonuç |
|--------------------|---------:|------------:|-------|
| Yatırma hesabı (200 başarılı × 10) | 2.000,00 | 1.970,00 | ✘ 30 TL kayıp |
| Transfer çifti toplamı | 100.000,00 | 99.990,00 | ✘ 10 TL kayıp |
| Hesap numaraları | 100 benzersiz | 100 benzersiz | ✔ |

JMeter planı yerelde çalıştırıldı (aşağıda); canlı servisteki yük kanıtı yukarıdaki paralel istek testidir.

**Yerel doğrulama koşusu** (`localhost:8080`, H2, aynı plan, S1 ve S2 30'ar sn). Planın doğruluğunu ve
H-15'in yerelde de üretilebildiğini gösterir; tam çıktı:
[notlar/jmeter-yerel-ozet.md](notlar/jmeter-yerel-ozet.md).

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| S1 – Para yatırma | 50 | 2,0 | 2 | 211,1 | 0,00 |
| S1 – Bakiye sorgulama | 50 | 2,0 | 2 | 211,2 | 0,00 |
| S2 – Transfer A→B | 20 | 2,4 | 4 | 86,0 | 16,94 (436 × HTTP 500) |
| S2 – Transfer B→A | 20 | 2,4 | 4 | 85,8 | 15,61 (400 × HTTP 500) |

| Tutarlılık (yerel) | Beklenen | Gerçekleşen | Sonuç |
|--------------------|---------:|------------:|-------|
| S1: Y bakiyesi (1.000 + 6.323 başarılı × 10) | 64.230,00 | 20.050,00 | ✘ 44.180 TL kayıp |
| S2: A + B | 20.000,00 | 20.020,00 | ✘ 20 TL fazladan oluştu |

**Yorum:**

- **Darboğaz:** Yerelde yanıt süreleri çok düşük (ort. 2 ms, 90p ≤ 4 ms) ve S1'de hata yok. Yani
  **performans darboğazı yok**. Ancak bu hız, doğruluk pahasına geliyor.
  Canlı serviste de zaman aşımı, 502/504 veya "kapasite dolu" yanıtı görülmedi; sorun hız değil doğruluk.
- **Eşzamanlılık hataya yol açtı mı? Evet (H-15):**
  - S1'de 6.323 yatırmanın hepsi `200` döndü, ama bakiyeye yalnızca ~1.900 tanesi yansıdı.
    Yatırılan paranın ~%70'i kayboldu (kayıp güncelleme). `Account`'ta `@Version` yok ve bakiye
    oku-değiştir-yaz ile güncelleniyor.
  - S2'de iki hesabın toplamı 20.000'den 20.020'ye çıktı, yani para "yoktan var oldu". Ayrıca
    isteklerin ~%16'sı veritabanı kilitlenmesi (deadlock, `CannotAcquireLockException`) nedeniyle
    `500` döndü. G-5 (atomiklik) ve G-4 ihlal ediliyor.
- **Canlıda da aynı hata üretildi:** 200 yatırmanın hepsi `200` döndü ama bakiye 2.000 yerine 1.970 oldu;
  çift yönlü transferlerde 2 istek `500` döndü ve iki hesabın toplamı 10 TL azaldı.
- Aynı hata JUnit'te de deterministik olarak üretildi (`EsZamanlilikTest`, CON-01/02: örn. 3.000
  beklenirken 1.260). Ama bu hata **yalnızca eşzamanlı yük altında** görünür; tek iş parçacıklı hiçbir
  test bunu yakalayamaz.


---

## 8. CI/CD Pipeline
(GitHub Actions ekran görüntüsü)

[![BIL002 CI Pipeline](https://github.com/talhacuce87/bil002-bankaccount/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/talhacuce87/bil002-bankaccount/actions/workflows/ci.yml)

Pipeline (`.github/workflows/ci.yml`, adımları değiştirilmedi) `main`/`develop` dallarına her push'ta
çalışır:

1. Checkout, JDK 17 (Temurin) kurulumu, Maven önbelleği.
2. **Checkstyle kontrolü** (`mvn checkstyle:check`, 0 ihlal) ve derleme.
3. **Testleri çalıştır:** `-DexcludedGroups=hata`, 163 test. Geçmek zorunda.
4. **Bulunan hata testlerini çalıştır (@hata):** `-Dgroups=hata`, 57 test. Kırmızı olması bekleniyor
   ve `continue-on-error` ile çalışıyor. Ardından gelen özet adımı, yakalanan hata sayısını Summary
   sayfasına yazar.
5. JaCoCo raporu (iki grup birlikte); JaCoCo, Surefire ve Checkstyle raporları artifact olarak yüklenir.

Çalışma boyunca her push'ta pipeline yeşil kaldı (`gh run list`). README'ye durum rozeti eklendi.

![GitHub Actions çalışması](img/ci.png)

Örnek çalışma: [#8, 50160138671](https://github.com/talhacuce87/bil002-bankaccount/actions/runs/50160138671).
Durum **Success**. `@hata` adımının `exit code 1` ek açıklaması beklenen davranıştır
(`continue-on-error`). Özet adımının log çıktısı:

```text
@hata testleri: toplam=57, kirmizi=57
```

Tüm çalışmaların listesi (13 çalışma, hepsi yeşil):

![GitHub Actions çalışma listesi](img/ci-calismalar.png)

---

## 9. Bulunan Hatalar

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------------------|---------------|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | EP, BVA, API, BDD, statik inceleme | Yüksek |
| H-02 | 0 TL para yatırma kabul ediliyor (ve SUCCESS kaydı yazılıyor) | BVA, EP, API, BDD | Orta |
| H-03 | Aylık faiz kuruşa yuvarlanmıyor; bakiyenin kuruşları atılıp tam sayı bölmesiyle aşağı kesiliyor | BVA (örnek tablo), beyaz kutu, BDD, **statik analiz (SpotBugs)** | Kritik |
| H-04 | FROZEN/CLOSED hesaptan para çekilebiliyor (CLOSED'da 409 yerine 422) | EP, beyaz kutu, API, BDD | Yüksek |
| H-05 | PREMIUM günlük çekim limiti tam 20.000 TL'de reddediliyor (kapsayıcı değil) | BVA, beyaz kutu, BDD | Orta |
| H-06 | Bakiyenin tamamı çekilemiyor | BVA, beyaz kutu, BDD | Orta |
| H-07 | Bakiyesi olan (ACTIVE/FROZEN) hesap kapatılabiliyor | Durum geçişi, API, BDD | Kritik |
| H-08 | FROZEN hesap tekrar dondurulabiliyor (409 yerine 200) | Durum geçişi, API, BDD | Orta |
| H-09 | Aynı hesaba transfer kabul ediliyor | Karar tablosu, beyaz kutu, API, BDD | Yüksek |
| H-10 | Hedef hesap FROZEN/CLOSED iken transfer yapılabiliyor | Karar tablosu, API, BDD, **statik analiz (PMD)** | Yüksek |
| H-11 | Reddedilen yatırma/çekme denemeleri için FAILED işlem kaydı oluşturulmuyor | EP (işlem kaydı tablosu), BDD | Düşük |
| H-12 | Günlük çekim limiti önceki günlerin çekimlerini de sayıyor (gün filtresi yok) | **Yalnızca beyaz kutu** (geçmiş tarihli veri) | Yüksek |
| H-13 | Olmayan hesap sorgusu 404 yerine 200 (boş gövde) dönüyor | **Yalnızca API/HTTP katmanı** (MockMvc, Postman, canlı) | Orta |
| H-14 | Hesap numarası çakışması kontrol edilmiyor; iki hesap aynı numarayı alabiliyor | **Yalnızca beyaz kutu** (rastgele üreteç kontrolü) | Yüksek |
| H-15 | Eşzamanlı işlemlerde kayıp güncelleme: bakiyeler tutarsız, transfer toplamı değişiyor, kilitlenmede 500 | **Yalnızca eşzamanlılık/performans** (JUnit çoklu iş parçacığı, JMeter) | Kritik |

> Her hata için: ilgili gereksinim kodu (örn. R-3.4), hatayı yakalayan test metodu ve
> beklenen / gerçekleşen davranışı belirtin.

Her hatayı yakalayan testlerin hepsi `@Tag("hata")` / `@hata` ile etiketlidir. Her testin içinde
`// R-x.y: <kural>. Rapor: H-xx` açıklaması vardır.

### H-01: Negatif başlangıç bakiyesiyle hesap açılabiliyor
- **İhlal edilen gereksinim:** R-1.4 (negatif `initialBalance` reddedilir), §7 (400)
- **Yeniden üretme:** `POST /api/accounts` `{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-100}`
- **Beklenen:** 400 Bad Request, hesap açılmaz. **Gerçekleşen:** 201 Created, bakiye −100,00. Sınırda
  −0,01 de kabul ediliyor.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli` (EP-10)
  - `AccountServiceBlackBoxTest.createAccount_baslangicBakiyesiSinir` (BVA-18)
  - `AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli` (API-04)
  - `hesap_acma.feature` → "Geçersiz bilgilerle hesap açılamaz" / Negatif başlangıç bakiyesi örnekleri
- **Teknik / Etki:** EP, BVA / **Yüksek**. Yasak bir işleme izin veriliyor ve borçlu hesap açılıyor.

### H-02: 0 TL para yatırma kabul ediliyor
- **İhlal edilen gereksinim:** R-2.2 (`amount <= 0`, 0 dahil, reddedilir), §7
- **Yeniden üretme:** Aktif hesap aç → `POST /api/accounts/{no}/deposit` `{"amount":0}`
- **Beklenen:** 400. **Gerçekleşen:** 200, geçmişe 0 TL'lik DEPOSIT/SUCCESS kaydı yazılıyor. Negatif
  tutar doğru biçimde reddediliyor; hata yalnızca sınırda (`amount < 0` koşulu).
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli` (EP-12)
  - `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri` (BVA-01)
  - `AccountControllerIntegrationTest.deposit_sifirTutar_400Donmeli` (API-11)
  - `para_yatirma.feature` → "Sıfır TL yatırma reddedilir"
- **Teknik / Etki:** BVA / **Orta**. Sınır değerde yanlış davranış.

### H-03: Aylık faiz yanlış hesaplanıyor (kuruşlar kayboluyor)
- **İhlal edilen gereksinim:** R-8.2, R-8.3 (faiz `bakiye × oran / 12`, kuruşa yarım yukarı yuvarlanır),
  §5.8 örnek tablosu
- **Yeniden üretme:** 1.000 TL STANDARD hesap aç → `POST /api/accounts/{no}/interest`
- **Beklenen:** Faiz 2,50, bakiye 1.002,50. **Gerçekleşen:** 1.002,00.
  - PREMIUM 1.000 → 1.004,00 (beklenen 1.004,17)
  - PREMIUM 2.500,50 → 2.510,50 (beklenen 2.510,92)
  - PREMIUM 1.000,99 → 1.004,99 (beklenen 1.005,16)
  - Neden: `getBalance().longValue() * rate / 100 / 12` önce bakiyenin kuruşlarını atıyor, sonra tam
    sayı bölmesi yapıyor. 12.000 gibi tam bölünen bakiyelerde sonuç doğru olduğu için hata gizleniyor.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.faiz_standart1000` (BVA-19)
  - `AccountServiceBlackBoxTest.faiz_premium1000_yarimYukariYuvarlama` (BVA-20)
  - `AccountServiceBlackBoxTest.faiz_premium2500_50` (BVA-22)
  - `AccountServiceWhiteBoxTest.calculateInterest_standartHesap_dogruFaiz` (WB-27)
  - `AccountServiceWhiteBoxTest.calculateInterest_premiumHesap_dogruFaiz` (WB-28)
  - `faiz.feature` → "Kuruşlu faiz örnekleri"
  - Postman 17, canlı K-25/K-26
- **Teknik / Etki:** BVA, beyaz kutu, statik analiz (SpotBugs `ICAST_IDIV_CAST_TO_DOUBLE`) /
  **Kritik**. Müşteri her ay eksik faiz alıyor (yanlış bakiye).

### H-04: Dondurulmuş veya kapalı hesaptan para çekilebiliyor
- **İhlal edilen gereksinim:** R-3.3, §4.3, §7 (409)
- **Yeniden üretme:** 1.000 TL hesap aç → `POST /freeze` → `POST /withdraw` `{"amount":100}`
- **Beklenen:** 409, bakiye 1.000. **Gerçekleşen:** 200, bakiye 900.
  - CLOSED (bakiye 0) hesapta 409 yerine 422 "Yetersiz bakiye" dönüyor, yani durum hiç kontrol
    edilmiyor.
  - Neden: `withdraw` içinde `requireActive` çağrısı yok.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli` (EP-19)
  - `AccountServiceBlackBoxTest.withdraw_kapaliHesap_reddedilmeli` (EP-20)
  - `AccountServiceWhiteBoxTest.withdraw_durumKontroluEksik` (WB-17)
  - `AccountControllerIntegrationTest.withdraw_dondurulmusHesap_409Donmeli` (API-14)
  - `para_cekme.feature` → "Dondurulmuş hesaptan para çekilemez"
- **Teknik / Etki:** EP, beyaz kutu / **Yüksek**. Dondurulmuş hesaptan para çıkışı, yani yasaklı işlem.

### H-05: PREMIUM günlük çekim limiti tam sınırda reddediliyor
- **İhlal edilen gereksinim:** Bölüm 3 (limitler kapsayıcıdır; PREMIUM günde toplam tam 20.000,00 TL),
  R-3.5
- **Yeniden üretme:** PREMIUM 30.000 TL hesap → 15.000 çek → 5.000 çek
- **Beklenen:** İkinci çekim kabul edilir (toplam = 20.000). **Gerçekleşen:** 422 "Günlük çekim limiti
  aşıldı".
  - Neden: PREMIUM dalında `>=`, STANDARD dalında doğru biçimde `>` kullanılmış. STANDARD 5.000 sınırı
    doğru çalışıyor.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimitTamSinir_kabul` (BVA-13)
  - `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_premium` (WB-14)
  - `para_cekme.feature` → "PREMIUM günlük limitin tam sınırı"
  - canlı K-15
- **Teknik / Etki:** BVA / **Orta**. Sınır değerde yanlış davranış.

### H-06: Bakiyenin tamamı çekilemiyor
- **İhlal edilen gereksinim:** R-3.4 (`amount <= bakiye`; bakiyenin tamamı çekilebilir)
- **Yeniden üretme:** 500 TL hesap → `POST /withdraw` `{"amount":500}`
- **Beklenen:** 200, bakiye 0. **Gerçekleşen:** 422 "Yetersiz bakiye".
  - Neden: `amount >= balance`.
  - Transferde aynı sınır doğru çalışıyor (BVA-15).
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli` (BVA-07)
  - `AccountServiceWhiteBoxTest.withdraw_tamBakiyeKosulu` (WB-16)
  - `para_cekme.feature` → "Bakiyenin tamamı çekilebilir"
  - canlı K-12
- **Teknik / Etki:** BVA / **Orta**

### H-07: Bakiyesi olan hesap kapatılabiliyor
- **İhlal edilen gereksinim:** R-7.2 (bakiye tam olarak 0 olmalı), §4.2, §7 (409)
- **Yeniden üretme:** 250 TL hesap aç → `POST /close`
- **Beklenen:** 409, hesap ACTIVE kalır. **Gerçekleşen:** 200, hesap CLOSED.
  - 250 TL CLOSED hesapta kilitli kalıyor: CLOSED son durum olduğu için para çekilemez ve transfer
    edilemez.
  - FROZEN bakiyeli hesapta da aynı sonuç.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.hesap_bakiyeliAktifHesapKapatilamaz` (ST-04)
  - `AccountServiceBlackBoxTest.hesap_bakiyeliDondurulmusHesapKapatilamaz` (ST-08)
  - `AccountControllerIntegrationTest.close_bakiyeliHesap_409Donmeli` (API-18)
  - `hesap_durumu.feature` → "Uygulamanın tabloya uymadığı geçişler" (ilk iki satır)
- **Teknik / Etki:** Durum geçişi / **Kritik**. Müşterinin parası kayboluyor.

### H-08: Dondurulmuş hesap tekrar dondurulabiliyor
- **İhlal edilen gereksinim:** R-5.1 (zaten FROZEN hesap için reddedilir), §4.2, §7 (409)
- **Yeniden üretme:** Hesap aç → `POST /freeze` → `POST /freeze`
- **Beklenen:** İkinci istek 409. **Gerçekleşen:** 200.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.hesap_dondurulmusTekrarDondurulamaz` (ST-05)
  - `AccountControllerIntegrationTest.freeze_zatenDondurulmus_409Donmeli` (API-17)
  - `hesap_durumu.feature` → uymayan geçişler (3. satır)
  - Postman 41, canlı K-18
- **Teknik / Etki:** Durum geçişi / **Orta**. Geçersiz geçiş için yanlış hata kodu.

### H-09: Aynı hesaba transfer kabul ediliyor
- **İhlal edilen gereksinim:** R-4.4, §7 (400)
- **Yeniden üretme:** `POST /api/transactions/transfer` `{"fromAccount":"X","toAccount":"X","amount":100}`
- **Beklenen:** 400. **Gerçekleşen:** 200, ve aynı hesaba iki adet TRANSFER/SUCCESS kaydı yazılıyor
  (sahte işlem geçmişi).
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli` (DT-07)
  - `AccountServiceWhiteBoxTest.transfer_hedefVeAyniHesapKontroluEksik` (WB-21)
  - `TransactionControllerIntegrationTest.transfer_ayniHesap_400Donmeli` (API-35)
  - `transfer.feature` → "Bir hesaptan aynı hesaba transfer yapılamaz"
- **Teknik / Etki:** Karar tablosu / **Yüksek**

### H-10: Dondurulmuş veya kapalı hesaba transfer yapılabiliyor
- **İhlal edilen gereksinim:** R-4.3 (her iki hesap ACTIVE olmalı), §7 (409)
- **Yeniden üretme:** A (1.000 TL) ve B hesaplarını aç → B'yi dondur → A→B 100 TL transfer
- **Beklenen:** 409, iki bakiye değişmez. **Gerçekleşen:** 200, A 900, B +100.
  - CLOSED hedefte de transfer başarılı oluyor ve para kapalı hesapta kilitleniyor.
  - Neden: `validateTransferParties(source, target)` içinde `target` hiç kullanılmıyor.
- **Yakalayan test:**
  - `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli` (DT-04)
  - `AccountServiceBlackBoxTest.transfer_hedefKapali_reddedilmeli` (DT-05)
  - `AccountServiceWhiteBoxTest.transfer_hedefVeAyniHesapKontroluEksik` (WB-21)
  - `TransactionControllerIntegrationTest.transfer_hedefDondurulmus_409Donmeli` (API-36)
  - `transfer.feature` → "Dondurulmuş hesaba transfer yapılamaz"
- **Teknik / Etki:** Karar tablosu, statik analiz (PMD `UnusedFormalParameter`) / **Yüksek**

### H-11: Reddedilen denemeler için FAILED işlem kaydı oluşturulmuyor
- **İhlal edilen gereksinim:** R-2.7, R-3.8, §6 tablosu, R-9.2 (geçmiş SUCCESS ve FAILED'i birlikte döner)
- **Yeniden üretme:** STANDARD hesaba 10.000,01 TL yatır (422) → `GET /transactions`
- **Beklenen:** DEPOSIT/FAILED kaydı, `balanceAfter` = değişmemiş bakiye. **Gerçekleşen:** Kayıt yok.
  Negatif tutar, FROZEN hesap, yetersiz bakiye ve günlük limit retlerinde de durum aynı:
  `TransactionService.record` her zaman SUCCESS yazıyor ve FAILED yazan bir yol yok.
- **Yakalayan test:**
  - `IslemKaydiBlackBoxTest`: `reddedilenYatirma_failedKaydi` (TR-04),
    `reddedilenYatirmaNegatifTutar_failedKaydi` (TR-05), `reddedilenYatirmaDondurulmus_failedKaydi`
    (TR-06), `reddedilenCekme_failedKaydi` (TR-07), `reddedilenCekmeLimit_failedKaydi` (TR-08),
    `gecmis_azalanSiraVeTumKayitlar` (TR-12)
  - `para_yatirma.feature` → "Reddedilen yatırma denemesi işlem geçmişine FAILED olarak yazılır"
  - canlı K-11
- **Teknik / Etki:** EP (işlem kaydı tablosu) / **Düşük**. Kayıt/denetim izi eksik.

### H-12: Günlük çekim limiti önceki günlerin çekimlerini de sayıyor
- **İhlal edilen gereksinim:** Bölüm 3 (yalnızca **o gün** yapılmış başarılı çekimler toplanır; limit her
  gün sıfırlanır), G-6, R-3.5
- **Yeniden üretme:** STANDARD hesapta dün 5.000 TL'lik WITHDRAWAL/SUCCESS kaydı var → bugün 100 TL çek
- **Beklenen:** Kabul (bugünkü toplam 100). **Gerçekleşen:** 422 "Günlük çekim limiti aşıldı".
  - `getDailyWithdrawalTotal` dün çekilmiş 4.500 TL'yi bugünkü toplama katıyor.
  - Neden: Repository sorgusunda tarih koşulu yok.
  - Sonuç: Limiti bir kez dolduran hesap **bir daha hiç para çekemez**.
- **Yakalayan test:**
  - `TransactionServiceWhiteBoxTest.gunlukToplam_oncekiGunlerDahilEdilmemeli` (TWB-03)
  - `TransactionServiceWhiteBoxTest.withdraw_dunkuCekimlerBugunuEtkilememeli` (TWB-04)
  - Her iki testte de geçmiş tarihli kayıt doğrudan repository'ye yazılıyor.
- **Teknik / Etki:** Beyaz kutu / **Yüksek**. İş kuralı yanlış uygulanıyor ve müşteri parasına erişemiyor.
  API üzerinden geçmiş tarihli işlem oluşturulamadığı için bu hatayı kara kutu teknikleri ve canlı
  servis (aynı gün içinde) yakalayamaz.

### H-13: Olmayan hesap sorgusu 404 yerine 200 dönüyor
- **İhlal edilen gereksinim:** R-10.2 (hesap mevcut değilse 404 Not Found), §7
- **Yeniden üretme:** `GET /api/accounts/0000000000`
- **Beklenen:** 404 + §7 hata gövdesi. **Gerçekleşen:** 200 OK, boş gövde.
  - Neden: `AccountController.getAccount` → `.orElse(ResponseEntity.ok(null))`.
  - Servis katmanı (`getAccount`) doğru biçimde `AccountNotFoundException` fırlattığı için servis
    testleri bu hatayı göremez.
- **Yakalayan test:**
  - `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli` (API-08)
  - Postman 08, canlı K-06
- **Teknik / Etki:** API (HTTP katmanı) / **Orta**. Yanlış hata kodu.

### H-14: Hesap numarası benzersizliği garanti edilmiyor
- **İhlal edilen gereksinim:** R-1.5 (hiçbir koşulda iki hesap aynı numarayı almamalıdır)
- **Yeniden üretme:** Rastgele üreteç art arda aynı sayıyı (örn. 1987654321) üretir → iki hesap aç
- **Beklenen:** İkinci hesaba farklı bir numara verilir veya yeniden deneme yapılır.
  **Gerçekleşen:** İki hesap da `1987654321` numarasını alıyor.
  - Üretim sırasında çakışma kontrolü yok; `accountNumber` sütununda `unique` kısıtı da yok.
  - Sonrasında bu numarayla yapılan `findByAccountNumber` sorguları belirsizleşir (iki kayıt).
- **Yakalayan test:** `AccountServiceWhiteBoxTest.createAccount_hesapNumarasiCakismasi_benzersizOlmali`
  (WB-05: `random` alanı test süresince sabit dönen bir üreteçle değiştirilerek)
- **Teknik / Etki:** Beyaz kutu / **Yüksek**
  - Olasılık düşüktür, ama sonuç iki müşterinin parasının karışması/erişilememesidir.
  - Kara kutuda (EP-22, API-24, canlı K-28) yüzlerce hesapta çakışma görülmedi: 9·10⁹'luk uzayda
    olasılık ihmal edilebilir. Hata yalnızca rastgeleliği kontrol ederek kanıtlanabildi.

### H-15: Eşzamanlı işlemlerde kayıp güncelleme ve tutarsız bakiye
- **İhlal edilen gereksinim:** G-4, G-5 (atomiklik), R-2.5 (`yeni bakiye = eski bakiye + amount`),
  R-4.6, §7 (500 yalnızca beklenmeyen hata)
- **Yeniden üretme:**
  - Tek hesaba 16 iş parçacığıyla toplam 200 × 10 TL eşzamanlı yatırma; veya
  - JMeter S1 (50 kullanıcı) / S2 (aynı iki hesap arasında 20 kullanıcıyla çift yönlü transfer).
- **Beklenen:** Bakiye = 1.000 + başarılı × 10 = 3.000; A + B toplamı sabit.
- **Gerçekleşen:**
  - JUnit: 200 yatırmanın tamamı başarılı, bakiye 1.260 (1.740 TL kayıp); transfer sonrası toplam
    10.045 (10.000 olmalı).
  - JMeter (yerel): S1'de 44.180 TL kayıp; S2'de toplam 20.020 ve isteklerin ~%16'sında
    kilitlenme kaynaklı 500.
  - Neden: Bakiye oku-değiştir-yaz ile güncelleniyor; `Account`'ta `@Version` veya satır kilidi yok.
  - **Canlı servis:** 200 eşzamanlı 10 TL yatırmanın hepsi başarılı, ama bakiye 2.000 yerine
    1.970 (CL-20). 100 eşzamanlı transferden sonra iki hesabın toplamı 100.000 yerine 99.990; 2 istek 500
    döndü (CL-21).
- **Yakalayan test:**
  - `EsZamanlilikTest.eszamanliYatirma_bakiyeTutarli` (CON-01)
  - `EsZamanlilikTest.eszamanliTransfer_toplamSabit` (CON-02)
  - JMeter planı + `tutarlilik_kontrol.py`
- **Teknik / Etki:** Performans / eşzamanlılık testi / **Kritik**. Para kaybı ve yoktan para oluşması.

---

## 10. Sonuç ve Değerlendirme

**Hangi teknik hangi tür hatayı buldu?**

| Teknik | Bulduğu hatalar | Hata türü |
|--------|-----------------|-----------|
| Denklik sınıfı (EP) | H-01, H-02, H-04, H-11 | Geçersiz girdi/durumun kabul edilmesi, eksik kayıt |
| Sınır değer (BVA) | H-01, H-02, H-03, H-05, H-06 | `<` / `<=` karışıklığı, yuvarlama |
| Karar tablosu | H-09, H-10 | Koşul kombinasyonlarında eksik kontrol |
| Durum geçişi | H-07, H-08 | Geçersiz geçişe izin verilmesi |
| Beyaz kutu | H-03, H-04, H-05, H-06, H-09, H-10, **H-12**, **H-14** | Eksik koşul, zamana ve rastgeleliğe bağlı hatalar |
| Statik analiz | H-03 (SpotBugs), H-10 (PMD) ve elle incelemeyle hepsinin kök nedeni | Kod kokusu → davranış hatası |
| BDD | H-01 … H-11 (işlev bazında) | İş dilinde okunabilir kanıt |
| API / entegrasyon | **H-13** ve servis hatalarının HTTP karşılığı | Yanlış HTTP kodu |
| Performans / eşzamanlılık | **H-15** | Yarış durumu, atomiklik |

**Yalnızca belirli bir teknikle bulunabilen hatalar:**

- **H-12** yalnızca beyaz kutuyla bulundu: zamanı kontrol etmek, test verisini geçmiş tarihle
  yazmayı gerektirdi.
- **H-14** yalnızca beyaz kutuyla bulundu: rastgele üretecin kontrol altına alınması gerekti.
- **H-13** yalnızca HTTP katmanında görünür; servis katmanı doğru çalışıyor.
- **H-15** yalnızca eşzamanlı yük altında görünür (JUnit çoklu iş parçacığı + JMeter, canlı servis).
  Tek iş parçacıklı 200'den fazla testin hiçbiri bu hatayı görmedi.

**Gözlemler:**

- Kara kutu teknikleri hataların çoğunu (11/15) kaynak koda bakmadan buldu. Özellikle gereksinimdeki
  örnek tablolar (faiz) ve "kapsayıcı limit" ifadeleri doğrudan BVA testlerine dönüştü.
- %100 dal kapsamı tek başına yeterli değil. H-05, H-06 ve H-03 dalları kapsanmış olmasına rağmen ancak
  doğru sınır değerleriyle kırmızıya döndü.
- Her reddedilen işlemden sonra bakiye ve durumu da kontrol etmek (G-4), "işlem reddedildi ama yan
  etkisi oldu mu?" sorusunu sistematik hale getirdi.

**Projeye yeniden başlasam neyi farklı yapardım?**

- Eşzamanlılık ve zaman gibi **çapraz kesen** kuralları (G-4/G-5/G-6) en başta test planına alır,
  yük testini sona bırakmazdım.
- Statik analiz araçlarını (PMD/SpotBugs) CI'a **rapor üreten** ek bir adım olarak eklerdim.
- BDD senaryolarını kara kutu testleriyle aynı anda yazar, aynı test verisini paylaştırırdım.
- Canlı servis testlerini daha erken ve birden çok kez koşar, yerel ile canlı sonuçlarını sürekli
  karşılaştırırdım.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

> Ayrıntılı gereksinimler: [ODEV_KISIM2_SELENIUM_CUCUMBER.md](ODEV_KISIM2_SELENIUM_CUCUMBER.md)

**Repo:** https://github.com/talhacuce87/bil002-selenium-cucumber
**Yığın:** Java 17, Maven, Selenium WebDriver 4.55, Cucumber-JVM 7.34 (JUnit 5 Platform), Chrome (headless)

### K2.1 Seçilen Uygulama
- **Site / uygulama:** [Sauce Demo (Swag Labs)](https://www.saucedemo.com). Sauce Labs'in UI otomasyonu
  için yayımladığı demo e-ticaret sitesi.
- **Neden seçildi:**
  - Herkese açık ve kararlı; elemanlarında `data-test` nitelikleri var, bu da kırılmayan locator
    yazmayı kolaylaştırıyor.
  - CAPTCHA, 2FA ya da gerçek ödeme yok. Yalnızca sitenin verdiği demo kullanıcıları
    (`standard_user`, `locked_out_user`) kullanılıyor.
  - Giriş → liste → detay → sepet → 3 adımlı ödeme zinciri, birbirine bağlı sayfalarda uçtan uca
    senaryo yazmaya uygun.
- **Test edilen akışlar (7 sayfa, 4 işlev):**
  1. Giriş ve oturum (giriş sayfası, yan menüden çıkış, oturumsuz erişim engeli)
  2. Ürün listesi ve detay (4 sıralama seçeneği, detay sayfasında ad ve fiyat tutarlılığı)
  3. Sepet (listeden ve detaydan ekleme, çıkarma, rozet sayısı, sayfalar arasında korunma)
  4. Ödeme (teslimat bilgileri formu, sipariş özeti tutarları, sipariş onayı, vazgeçme)

### K2.2 Senaryo Tablosu

Senaryo sayıları `Examples` satırları dahil, yani çalışan senaryo sayısıdır.

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|:--------------:|:---------------:|:-----------------:|---------------|
| `giris.feature` | 8 | 2 / 6 | ✔ (5 örnek) | Geçerli giriş (6 ürün listelenir); kilitli kullanıcı, yanlış şifre, bilinmeyen kullanıcı, boş ad, boş şifre (outline); oturumsuz `/inventory.html` erişimi; çıkıştan sonra erişimin engellenmesi |
| `urunler.feature` | 5 | 5 / 0 | ✔ (4 örnek) | Ad A→Z, Z→A, fiyat artan/azalan sıralamada listenin tamamının sırası ve ilk ürün (outline); detay sayfasında ad ve fiyatın listedekiyle aynı olması, listeye dönüş |
| `sepet.feature` | 4 | 4 / 0 | — | İki ürün ekleme → rozet 2, sepet içeriği (DataTable); sepet sayfasında çıkarma → rozet 1; listeden geri alma → rozet kaybolur, düğme "Add to cart"; detaydan ekleme → sepette ve listede korunur |
| `odeme.feature` | 5 | 2 / 3 | ✔ (3 örnek) | Sipariş tamamlama: ara toplam = fiyatlar toplamı, genel toplam = ara toplam + vergi, onay mesajı, sepet boşalır; ad/soyad/posta kodu eksikken hata ve sayfada kalma (outline); özetten vazgeçince sepet korunur |
| **Toplam** | **22** | **13 / 9** | **3 outline** | 4 feature, 148 adım |

Örnek senaryo:

```gherkin
Scenario: Geçerli teslimat bilgileriyle sipariş tamamlanır
  When teslimat bilgileri ad "Ayşe", soyad "Yılmaz", posta kodu "54050" olarak girilir
  Then sipariş özetinde 2 ürün listelenmeli
  And ara toplam ürün fiyatlarının toplamına eşit olmalı
  And genel toplam ara toplam ile verginin toplamına eşit olmalı
  When sipariş tamamlanır
  Then "Thank you for your order!" onay mesajı görünmeli
  And sepet rozeti görünmemeli
```

### K2.3 Page Object Model Yapısı

Adım tanımlarında (`stepdefs/`) hiç locator ya da `driver.findElement` çağrısı yok; adımlar yalnızca
page metotlarını çağırır. Senaryo içi durum (sürücü ve listede okunan fiyat gibi notlar) PicoContainer
ile enjekte edilen `TestBaglami` nesnesinde tutulur.

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| `BasePage` | Tüm sayfaların tabanı: `WebDriverWait` ve ortak bekleme/tıklama/yazma yardımcıları, tutar ayrıştırma |
| `StorePage` | Oturum sonrası tüm sayfalardaki üst çubuk: sayfa başlığı, sepet simgesi/rozeti, yan menüden çıkış |
| `LoginPage` | Giriş sayfası: kullanıcı adı, şifre, giriş düğmesi, hata kutusu; oturumsuz doğrudan adres açma |
| `InventoryPage` | Ürün listesi: ürün adları/fiyatları, sıralama kutusu, karttan sepete ekle/çıkar, detaya geçiş |
| `ProductDetailPage` | Ürün detayı: ad, fiyat, sepete ekle düğmesi, "Back to products" |
| `CartPage` | Sepet: satırlar, satırdan çıkarma, alışverişe devam, ödemeye geçiş |
| `CheckoutInformationPage` | Ödeme 1. adım: ad/soyad/posta kodu formu, hata mesajı |
| `CheckoutOverviewPage` | Ödeme 2. adım: ürünler, ara toplam, vergi, genel toplam, tamamla/vazgeç |
| `CheckoutCompletePage` | Sipariş onayı: onay başlığı, ürünlere dönüş |

Destek sınıfları:

| Sınıf | Görevi |
|-------|--------|
| `SurucuFabrikasi` | Chrome, Edge ve Firefox sürücüsünü oluşturur; headless açılıp kapatılabilir |
| `Ayarlar` | `-Dbrowser`, `-Dheadless` ve `-DbaseUrl` değerlerini okur |
| `Kancalar` | `@After` kancası: senaryo başarısızsa ekran görüntüsü alır, ardından tarayıcıyı kapatır |
| `CucumberTestRunner` | `@Suite` + `@SelectClasspathResource("features")` ile feature'ları çalıştırır |

### K2.4 Bekleme (Wait) Stratejisi
(Nerede `WebDriverWait` / `ExpectedConditions` kullanıldı?)

Projede **hiç `Thread.sleep` ve örtük bekleme yoktur**. `BasePage`, 10 saniyelik tek bir
`WebDriverWait` oluşturur. Tüm etkileşimler bu beklemenin üzerinden geçer:

| Koşul (`ExpectedConditions`) | Nerede |
|------------------------------|--------|
| `visibilityOfElementLocated` / `visibilityOfAllElementsLocatedBy` | Her okuma (`metin()`, `urunAdlari()`) ve sayfa yüklendi kontrolü |
| `elementToBeClickable` | Her tıklama. Yan menü kayarak açıldığı için "Logout" bağlantısı tıklanabilir olana kadar beklenir. |
| `urlContains` | Sayfa geçişlerinde (`/inventory.html`, `/cart.html`, `/checkout-step-two.html` …) |
| `textToBePresentInElementLocated` | Sıralama seçildikten sonra etkin seçeneğin güncellenmesi |
| `invisibilityOfElementLocated` | Sepetten çıkarılan satırın kalkması, sepet rozetinin kaybolması |
| `stalenessOf` | Ürün listesinden detaya geçerken eski DOM'un gerçekten kaldırılması |
| Özel koşul: düğme metni "Remove" olana kadar görünür bekle | Sepete ekleme işleminin tamamlandığının işareti; rozet ancak bundan sonra okunur |

Her page sınıfının `yuklenmesiniBekle()` metodu, adresle birlikte **yalnızca o sayfada bulunan** bir
öğeyi bekler: liste için sıralama kutusu, detay için "Back to products", sepet için "Checkout".

### K2.5 Karşılaşılan Sorunlar ve Çözümler
(Kırılgan locator, dinamik içerik, zamanlama vb.)

| Sorun | Belirti | Çözüm |
|-------|---------|-------|
| **SPA'da adres içerikten önce değişiyor** | Detay senaryosu bir kez "expected Bolt T-Shirt but was Backpack" ile düştü. Ekran görüntüsünde doğru sayfa açıktı. `urlContains` hemen geçti, ama okuma, henüz kaldırılmamış listedeki ilk ürünün adını aldı. | Tıklanan başlık için `stalenessOf` beklendi. Her sayfanın yükleme kontrolü, o sayfaya özgü bir öğeyi bekleyecek şekilde değiştirildi. Sonraki tüm koşular kararlı geçti. |
| **Aynı `data-test` değerleri iki sayfada var** | `inventory-item-name` hem listede hem detayda kullanılıyor, bu da yanlış öğenin okunmasına açık. | Detay sayfasında sayfaya özgü `.inventory_details_name` ve `.inventory_details_price` seçildi. Listede ürün kartı, ad metnine göre XPath ile bulunup düğme kartın içinden arandı. Sıra numarası gibi kırılgan konumlar kullanılmadı. |
| **Chrome'un "şifreniz sızdırıldı" penceresi** | `secret_sauce` sızıntı listelerinde yer aldığı için yeni Chrome sürümleri girişten sonra tıklamaları engelleyen bir pencere açabiliyor. | `SurucuFabrikasi` içinde şifre yöneticisi ve sızıntı denetimi kapatıldı (`prefs`, `--disable-features=PasswordLeakDetection`), gizli pencere kullanıldı. |
| **Sepet rozeti boşken yok** | Sepet boşken rozet DOM'da hiç bulunmuyor; doğrudan okuma `NoSuchElementException` verir. | `sepetSayisi()` önce varlığını kontrol edip 0 döner. "Rozet görünmemeli" adımı ise `invisibilityOfElementLocated` ile bekler. |
| **Boş alan senaryoları** | Outline'daki boş hücre `""` olarak geliyor. | `yaz()` alanı temizler, boş metinde hiçbir şey yazmaz. Böylece "Username is required" gibi doğrulamalar gerçekten boş alanla sınanır. |
| **Türkçe karakterli konsol çıktısı** | Windows'ta Cucumber `pretty` çıktısı bozuk karakterlerle görünüyordu. | Surefire `argLine` ile JVM çıktı kodlaması UTF-8'e ayarlandı. |
| **Senaryoların birbirini etkilemesi** | Sepet durumu tarayıcı belleğinde (localStorage) tutuluyor. | Her senaryo yeni bir tarayıcı oturumu (gizli pencere) açar ve `@After`'da kapatır. Senaryolar sıradan bağımsızdır. |

Başarısız senaryo anında `@After` kancasının aldığı ekran görüntüsü (yukarıdaki ilk sorun):

![Başarısız senaryoda alınan ekran görüntüsü](img/kisim2-hata-aninda-ekran-goruntusu.png)

### K2.6 Çalıştırma Sonucu
(`mvn test` çıktısı veya Cucumber HTML raporu ekran görüntüsü)

```text
22 scenarios (22 passed)
148 steps (148 passed)
0m 41.856s
[INFO] Tests run: 22, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

- Tam çıktı: [mvn-test-cikti.txt](https://github.com/talhacuce87/bil002-selenium-cucumber/blob/main/docs/mvn-test-cikti.txt)
- HTML raporu: [rapor/cucumber.html](https://github.com/talhacuce87/bil002-selenium-cucumber/blob/main/docs/rapor/cucumber.html)
- Aynı testler GitHub Actions'ta (headless Chrome, Ubuntu) her push'ta çalışır; rapor artifact
  olarak yüklenir.

![Cucumber HTML raporu: 22/22 senaryo geçti](img/kisim2-cucumber-rapor.png)
