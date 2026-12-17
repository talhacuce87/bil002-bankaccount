package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu — işlem (Transaction) kaydı kuralları: Gereksinimler §6, R-1.7, R-2.6/2.7, R-3.7/3.8,
 * R-4.7, R-8.5 ve işlem geçmişi R-9.x. Yalnızca gereksinimlere bakılarak yazılmıştır.
 * Test ID'leri: TR-xx (rapor Bölüm 2.1 "işlem kaydı" denklik sınıfları).
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class IslemKaydiBlackBoxTest {

    private static final double TOL = 0.001;

    @Autowired
    private AccountService accountService;

    private Account hesapAc(String tur, double bakiye) {
        return accountService.createAccount("İşlem Kaydı", tur, bakiye);
    }

    private List<Transaction> gecmis(Account hesap) {
        return accountService.getTransactionHistory(hesap.getAccountNumber());
    }

    @Test
    @DisplayName("TR-01 Hesap açılışında işlem kaydı oluşmaz; geçmiş boş liste döner")
    void hesapAcilisi_islemKaydiOlusmaz() {
        // R-1.7, R-9.4, §6 satır 1
        Account hesap = hesapAc("STANDARD", 1000.0);
        assertTrue(gecmis(hesap).isEmpty(), "Hesap açılışında işlem kaydı oluşmamalı");
    }

    @Test
    @DisplayName("TR-02 Başarılı yatırma → DEPOSIT / SUCCESS, amount ve balanceAfter = yeni bakiye")
    void basariliYatirma_successKaydi() {
        // R-2.6, §6 satır 2
        Account hesap = hesapAc("STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        List<Transaction> liste = gecmis(hesap);
        assertEquals(1, liste.size());
        Transaction t = liste.get(0);
        assertEquals(TransactionType.DEPOSIT, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(500.0, t.getAmount(), TOL);
        assertEquals(1500.0, t.getBalanceAfter(), TOL);
    }

    @Test
    @DisplayName("TR-03 Başarılı çekme → WITHDRAWAL / SUCCESS, balanceAfter = yeni bakiye")
    void basariliCekme_successKaydi() {
        // R-3.7, §6 satır 3
        Account hesap = hesapAc("STANDARD", 1000.0);
        accountService.withdraw(hesap.getAccountNumber(), 200.0);
        Transaction t = gecmis(hesap).get(0);
        assertEquals(TransactionType.WITHDRAWAL, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(200.0, t.getAmount(), TOL);
        assertEquals(800.0, t.getBalanceAfter(), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("TR-04 Reddedilen yatırma (limit aşımı) → DEPOSIT / FAILED, balanceAfter değişmemiş bakiye")
    void reddedilenYatirma_failedKaydi() {
        // R-2.7 / §6: reddedilen yatırma denemesinde DEPOSIT/FAILED kaydı oluşur. Rapor: H-11
        // R-2.7, §6 satır 6
        Account hesap = hesapAc("STANDARD", 300.0);
        assertThrows(RuntimeException.class, () -> accountService.deposit(hesap.getAccountNumber(), 20000.0));
        List<Transaction> liste = gecmis(hesap);
        assertEquals(1, liste.size(), "Reddedilen yatırma denemesi için FAILED kaydı oluşmalı");
        Transaction t = liste.get(0);
        assertEquals(TransactionType.DEPOSIT, t.getType());
        assertEquals(TransactionStatus.FAILED, t.getStatus());
        assertEquals(300.0, t.getBalanceAfter(), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("TR-05 Reddedilen yatırma (negatif tutar) → DEPOSIT / FAILED kaydı oluşur")
    void reddedilenYatirmaNegatifTutar_failedKaydi() {
        // R-2.7 / §6: reddedilen yatırma denemesinde DEPOSIT/FAILED kaydı oluşur. Rapor: H-11
        // R-2.7, §6 dipnot 1: geçersiz tutar nedeniyle reddedilen denemeler de FAILED kaydı üretir.
        Account hesap = hesapAc("STANDARD", 300.0);
        assertThrows(RuntimeException.class, () -> accountService.deposit(hesap.getAccountNumber(), -5.0));
        List<Transaction> liste = gecmis(hesap);
        assertEquals(1, liste.size(), "Geçersiz tutarlı yatırma denemesi için FAILED kaydı oluşmalı");
        assertEquals(TransactionStatus.FAILED, liste.get(0).getStatus());
        assertEquals(300.0, liste.get(0).getBalanceAfter(), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("TR-06 Reddedilen yatırma (FROZEN hesap) → DEPOSIT / FAILED kaydı oluşur")
    void reddedilenYatirmaDondurulmus_failedKaydi() {
        // R-2.7 / §6: reddedilen yatırma denemesinde DEPOSIT/FAILED kaydı oluşur. Rapor: H-11
        // R-2.7, §6 dipnot 1: hesap durumu nedeniyle reddedilen deneme.
        Account hesap = hesapAc("STANDARD", 300.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(RuntimeException.class, () -> accountService.deposit(hesap.getAccountNumber(), 50.0));
        List<Transaction> liste = gecmis(hesap);
        assertEquals(1, liste.size(), "FROZEN hesaba yatırma denemesi için FAILED kaydı oluşmalı");
        assertEquals(TransactionType.DEPOSIT, liste.get(0).getType());
        assertEquals(TransactionStatus.FAILED, liste.get(0).getStatus());
    }

    @Tag("hata")
    @Test
    @DisplayName("TR-07 Reddedilen çekme (yetersiz bakiye) → WITHDRAWAL / FAILED, balanceAfter değişmemiş")
    void reddedilenCekme_failedKaydi() {
        // R-3.8 / §6: reddedilen çekme denemesinde WITHDRAWAL/FAILED kaydı oluşur. Rapor: H-11
        // R-3.8, §6 satır 7
        Account hesap = hesapAc("STANDARD", 100.0);
        assertThrows(RuntimeException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 500.0));
        List<Transaction> liste = gecmis(hesap);
        assertEquals(1, liste.size(), "Reddedilen çekme denemesi için FAILED kaydı oluşmalı");
        Transaction t = liste.get(0);
        assertEquals(TransactionType.WITHDRAWAL, t.getType());
        assertEquals(TransactionStatus.FAILED, t.getStatus());
        assertEquals(100.0, t.getBalanceAfter(), TOL);
    }

    @Tag("hata")
    @Test
    @DisplayName("TR-08 Reddedilen çekme (günlük limit) → WITHDRAWAL / FAILED kaydı oluşur")
    void reddedilenCekmeLimit_failedKaydi() {
        // R-3.8 / §6: reddedilen çekme denemesinde WITHDRAWAL/FAILED kaydı oluşur. Rapor: H-11
        // R-3.8, §6 dipnot 1
        Account hesap = hesapAc("STANDARD", 9000.0);
        assertThrows(RuntimeException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 6000.0));
        List<Transaction> liste = gecmis(hesap);
        assertEquals(1, liste.size());
        assertEquals(TransactionStatus.FAILED, liste.get(0).getStatus());
        assertEquals(9000.0, liste.get(0).getBalanceAfter(), TOL);
    }

    @Test
    @DisplayName("TR-09 Başarılı transfer → her iki hesapta TRANSFER / SUCCESS, ilgili yeni bakiye")
    void basariliTransfer_ikiKayit() {
        // R-4.7, §6 satır 4
        Account kaynak = hesapAc("STANDARD", 1000.0);
        Account hedef = hesapAc("STANDARD", 100.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 250.0);

        List<Transaction> k = gecmis(kaynak);
        List<Transaction> h = gecmis(hedef);
        assertEquals(1, k.size(), "Kaynak hesap için bir TRANSFER kaydı oluşmalı");
        assertEquals(1, h.size(), "Hedef hesap için bir TRANSFER kaydı oluşmalı");
        assertEquals(TransactionType.TRANSFER, k.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, k.get(0).getStatus());
        assertEquals(750.0, k.get(0).getBalanceAfter(), TOL);
        assertEquals(TransactionType.TRANSFER, h.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, h.get(0).getStatus());
        assertEquals(350.0, h.get(0).getBalanceAfter(), TOL);
    }

    @Test
    @DisplayName("TR-10 Faiz → INTEREST / SUCCESS, amount = faiz tutarı (STANDARD 12.000 → 30,00)")
    void faiz_interestKaydi() {
        // R-8.5, §6 satır 5 (tam sayılı örnek seçildi; yuvarlama ayrıca BVA-19..23'te)
        Account hesap = hesapAc("STANDARD", 12000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        Transaction t = gecmis(hesap).get(0);
        assertEquals(TransactionType.INTEREST, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(30.0, t.getAmount(), TOL);
        assertEquals(12030.0, t.getBalanceAfter(), TOL);
    }

    @Test
    @DisplayName("TR-11 Dondurma / çözme / kapatma işlem kaydı oluşturmaz")
    void durumDegisiklikleri_kayitOlusturmaz() {
        // §6 son satır
        Account hesap = hesapAc("STANDARD", 0.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        accountService.unfreezeAccount(hesap.getAccountNumber());
        accountService.closeAccount(hesap.getAccountNumber());
        assertTrue(gecmis(hesap).isEmpty());
    }

    @Tag("hata")
    @Test
    @DisplayName("TR-12 İşlem geçmişi en yeniden eskiye sıralı; SUCCESS ve FAILED birlikte döner")
    void gecmis_azalanSiraVeTumKayitlar() {
        // R-9.2: SUCCESS ve FAILED tüm işlemler döndürülür. Rapor: H-11
        // R-9.2, R-9.3
        Account hesap = hesapAc("STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 100.0);
        accountService.withdraw(hesap.getAccountNumber(), 50.0);
        assertThrows(RuntimeException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 99999.0));
        accountService.deposit(hesap.getAccountNumber(), 10.0);

        List<Transaction> liste = gecmis(hesap);
        assertEquals(4, liste.size(), "SUCCESS ve FAILED tüm kayıtlar dönmeli");
        assertEquals(10.0, liste.get(0).getAmount(), TOL);
        assertEquals(TransactionStatus.FAILED, liste.get(1).getStatus());
        assertEquals(50.0, liste.get(2).getAmount(), TOL);
        assertEquals(100.0, liste.get(3).getAmount(), TOL);
        for (int i = 1; i < liste.size(); i++) {
            assertTrue(!liste.get(i - 1).getTimestamp().isBefore(liste.get(i).getTimestamp()),
                    "Geçmiş tarihe göre azalan sırada olmalı");
        }
    }
}
