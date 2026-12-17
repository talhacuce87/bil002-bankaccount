package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmıştır.
 * Kaynak kodu okumadan, girdi/çıktı davranışı test edilir.
 *
 * <p>Test ID'leri (EP-xx, BVA-xx, DT-xx, ST-xx) DisplayName ile verilir ve rapordaki tablolarla
 * birebir eşleşir. "Reddedilir" ifadesi (Gereksinimler §5) için hem istisnanın türü
 * (§7: 400 → IllegalArgumentException, 404 → AccountNotFoundException,
 * 409 → InvalidAccountStateException, 422 → InsufficientBalanceException / LimitExceededException)
 * hem de bakiyenin/durumun değişmediği (G-4) doğrulanır.</p>
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    private static final double TOL = 0.001;

    @Autowired
    private AccountService accountService;

    // ------------------------------------------------------------------ yardımcılar

    private Account hesapAc(String tur, double bakiye) {
        return accountService.createAccount("Kara Kutu", tur, bakiye);
    }

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    private AccountStatus durum(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getStatus();
    }

    /** §7: 422 — yetersiz bakiye veya limit aşımı. İki istisna türünden biri kabul edilir. */
    static void assert422(Executable islem) {
        try {
            islem.execute();
        } catch (InsufficientBalanceException | LimitExceededException beklenen) {
            return;
        } catch (Throwable baska) {
            fail("422'ye karşılık gelen istisna bekleniyordu, gelen: " + baska);
        }
        fail("İşlemin 422 (yetersiz bakiye / limit) ile reddedilmesi bekleniyordu ama başarılı oldu");
    }

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    @DisplayName("EP-01 Hesap açma: geçerli ad + STANDARD + pozitif bakiye → ACTIVE hesap")
    void createAccount_gecerliStandart_basarili() {
        // R-1.6: Hesap ACTIVE oluşturulur.
        Account hesap = accountService.createAccount("Ayşe Yılmaz", "STANDARD", 1000.0);
        assertNotNull(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertEquals("STANDARD", hesap.getAccountType());
        assertEquals(1000.0, hesap.getBalance(), TOL);
    }

    @Test
    @DisplayName("EP-02 Hesap açma: geçerli PREMIUM hesap")
    void createAccount_gecerliPremium_basarili() {
        Account hesap = accountService.createAccount("Mehmet Kaya", "PREMIUM", 0.0);
        assertEquals("PREMIUM", hesap.getAccountType());
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
    }

    @Test
    @DisplayName("EP-03 Hesap açma: ownerName null → reddedilir")
    void createAccount_adNull_reddedilmeli() {
        // R-1.1
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount(null, "STANDARD", 100.0));
    }

    @Test
    @DisplayName("EP-04 Hesap açma: ownerName boş string → reddedilir")
    void createAccount_adBos_reddedilmeli() {
        // R-1.1
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("", "STANDARD", 100.0));
    }

    @Test
    @DisplayName("EP-05 Hesap açma: ownerName yalnızca boşluk → reddedilir")
    void createAccount_adYalnizcaBosluk_reddedilmeli() {
        // R-1.1
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("   ", "STANDARD", 100.0));
    }

    @Test
    @DisplayName("EP-06 Hesap açma: accountType küçük harf 'standard' → reddedilir")
    void createAccount_turKucukHarf_reddedilmeli() {
        // R-1.2: büyük harf, birebir eşleşme.
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "standard", 100.0));
    }

    @Test
    @DisplayName("EP-07 Hesap açma: accountType tanımsız 'GOLD' → reddedilir")
    void createAccount_turGecersiz_reddedilmeli() {
        // R-1.2
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "GOLD", 100.0));
    }

    @Test
    @DisplayName("EP-08 Hesap açma: accountType null → reddedilir")
    void createAccount_turNull_reddedilmeli() {
        // R-1.2
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", null, 100.0));
    }

    @Test
    @DisplayName("EP-09 Hesap açma: initialBalance null → bakiye 0.0")
    void createAccount_baslangicBakiyesiNull_sifirKabulEdilir() {
        // R-1.3
        Account hesap = accountService.createAccount("Ali", "STANDARD", null);
        assertEquals(0.0, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-10 Hesap açma: initialBalance negatif → reddedilir")
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        // R-1.4: initialBalance negatif ise reddedilir. Rapor: H-01
        // R-1.4
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "STANDARD", -100.0));
    }

    @Test
    @DisplayName("EP-11 Para yatırma: geçerli tutar (ACTIVE, limit altı) → bakiye artar")
    void deposit_gecerliMiktar_basarili() {
        // R-2.5: yeni bakiye = eski bakiye + amount
        Account hesap = hesapAc("STANDARD", 1000.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 500.0);
        assertEquals(1500.0, guncel.getBalance(), TOL);
        assertEquals(1500.0, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-12 Para yatırma: amount = 0 → reddedilir, bakiye değişmez")
    void deposit_sifirMiktar_reddedilmeli() {
        // R-2.2: amount <= 0 (0 dahil) reddedilir. Rapor: H-02
        // R-2.2, G-4
        Account hesap = hesapAc("STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
        assertEquals(1000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("EP-13 Para yatırma: negatif tutar → reddedilir, bakiye değişmez")
    void deposit_negatifMiktar_reddedilmeli() {
        // R-2.2, G-4
        Account hesap = hesapAc("STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -250.0));
        assertEquals(1000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("EP-14 Para yatırma: FROZEN hesap → reddedilir (409), bakiye değişmez")
    void deposit_dondurulmusHesap_reddedilmeli() {
        // R-2.3, §4.3, G-4
        Account hesap = hesapAc("STANDARD", 300.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        assertEquals(300.0, bakiye(hesap), TOL);
        assertEquals(AccountStatus.FROZEN, durum(hesap));
    }

    @Test
    @DisplayName("EP-15 Para yatırma: CLOSED hesap → reddedilir (409), bakiye 0 kalır")
    void deposit_kapaliHesap_reddedilmeli() {
        // R-2.3, §4.3, G-4
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hesap), TOL);
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("EP-16 Para yatırma: mevcut olmayan hesap → hesap bulunamadı (404)")
    void deposit_olmayanHesap_bulunamadi() {
        // R-2.1
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit("1999999999", 100.0));
    }

    @Test
    @DisplayName("EP-17 Para çekme: geçerli tutar → bakiye azalır")
    void withdraw_gecerliMiktar_basarili() {
        // R-3.6
        Account hesap = hesapAc("STANDARD", 1000.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 200.0);
        assertEquals(800.0, guncel.getBalance(), TOL);
        assertEquals(800.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("EP-18 Para çekme: amount <= 0 (0 ve negatif) → reddedilir")
    void withdraw_sifirVeNegatif_reddedilmeli() {
        // R-3.2, G-4
        Account hesap = hesapAc("STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), -10.0));
        assertEquals(1000.0, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-19 Para çekme: FROZEN hesap → reddedilir (409)")
    void withdraw_dondurulmusHesap_reddedilmeli() {
        // R-3.3: FROZEN hesaptan çekim reddedilir (409). Rapor: H-04
        // R-3.3, §4.3
        Account hesap = hesapAc("STANDARD", 500.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
        assertEquals(500.0, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-20 Para çekme: CLOSED hesap → reddedilir (409)")
    void withdraw_kapaliHesap_reddedilmeli() {
        // R-3.3 / §7: CLOSED hesaptan çekim 409 ile reddedilir. Rapor: H-04
        // R-3.3, §4.3 (kapalı hesabın bakiyesi 0; durum kontrolü 409 vermeli)
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 10.0));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("EP-21 Para çekme / sorgulama / geçmiş: mevcut olmayan hesap → 404")
    void olmayanHesap_bulunamadi() {
        // R-3.1, R-9.1, R-10.2
        assertThrows(AccountNotFoundException.class, () -> accountService.withdraw("1999999998", 10.0));
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount("1999999998"));
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory("1999999998"));
    }

    @Test
    @DisplayName("EP-22 Hesap numarası: 10 hane, yalnızca rakam, ilk hane 0 değil, benzersiz")
    void createAccount_hesapNumarasiFormati() {
        // R-1.5 / §2.1: 10 haneli, yalnızca rakam, ilk hanesi 0 olmayan, benzersiz.
        Set<String> numaralar = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String no = hesapAc("STANDARD", 0.0).getAccountNumber();
            assertTrue(no.matches("[1-9][0-9]{9}"), "Hesap numarası biçimi hatalı: " + no);
            assertTrue(numaralar.add(no), "Aynı hesap numarası iki kez üretildi: " + no);
        }
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Tag("hata")
    @Test
    @DisplayName("BVA-01 Yatırma alt sınırı: 0 ve -0,01 → reddedilir")
    void deposit_sifirTL_sinirDegeri() {
        // R-2.2: amount <= 0 (0 dahil) reddedilir. Rapor: H-02
        // R-2.2: amount <= 0 reddedilir (sınır: 0, sınırın altı: -0,01)
        Account hesap = hesapAc("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -0.01));
        assertEquals(100.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-02 Yatırma alt sınırının üstü: 0,01 TL → kabul")
    void deposit_birKurus_minimumGecerli() {
        // G-1: en küçük birim 0,01 TL; R-2.2
        Account hesap = hesapAc("STANDARD", 100.0);
        accountService.deposit(hesap.getAccountNumber(), 0.01);
        assertEquals(100.01, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-03 STANDARD yatırma üst sınırı: 9.999,99 ve tam 10.000,00 TL → kabul")
    void deposit_standartMaksimum_10000TL() {
        // Bölüm 3: limitler kapsayıcıdır — tam 10.000,00 TL yatırılabilir. R-2.4
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.deposit(hesap.getAccountNumber(), 9999.99);
        accountService.deposit(hesap.getAccountNumber(), 10000.0);
        assertEquals(19999.99, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-04 STANDARD yatırma üst sınırının üstü: 10.000,01 TL → 422")
    void deposit_standartMaksimumuAsan_10001TL() {
        // Bölüm 3: 10.000,01 TL reddedilir. R-2.4, G-4
        Account hesap = hesapAc("STANDARD", 0.0);
        assert422(() -> accountService.deposit(hesap.getAccountNumber(), 10000.01));
        assertEquals(0.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-05 PREMIUM yatırma üst sınırı: tam 50.000,00 TL → kabul")
    void deposit_premiumMaksimum_50000TL() {
        // Bölüm 3: PREMIUM hesaba tek seferde tam 50.000,00 TL yatırılabilir.
        Account hesap = hesapAc("PREMIUM", 0.0);
        accountService.deposit(hesap.getAccountNumber(), 50000.0);
        assertEquals(50000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-06 PREMIUM yatırma üst sınırının üstü: 50.000,01 TL → 422")
    void deposit_premiumMaksimumuAsan_50000TL01() {
        // Bölüm 3: 50.000,01 TL reddedilir.
        Account hesap = hesapAc("PREMIUM", 0.0);
        assert422(() -> accountService.deposit(hesap.getAccountNumber(), 50000.01));
        assertEquals(0.0, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-07 Çekme: bakiyenin tamamı çekilebilir (sonuç bakiye 0)")
    void withdraw_tamBakiye_cekilebilmeli() {
        // R-3.4: bakiyenin tamamı çekilebilir. Rapor: H-06
        // R-3.4: Bakiyenin tamamı çekilebilir.
        Account hesap = hesapAc("STANDARD", 750.0);
        accountService.withdraw(hesap.getAccountNumber(), 750.0);
        assertEquals(0.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-08 Çekme: bakiye + 0,01 → 422, bakiye değişmez")
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // R-3.4, G-4
        Account hesap = hesapAc("STANDARD", 750.0);
        assert422(() -> accountService.withdraw(hesap.getAccountNumber(), 750.01));
        assertEquals(750.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-09 Çekme alt sınırı: 0,01 TL → kabul")
    void withdraw_birKurus_kabul() {
        // R-3.2
        Account hesap = hesapAc("STANDARD", 1.0);
        accountService.withdraw(hesap.getAccountNumber(), 0.01);
        assertEquals(0.99, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-10 STANDARD günlük çekim: 3.000 + 2.000 = tam 5.000 TL → kabul")
    void withdraw_standartGunlukLimitTamSinir_kabul() {
        // Bölüm 3: toplam tam 5.000,00 TL çekilebilir. R-3.5
        Account hesap = hesapAc("STANDARD", 9000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3000.0);
        accountService.withdraw(hesap.getAccountNumber(), 2000.0);
        assertEquals(4000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-11 STANDARD günlük çekim: 3.000 + 2.000,01 → 422")
    void withdraw_standartGunlukLimitAsimi_reddedilmeli() {
        // Bölüm 3: toplamı 5.000 TL'yi aşan çekim reddedilir. R-3.5, G-4
        Account hesap = hesapAc("STANDARD", 9000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3000.0);
        assert422(() -> accountService.withdraw(hesap.getAccountNumber(), 2000.01));
        assertEquals(6000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-12 STANDARD tek seferde 5.000,00 kabul; ayrı hesapta 5.000,01 → 422")
    void withdraw_standartTekSeferlikSinir() {
        // Bölüm 3, R-3.5
        Account a = hesapAc("STANDARD", 9000.0);
        accountService.withdraw(a.getAccountNumber(), 5000.0);
        assertEquals(4000.0, bakiye(a), TOL);

        Account b = hesapAc("STANDARD", 9000.0);
        assert422(() -> accountService.withdraw(b.getAccountNumber(), 5000.01));
        assertEquals(9000.0, bakiye(b), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-13 PREMIUM günlük çekim: 15.000 + 5.000 = tam 20.000 TL → kabul")
    void withdraw_premiumGunlukLimitTamSinir_kabul() {
        // Bölüm 3: PREMIUM günlük toplam tam 20.000,00 TL çekilebilir. Rapor: H-05
        // Bölüm 3: PREMIUM için toplam tam 20.000,00 TL çekilebilir.
        Account hesap = hesapAc("PREMIUM", 30000.0);
        accountService.withdraw(hesap.getAccountNumber(), 15000.0);
        accountService.withdraw(hesap.getAccountNumber(), 5000.0);
        assertEquals(10000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-14 PREMIUM günlük çekim: 15.000 + 5.000,01 → 422")
    void withdraw_premiumGunlukLimitAsimi_reddedilmeli() {
        // Bölüm 3, R-3.5, G-4
        Account hesap = hesapAc("PREMIUM", 30000.0);
        accountService.withdraw(hesap.getAccountNumber(), 15000.0);
        assert422(() -> accountService.withdraw(hesap.getAccountNumber(), 5000.01));
        assertEquals(15000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-15 Transfer: kaynak bakiyenin tamamı transfer edilebilir")
    void transfer_tamBakiye_kabul() {
        // R-4.5
        Account kaynak = hesapAc("STANDARD", 400.0);
        Account hedef = hesapAc("STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 400.0);
        assertEquals(0.0, bakiye(kaynak), TOL);
        assertEquals(400.0, bakiye(hedef), TOL);
    }

    @Test
    @DisplayName("BVA-16 Transfer: bakiye + 0,01 → 422, iki bakiye de değişmez")
    void transfer_bakiyedenFazla_reddedilmeli() {
        // R-4.5, G-4, G-5
        Account kaynak = hesapAc("STANDARD", 400.0);
        Account hedef = hesapAc("STANDARD", 50.0);
        assert422(() -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 400.01));
        assertEquals(400.0, bakiye(kaynak), TOL);
        assertEquals(50.0, bakiye(hedef), TOL);
    }

    @Test
    @DisplayName("BVA-17 Transfer tutarı: 0 → reddedilir, 0,01 → kabul")
    void transfer_sifirVeBirKurus() {
        // R-4.1
        Account kaynak = hesapAc("STANDARD", 10.0);
        Account hedef = hesapAc("STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.0));
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.01);
        assertEquals(9.99, bakiye(kaynak), TOL);
        assertEquals(0.01, bakiye(hedef), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-18 Başlangıç bakiyesi: 0 → kabul, -0,01 → reddedilir")
    void createAccount_baslangicBakiyesiSinir() {
        // R-1.4: initialBalance negatif ise reddedilir (-0,01). Rapor: H-01
        // R-1.4: 0 ve pozitif değerler kabul; negatif reddedilir.
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        assertEquals(0.0, bakiye(hesap), TOL);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "STANDARD", -0.01));
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-19 Faiz: STANDARD 1.000,00 → 2,50 faiz, yeni bakiye 1.002,50")
    void faiz_standart1000() {
        // R-8.3: aylık faiz kuruşa (2 ondalık, yarım yukarı) yuvarlanır. Rapor: H-03
        // R-8.2, R-8.3 tablo satırı 1
        Account hesap = hesapAc("STANDARD", 1000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1002.50, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-20 Faiz: PREMIUM 1.000,00 → 4,17 faiz (yarım yukarı), yeni bakiye 1.004,17")
    void faiz_premium1000_yarimYukariYuvarlama() {
        // R-8.3: aylık faiz kuruşa (2 ondalık, yarım yukarı) yuvarlanır. Rapor: H-03
        // R-8.3: kuruşa yuvarlanır (2 ondalık, yarım yukarı). 1000*0,05/12 = 4,1666.. → 4,17
        Account hesap = hesapAc("PREMIUM", 1000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1004.17, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-21 Faiz: STANDARD 12.000,00 → 30,00 faiz, yeni bakiye 12.030,00")
    void faiz_standart12000() {
        // R-8.2, R-8.3 tablo satırı 3
        Account hesap = hesapAc("STANDARD", 12000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(12030.0, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-22 Faiz: PREMIUM 2.500,50 → 10,42 faiz, yeni bakiye 2.510,92")
    void faiz_premium2500_50() {
        // R-8.3: aylık faiz kuruşa (2 ondalık, yarım yukarı) yuvarlanır. Rapor: H-03
        // R-8.3 tablo satırı 4: 2500,50*0,05/12 = 10,41875 → 10,42
        Account hesap = hesapAc("PREMIUM", 2500.50);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(2510.92, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("BVA-23 Faiz: STANDARD 0,00 → 0,00 faiz, bakiye 0,00")
    void faiz_sifirBakiye() {
        // R-8.3 tablo satırı 5
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(0.0, bakiye(hesap), TOL);
    }

    // ===================== DURUM GEÇİŞ TESTLERİ (Gereksinimler §4.2 — 11 satır) =====================

    @Test
    @DisplayName("ST-01 ACTIVE + freezeAccount → FROZEN (başarılı), bakiye korunur")
    void hesap_aktiftenDonduruldu() {
        // §4.2 satır 1, R-5.2
        Account hesap = hesapAc("STANDARD", 120.0);
        Account sonuc = accountService.freezeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, sonuc.getStatus());
        assertEquals(120.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("ST-02 ACTIVE + unfreezeAccount → reddedilir (409), ACTIVE kalır")
    void hesap_aktifHesapCozulemez() {
        // §4.2 satır 2, R-6.1
        Account hesap = hesapAc("STANDARD", 120.0);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, durum(hesap));
    }

    @Test
    @DisplayName("ST-03 ACTIVE + closeAccount [bakiye = 0] → CLOSED (başarılı)")
    void hesap_aktiftenKapali() {
        // §4.2 satır 3, R-7.3
        Account hesap = hesapAc("STANDARD", 0.0);
        Account sonuc = accountService.closeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, sonuc.getStatus());
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Tag("hata")
    @Test
    @DisplayName("ST-04 ACTIVE + closeAccount [bakiye ≠ 0] → reddedilir (409), ACTIVE kalır")
    void hesap_bakiyeliAktifHesapKapatilamaz() {
        // R-7.2: bakiyesi olan hesap kapatılamaz (§4.2 satır 4). Rapor: H-07
        // §4.2 satır 4, R-7.2
        Account hesap = hesapAc("STANDARD", 0.01);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, durum(hesap));
        assertEquals(0.01, bakiye(hesap), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("ST-05 FROZEN + freezeAccount → reddedilir (409, zaten dondurulmuş)")
    void hesap_dondurulmusTekrarDondurulamaz() {
        // R-5.1: zaten FROZEN olan hesap için dondurma reddedilir. Rapor: H-08
        // §4.2 satır 5, R-5.1
        Account hesap = hesapAc("STANDARD", 50.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, durum(hesap));
    }

    @Test
    @DisplayName("ST-06 FROZEN + unfreezeAccount → ACTIVE (başarılı), bakiye korunur")
    void hesap_donduruldutanAktife() {
        // §4.2 satır 6, R-6.2
        Account hesap = hesapAc("STANDARD", 50.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        Account sonuc = accountService.unfreezeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, sonuc.getStatus());
        assertEquals(50.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("ST-07 FROZEN + closeAccount [bakiye = 0] → CLOSED (başarılı)")
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // §4.2 satır 7, R-7.1
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        Account sonuc = accountService.closeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, sonuc.getStatus());
    }

    @Tag("hata")
    @Test
    @DisplayName("ST-08 FROZEN + closeAccount [bakiye ≠ 0] → reddedilir (409), FROZEN kalır")
    void hesap_bakiyeliDondurulmusHesapKapatilamaz() {
        // R-7.2: bakiyesi olan hesap kapatılamaz (§4.2 satır 8). Rapor: H-07
        // §4.2 satır 8, R-7.2
        Account hesap = hesapAc("STANDARD", 80.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, durum(hesap));
        assertEquals(80.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("ST-09 CLOSED + freezeAccount → reddedilir (409), CLOSED kalır")
    void hesap_kapaliHesapDondurulamaz() {
        // §4.2 satır 9, R-5.1
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("ST-10 CLOSED + unfreezeAccount → reddedilir (409, kapalı hesap tekrar açılamaz)")
    void hesap_kapaliHesapYenidenAcilamaz() {
        // §4.2 satır 10, R-6.1, R-7.4
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("ST-11 CLOSED + closeAccount → reddedilir (409, zaten kapalı)")
    void hesap_kapaliHesapTekrarKapatilamaz() {
        // §4.2 satır 11, R-7.1
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    // ---------- §4.3 Duruma göre izin verilen işlemler ----------

    @Test
    @DisplayName("ST-12 FROZEN hesaba faiz uygulanamaz (409), bakiye değişmez")
    void faiz_dondurulmusHesap_reddedilmeli() {
        // §4.3, R-8.1
        Account hesap = hesapAc("STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
        assertEquals(1000.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("ST-13 CLOSED hesaba faiz uygulanamaz (409)")
    void faiz_kapaliHesap_reddedilmeli() {
        // §4.3, R-8.1
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("ST-14 FROZEN ve CLOSED hesapta sorgulama ve işlem geçmişi serbest")
    void sorgulamaVeGecmis_tumDurumlardaSerbest() {
        // §4.3 satır 1, R-9.4
        Account dondurulmus = hesapAc("STANDARD", 10.0);
        accountService.freezeAccount(dondurulmus.getAccountNumber());
        Account kapali = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(kapali.getAccountNumber());

        assertEquals(AccountStatus.FROZEN, accountService.getAccount(dondurulmus.getAccountNumber()).getStatus());
        assertNotNull(accountService.getTransactionHistory(dondurulmus.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(kapali.getAccountNumber()).getStatus());
        assertNotNull(accountService.getTransactionHistory(kapali.getAccountNumber()));
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================
    // Koşullar: kaynak durumu (A/F/C) × hedef durumu (A/F/C) × aynı hesap mı × bakiye yeterli mi × tutar > 0

    @Test
    @DisplayName("DT-01 K1: kaynak A, hedef A, farklı hesap, bakiye yeterli → transfer başarılı")
    void transfer_ikisiDeAktif_basarili() {
        // R-4.6: kaynaktan düşülür, hedefe eklenir.
        Account kaynak = hesapAc("STANDARD", 1000.0);
        Account hedef = hesapAc("PREMIUM", 200.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 250.0);
        assertEquals(750.0, bakiye(kaynak), TOL);
        assertEquals(450.0, bakiye(hedef), TOL);
    }

    @Test
    @DisplayName("DT-02 K2: kaynak A, hedef A, bakiye yetersiz → 422, iki bakiye değişmez")
    void transfer_yetersizBakiye_reddedilmeli() {
        // R-4.5, G-4, G-5
        Account kaynak = hesapAc("STANDARD", 100.0);
        Account hedef = hesapAc("STANDARD", 100.0);
        assert422(() -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 500.0));
        assertEquals(100.0, bakiye(kaynak), TOL);
        assertEquals(100.0, bakiye(hedef), TOL);
    }

    @Test
    @DisplayName("DT-03 K3: kaynak FROZEN → 409, iki bakiye değişmez")
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // R-4.3, G-4
        Account kaynak = hesapAc("STANDARD", 1000.0);
        Account hedef = hesapAc("STANDARD", 0.0);
        accountService.freezeAccount(kaynak.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), TOL);
        assertEquals(0.0, bakiye(hedef), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("DT-04 K4: hedef FROZEN → 409, iki bakiye değişmez")
    void transfer_hedefDondurulmus_reddedilmeli() {
        // R-4.3: hedef hesap FROZEN ise transfer reddedilir. Rapor: H-10
        // R-4.3: Her iki hesap da ACTIVE olmalıdır. G-4, G-5
        Account kaynak = hesapAc("STANDARD", 1000.0);
        Account hedef = hesapAc("STANDARD", 300.0);
        accountService.freezeAccount(hedef.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), TOL);
        assertEquals(300.0, bakiye(hedef), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("DT-05 K5: hedef CLOSED → 409, iki bakiye değişmez")
    void transfer_hedefKapali_reddedilmeli() {
        // R-4.3: hedef hesap CLOSED ise transfer reddedilir. Rapor: H-10
        // R-4.3, G-4, G-5
        Account kaynak = hesapAc("STANDARD", 1000.0);
        Account hedef = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(hedef.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), TOL);
        assertEquals(0.0, bakiye(hedef), TOL);
    }

    @Test
    @DisplayName("DT-06 K6: kaynak CLOSED → reddedilir, hedef bakiyesi değişmez")
    void transfer_kaynakKapali_reddedilmeli() {
        // R-4.3 (kapalı hesabın bakiyesi 0 olduğundan 409 veya 422 ile reddedilmesi kuralı karşılar)
        Account kaynak = hesapAc("STANDARD", 0.0);
        Account hedef = hesapAc("STANDARD", 10.0);
        accountService.closeAccount(kaynak.getAccountNumber());
        assertThrows(RuntimeException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 5.0));
        assertEquals(10.0, bakiye(hedef), TOL);
        assertEquals(0.0, bakiye(kaynak), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("DT-07 K7: aynı hesaba transfer → 400, bakiye değişmez")
    void transfer_ayniHesap_reddedilmeli() {
        // R-4.4: aynı hesaba transfer reddedilir (400). Rapor: H-09
        // R-4.4, §7 (aynı hesaba transfer → 400)
        Account hesap = hesapAc("STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 100.0));
        assertEquals(500.0, bakiye(hesap), TOL);
    }

    @Test
    @DisplayName("DT-08 K8: tutar <= 0 (negatif) → 400, iki bakiye değişmez")
    void transfer_negatifTutar_reddedilmeli() {
        // R-4.1
        Account kaynak = hesapAc("STANDARD", 500.0);
        Account hedef = hesapAc("STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), -50.0));
        assertEquals(500.0, bakiye(kaynak), TOL);
        assertEquals(500.0, bakiye(hedef), TOL);
    }

    @Test
    @DisplayName("DT-09 K9: hedef hesap yok → 404, kaynak bakiyesi değişmez (atomiklik)")
    void transfer_hedefYok_bulunamadi() {
        // R-4.2, G-5
        Account kaynak = hesapAc("STANDARD", 500.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), "1999999997", 100.0));
        assertEquals(500.0, bakiye(kaynak), TOL);
    }

    @Test
    @DisplayName("DT-10 K10: kaynak hesap yok → 404, hedef bakiyesi değişmez")
    void transfer_kaynakYok_bulunamadi() {
        // R-4.2, G-5
        Account hedef = hesapAc("STANDARD", 500.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer("1999999996", hedef.getAccountNumber(), 100.0));
        assertEquals(500.0, bakiye(hedef), TOL);
    }

    // ===================== KARAR TABLOSU — Limit kuralları (hesap türü × tutar) =====================

    @Test
    @DisplayName("DT-11 Yatırma limiti: 20.000 TL → STANDARD 422, PREMIUM kabul")
    void limit_yatirma_hesapTuruneGore() {
        // Bölüm 3, R-2.4
        Account standart = hesapAc("STANDARD", 0.0);
        Account premium = hesapAc("PREMIUM", 0.0);
        assert422(() -> accountService.deposit(standart.getAccountNumber(), 20000.0));
        accountService.deposit(premium.getAccountNumber(), 20000.0);
        assertEquals(0.0, bakiye(standart), TOL);
        assertEquals(20000.0, bakiye(premium), TOL);
    }

    @Test
    @DisplayName("DT-12 Günlük çekim limiti: 6.000 TL → STANDARD 422, PREMIUM kabul")
    void limit_cekim_hesapTuruneGore() {
        // Bölüm 3, R-3.5
        Account standart = hesapAc("STANDARD", 10000.0);
        Account premium = hesapAc("PREMIUM", 10000.0);
        assert422(() -> accountService.withdraw(standart.getAccountNumber(), 6000.0));
        accountService.withdraw(premium.getAccountNumber(), 6000.0);
        assertEquals(10000.0, bakiye(standart), TOL);
        assertEquals(4000.0, bakiye(premium), TOL);
    }

    @Test
    @DisplayName("DT-13 Transferler günlük çekim limitine dahil edilmez")
    void limit_transferGunlukLimiteDahilDegil() {
        // R-4.8, Bölüm 3: transferler limite dahil edilmez.
        Account kaynak = hesapAc("STANDARD", 10000.0);
        Account hedef = hesapAc("STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 4000.0);
        accountService.withdraw(kaynak.getAccountNumber(), 5000.0);
        assertEquals(1000.0, bakiye(kaynak), TOL);
    }

    @Test
    @DisplayName("DT-14 Başarısız (FAILED) çekim denemeleri günlük limite dahil edilmez")
    void limit_basarisizDenemelerGunlukLimiteDahilDegil() {
        // Bölüm 3, §6 dipnot: FAILED kayıtlar günlük limit hesabına dahil edilmez.
        Account hesap = hesapAc("STANDARD", 100.0);
        assert422(() -> accountService.withdraw(hesap.getAccountNumber(), 4000.0));
        accountService.deposit(hesap.getAccountNumber(), 9900.0);
        accountService.withdraw(hesap.getAccountNumber(), 5000.0);
        assertEquals(5000.0, bakiye(hesap), TOL);
    }
}
