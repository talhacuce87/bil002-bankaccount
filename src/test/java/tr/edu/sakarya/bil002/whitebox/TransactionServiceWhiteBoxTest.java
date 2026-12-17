package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * Beyaz kutu: TransactionService ve zamana bağlı kural (günlük çekim limiti, G-6).
 *
 * <p>Testte bir gün beklenemeyeceği için başlangıç verisi kontrol edilir: Transaction.timestamp alanı
 * yalnızca null ise @PrePersist ile "şimdi" yapılır, bu yüzden repository'ye geçmiş tarihli kayıt
 * doğrudan kaydedilebilir (ör. dün 23:59:59 veya üç gün önce).</p>
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class TransactionServiceWhiteBoxTest {

    private static final double TOL = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private TransactionRepository transactionRepository;

    private Transaction kayit(String hesapNo, TransactionType tip, double tutar, TransactionStatus durum,
                              LocalDateTime zaman) {
        Transaction t = new Transaction(hesapNo, tip, tutar, 0.0, "test verisi", durum);
        t.setTimestamp(zaman);
        return transactionRepository.save(t);
    }

    @Test
    @DisplayName("TWB-01 record: kayıt hesabın güncel bakiyesini balanceAfter olarak ve SUCCESS durumuyla yazar")
    void record_bakiyeVeDurum() {
        Account h = accountService.createAccount("TWB", "STANDARD", 321.0);
        Transaction t = transactionService.record(h, TransactionType.DEPOSIT, 1.0, "açıklama");
        assertEquals(321.0, t.getBalanceAfter(), TOL);
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals("açıklama", t.getDescription());
    }

    @Test
    @DisplayName("TWB-02 getDailyWithdrawalTotal: yalnızca WITHDRAWAL + SUCCESS toplanır (FAILED, DEPOSIT, TRANSFER hariç)")
    void gunlukToplam_yalnizcaBasariliCekimler() {
        // Bölüm 3: transferler ve başarısız denemeler limite dahil edilmez.
        String no = accountService.createAccount("TWB", "STANDARD", 0.0).getAccountNumber();
        LocalDateTime simdi = LocalDateTime.now();
        kayit(no, TransactionType.WITHDRAWAL, 100.0, TransactionStatus.SUCCESS, simdi);
        kayit(no, TransactionType.WITHDRAWAL, 999.0, TransactionStatus.FAILED, simdi);
        kayit(no, TransactionType.DEPOSIT, 500.0, TransactionStatus.SUCCESS, simdi);
        kayit(no, TransactionType.TRANSFER, 700.0, TransactionStatus.SUCCESS, simdi);
        assertEquals(100.0, transactionService.getDailyWithdrawalTotal(no), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("TWB-03 getDailyWithdrawalTotal: önceki günlerin çekimleri bugünkü toplama dahil edilmemeli")
    void gunlukToplam_oncekiGunlerDahilEdilmemeli() {
        // Bölüm 3 + G-6: yalnızca o gün (00:00:00–23:59:59) yapılmış başarılı çekimler toplanır. Rapor: H-12
        // Kod: findByAccountNumberAndTypeAndStatus(...) — tarih filtresi yok, hesabın tüm geçmişi toplanıyor.
        String no = accountService.createAccount("TWB", "STANDARD", 0.0).getAccountNumber();
        kayit(no, TransactionType.WITHDRAWAL, 3000.0, TransactionStatus.SUCCESS, LocalDateTime.now().minusDays(3));
        kayit(no, TransactionType.WITHDRAWAL, 1500.0, TransactionStatus.SUCCESS,
                LocalDate.now().minusDays(1).atTime(23, 59, 59));
        assertEquals(0.0, transactionService.getDailyWithdrawalTotal(no), TOL);
    }

    @Test
    @Tag("hata")
    @DisplayName("TWB-04 withdraw: dün 5.000 TL çeken STANDARD hesap bugün yeniden çekim yapabilmeli")
    void withdraw_dunkuCekimlerBugunuEtkilememeli() {
        // Bölüm 3: "Önceki günlerin çekimleri ... limite dahil edilmez. Her gün limit sıfırlanır." Rapor: H-12
        Account h = accountService.createAccount("TWB", "STANDARD", 8000.0);
        kayit(h.getAccountNumber(), TransactionType.WITHDRAWAL, 5000.0, TransactionStatus.SUCCESS,
                LocalDate.now().minusDays(1).atTime(12, 0));
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 1000.0),
                "Dünkü çekimler bugünkü günlük limite sayılmamalı");
        assertEquals(7000.0, accountService.getAccount(h.getAccountNumber()).getBalance(), TOL);
    }

    @Test
    @DisplayName("TWB-05 getHistory: timestamp'e göre azalan, eşit zamanlarda id'ye göre azalan sıra")
    void gecmis_siralama() {
        // R-9.3 (findByAccountNumberOrderByTimestampDescIdDesc)
        String no = accountService.createAccount("TWB", "STANDARD", 0.0).getAccountNumber();
        LocalDateTime t0 = LocalDateTime.now().minusHours(2);
        Transaction eski = kayit(no, TransactionType.DEPOSIT, 1.0, TransactionStatus.SUCCESS, t0);
        Transaction ayniAnIlk = kayit(no, TransactionType.DEPOSIT, 2.0, TransactionStatus.SUCCESS, t0.plusHours(1));
        Transaction ayniAnSonra = kayit(no, TransactionType.DEPOSIT, 3.0, TransactionStatus.SUCCESS, t0.plusHours(1));
        List<Transaction> liste = transactionService.getHistory(no);
        assertEquals(List.of(ayniAnSonra.getId(), ayniAnIlk.getId(), eski.getId()),
                liste.stream().map(Transaction::getId).toList());
    }
}
