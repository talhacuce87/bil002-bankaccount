package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: AccountService kaynak kodu incelenerek her if/else dalı ve bileşik koşulların
 * (|| / &&) her alt dalı hedeflenmiştir. Kapsama raporu: mvn test → target/site/jacoco/index.html
 *
 * <p>Her testin yorumunda hedeflenen kod satırı/koşul belirtilmiştir (WB-xx ID'leri rapor Bölüm 3 ile eşleşir).</p>
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double TOL = 0.001;

    @Autowired
    private AccountService accountService;

    private Account hesap(String tur, double bakiye) {
        return accountService.createAccount("Beyaz Kutu", tur, bakiye);
    }

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    // ========================= createAccount =========================

    @Test
    @DisplayName("WB-01 createAccount: ownerName == null dalı (|| ilk koşul true)")
    void createAccount_adNullDali() {
        // if (ownerName == null || ownerName.isBlank()) → ilk koşul
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, "STANDARD", 1.0));
    }

    @Test
    @DisplayName("WB-02 createAccount: ownerName.isBlank() dalı (|| ikinci koşul true)")
    void createAccount_adBoslukDali() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(" \t ", "PREMIUM", 1.0));
    }

    @Test
    @DisplayName("WB-03 createAccount: tür kontrolü — STANDARD (kısa devre), PREMIUM, geçersiz")
    void createAccount_turKontrolununTumDallari() {
        // if (!STANDARD.equals(t) && !PREMIUM.equals(t)): STANDARD → ilk koşul false;
        // PREMIUM → ilk true, ikinci false; "VIP" → ikisi de true → istisna
        assertEquals("STANDARD", hesap("STANDARD", 0.0).getAccountType());
        assertEquals("PREMIUM", hesap("PREMIUM", 0.0).getAccountType());
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "VIP", 0.0));
    }

    @Test
    @DisplayName("WB-04 createAccount: initialBalance null / dolu üçlü (ternary) dalları; ad kırpılır")
    void createAccount_baslangicBakiyesiTernary() {
        Account bos = accountService.createAccount("  Ali  ", "STANDARD", null);
        Account dolu = accountService.createAccount("Veli", "STANDARD", 42.5);
        assertEquals(0.0, bos.getBalance(), TOL);
        assertEquals("Ali", bos.getOwnerName());
        assertEquals(42.5, dolu.getBalance(), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-05 generateAccountNumber: rastgele üreteç aynı sayıyı verirse benzersizlik korunmalı")
    void createAccount_hesapNumarasiCakismasi_benzersizOlmali() throws Exception {
        // R-1.5: Hiçbir koşulda iki hesap aynı numarayı almamalıdır. Rapor: H-14
        // generateAccountNumber() yalnızca Random kullanıyor; var olan numara kontrolü yok, accountNumber
        // sütununda unique kısıtı da yok. Üreteç sabit değer döndürecek şekilde değiştirilerek çakışma zorlanır.
        AccountService hedef = AopTestUtils.getTargetObject(accountService);
        Random orijinal = (Random) ReflectionTestUtils.getField(hedef, "random");
        Random sabit = new Random() {
            private static final long serialVersionUID = 1L;
            private int cagri;

            @Override
            public long nextLong(long bound) {
                // İlk iki çağrı aynı sayıyı döndürür (çakışma), sonrakiler orijinal üretece devredilir.
                return cagri++ < 2 ? 987_654_321L : orijinal.nextLong(bound);
            }
        };
        ReflectionTestUtils.setField(hedef, "random", sabit);
        try {
            String birinci;
            String ikinci;
            try {
                birinci = hesap("STANDARD", 0.0).getAccountNumber();
                ikinci = hesap("STANDARD", 0.0).getAccountNumber();
            } catch (RuntimeException e) {
                throw new AssertionError("Çakışan numara üretildiğinde hesap açılışı başarısız oldu: " + e, e);
            }
            assertNotEquals(birinci, ikinci, "İki farklı hesap aynı hesap numarasını aldı: " + birinci);
        } finally {
            ReflectionTestUtils.setField(hedef, "random", orijinal);
        }
    }

    // ========================= deposit =========================

    @Test
    @DisplayName("WB-06 deposit: amount == null dalı → 400")
    void deposit_tutarNullDali() {
        Account h = hesap("STANDARD", 10.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), null));
    }

    @Test
    @DisplayName("WB-07 deposit: amount < 0 dalı → 400")
    void deposit_negatifTutarDali() {
        Account h = hesap("STANDARD", 10.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), -1.0));
    }

    @Test
    @DisplayName("WB-08 deposit: requireActive false dalı → 409")
    void deposit_aktifDegilDali() {
        Account h = hesap("STANDARD", 10.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(h.getAccountNumber(), 1.0));
    }

    @Test
    @DisplayName("WB-09 deposit: checkDepositLimit — PREMIUM ve STANDARD limit dalları (aşım → 422)")
    void deposit_limitDallari() {
        Account p = hesap("PREMIUM", 0.0);
        Account s = hesap("STANDARD", 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(p.getAccountNumber(), 60000.0));
        assertThrows(LimitExceededException.class, () -> accountService.deposit(s.getAccountNumber(), 10500.0));
        accountService.deposit(p.getAccountNumber(), 40000.0);
        accountService.deposit(s.getAccountNumber(), 9000.0);
        assertEquals(40000.0, bakiye(p), TOL);
        assertEquals(9000.0, bakiye(s), TOL);
    }

    @Test
    @DisplayName("WB-10 deposit: olmayan hesap → getAccount orElseThrow dalı (404)")
    void deposit_olmayanHesapDali() {
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit("1000000001", 1.0));
    }

    // ========================= withdraw =========================

    @Test
    @DisplayName("WB-11 withdraw: amount == null ve amount <= 0 dalları → 400")
    void withdraw_tutarKontrolDallari() {
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), 0.0));
    }

    @Test
    @DisplayName("WB-12 withdraw: ensureSufficientBalance true dalı → 422")
    void withdraw_yetersizBakiyeDali() {
        Account h = hesap("STANDARD", 100.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(h.getAccountNumber(), 150.0));
        assertEquals(100.0, bakiye(h), TOL);
    }

    @Test
    @DisplayName("WB-13 withdraw: günlük limit — STANDARD dalı (sınırda kabul, aşımda 422)")
    void withdraw_gunlukLimitKontrol_standart() {
        // else if (total > STANDARD_DAILY_WITHDRAWAL_LIMIT): 5.000 → false (kabul), +0,01 → true (422)
        Account h = hesap("STANDARD", 9000.0);
        accountService.withdraw(h.getAccountNumber(), 5000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 0.01));
        assertEquals(4000.0, bakiye(h), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-14 withdraw: günlük limit — PREMIUM dalı `total >= 20000` sınırda yanlış")
    void withdraw_gunlukLimitKontrol_premium() {
        // Bölüm 3: PREMIUM günlük toplam tam 20.000,00 TL çekilebilir. Rapor: H-05
        // Kod: if (total >= PREMIUM_DAILY_WITHDRAWAL_LIMIT) → tam 20.000'de istisna (STANDARD dalı `>` kullanıyor).
        Account h = hesap("PREMIUM", 25000.0);
        accountService.withdraw(h.getAccountNumber(), 20000.0);
        assertEquals(5000.0, bakiye(h), TOL);
    }

    @Test
    @DisplayName("WB-15 withdraw: günlük limit — PREMIUM dalı limit altı (kabul) ve üstü (422)")
    void withdraw_gunlukLimitPremiumDallari() {
        Account h = hesap("PREMIUM", 30000.0);
        accountService.withdraw(h.getAccountNumber(), 19000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 2000.0));
        assertEquals(11000.0, bakiye(h), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-16 withdraw: ensureSufficientBalance `amount >= balance` — tam bakiye reddediliyor")
    void withdraw_tamBakiyeKosulu() {
        // R-3.4: bakiyenin tamamı çekilebilir. Rapor: H-06 (kod `>=` kullanıyor, `>` olmalı)
        Account h = hesap("STANDARD", 100.0);
        accountService.withdraw(h.getAccountNumber(), 100.0);
        assertEquals(0.0, bakiye(h), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-17 withdraw: requireActive çağrısı yok — FROZEN hesaptan çekim yapılabiliyor")
    void withdraw_durumKontroluEksik() {
        // R-3.3: FROZEN hesaptan çekim reddedilir. Rapor: H-04 (deposit requireActive çağırıyor, withdraw çağırmıyor)
        Account h = hesap("STANDARD", 100.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(h.getAccountNumber(), 10.0));
        assertEquals(100.0, bakiye(h), TOL);
    }

    // ========================= transfer =========================

    @Test
    @DisplayName("WB-18 transfer: amount == null ve amount <= 0 dalları → 400")
    void transfer_tutarKontrolDallari() {
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), -1.0));
    }

    @Test
    @DisplayName("WB-19 transfer: validateTransferParties — kaynak ACTIVE değil dalı → 409")
    void transfer_kaynakAktifDegilDali() {
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("STANDARD", 100.0);
        accountService.freezeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 10.0));
    }

    @Test
    @DisplayName("WB-20 transfer: bakiye < amount dalı → 422; aksi halde iki hesap güncellenir")
    void transfer_bakiyeKontrolDallari() {
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("PREMIUM", 0.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 100.01));
        accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 60.0);
        assertEquals(40.0, bakiye(a), TOL);
        assertEquals(60.0, bakiye(b), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-21 transfer: validateTransferParties hedef durumunu ve aynı hesabı kontrol etmiyor")
    void transfer_hedefVeAyniHesapKontroluEksik() {
        // R-4.3 / R-4.4: hedef ACTIVE olmalı, aynı hesaba transfer reddedilir. Rapor: H-09, H-10
        Account a = hesap("STANDARD", 100.0);
        Account kapali = hesap("STANDARD", 0.0);
        accountService.closeAccount(kapali.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), kapali.getAccountNumber(), 10.0));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), a.getAccountNumber(), 10.0));
    }

    // ========================= freeze / unfreeze / close =========================

    @Test
    @DisplayName("WB-22 freezeAccount: CLOSED dalı → 409; ACTIVE dalı → FROZEN")
    void freeze_dallar() {
        Account kapali = hesap("STANDARD", 0.0);
        accountService.closeAccount(kapali.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(kapali.getAccountNumber()));
        Account aktif = hesap("STANDARD", 5.0);
        assertEquals(AccountStatus.FROZEN, accountService.freezeAccount(aktif.getAccountNumber()).getStatus());
    }

    @Test
    @DisplayName("WB-23 unfreezeAccount: FROZEN değil dalı → 409; FROZEN dalı → ACTIVE")
    void unfreeze_dallar() {
        Account h = hesap("STANDARD", 5.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(h.getAccountNumber()));
        accountService.freezeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, accountService.unfreezeAccount(h.getAccountNumber()).getStatus());
    }

    @Test
    @DisplayName("WB-24 closeAccount: CLOSED dalı → 409; ACTIVE ve bakiye 0 → CLOSED")
    void close_dallar() {
        Account h = hesap("STANDARD", 0.0);
        assertEquals(AccountStatus.CLOSED, accountService.closeAccount(h.getAccountNumber()).getStatus());
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
    }

    // ========================= calculateInterest =========================

    @Test
    @DisplayName("WB-25 calculateInterest: requireActive false dalı → 409")
    void faiz_aktifDegilDali() {
        Account h = hesap("PREMIUM", 1000.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(h.getAccountNumber()));
    }

    @Test
    @DisplayName("WB-26 calculateInterest: PREMIUM / STANDARD oran dalları (tam bölünen bakiyelerle)")
    void faiz_oranDallari() {
        // annualRate = PREMIUM ? 5 : 3 — tam sayı sonuç veren bakiyeler seçildi (2.400×5/1200 = 10, 1.200×3/1200 = 3)
        Account p = hesap("PREMIUM", 2400.0);
        Account s = hesap("STANDARD", 1200.0);
        accountService.calculateInterest(p.getAccountNumber());
        accountService.calculateInterest(s.getAccountNumber());
        assertEquals(2410.0, bakiye(p), TOL);
        assertEquals(1203.0, bakiye(s), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-27 calculateInterest: STANDARD 1.000 → 2,50 (long aritmetiği kesiyor)")
    void calculateInterest_standartHesap_dogruFaiz() {
        // R-8.3: kuruşa yarım yukarı yuvarlama. Rapor: H-03
        // Kod: balance.longValue() * annualRate / 100 / 12 → tamsayı bölmesi, kuruşlar kaybolur.
        Account h = hesap("STANDARD", 1000.0);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(1002.50, bakiye(h), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-28 calculateInterest: PREMIUM 1.000,99 → 4,17 (bakiyenin kuruşları da yok sayılıyor)")
    void calculateInterest_premiumHesap_dogruFaiz() {
        // R-8.3. Rapor: H-03. 1000,99 × 0,05 / 12 = 4,1708 → 4,17; kod 1000×5/100/12 = 4 veriyor.
        Account h = hesap("PREMIUM", 1000.99);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(1005.16, bakiye(h), TOL);
    }

    // ========================= sorgular =========================

    @Test
    @DisplayName("WB-29 findAccount / getAllAccounts / getTransactionHistory dalları")
    void sorgu_dallari() {
        Account h = hesap("STANDARD", 1.0);
        assertTrue(accountService.findAccount(h.getAccountNumber()).isPresent());
        assertTrue(accountService.findAccount("1000000002").isEmpty());
        assertTrue(accountService.getAllAccounts().stream()
                .anyMatch(a -> a.getAccountNumber().equals(h.getAccountNumber())));
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory("1000000002"));
        assertTrue(accountService.getTransactionHistory(h.getAccountNumber()).isEmpty());
    }
}
