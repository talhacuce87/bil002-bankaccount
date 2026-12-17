package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Eşzamanlılık testleri (canlı servisteki JMeter senaryolarının yerel karşılığı).
 * Her başarılı işlem sayılır; beklenen bakiye = başlangıç + başarılı işlem sayısı × tutar.
 */
@SpringBootTest
class EsZamanlilikTest {

    private static final int IS_PARCACIGI = 16;
    private static final int ISLEM_SAYISI = 200;

    @Autowired
    private AccountService accountService;

    private int calistir(List<Callable<Boolean>> gorevler) throws Exception {
        ExecutorService havuz = Executors.newFixedThreadPool(IS_PARCACIGI);
        try {
            List<Future<Boolean>> sonuclar = havuz.invokeAll(gorevler);
            int basarili = 0;
            for (Future<Boolean> f : sonuclar) {
                if (f.get()) {
                    basarili++;
                }
            }
            return basarili;
        } finally {
            havuz.shutdown();
            havuz.awaitTermination(30, TimeUnit.SECONDS);
        }
    }

    @Test
    @Tag("hata")
    @DisplayName("CON-01 Aynı hesaba eşzamanlı yatırmalarda bakiye = başlangıç + başarılı işlem × tutar")
    void eszamanliYatirma_bakiyeTutarli() throws Exception {
        // R-2.5 (yeni bakiye = eski bakiye + amount) ve G-4: eşzamanlı istekler altında güncelleme kaybolmamalı.
        // Rapor: H-15 — Account'ta @Version / kilit yok, oku-değiştir-yaz yarışı (lost update).
        Account hesap = accountService.createAccount("Eşzamanlı", "PREMIUM", 1000.0);
        String no = hesap.getAccountNumber();
        List<Callable<Boolean>> gorevler = new ArrayList<>();
        for (int i = 0; i < ISLEM_SAYISI; i++) {
            gorevler.add(() -> {
                try {
                    accountService.deposit(no, 10.0);
                    return true;
                } catch (RuntimeException e) {
                    return false;
                }
            });
        }
        int basarili = calistir(gorevler);
        double gercek = accountService.getAccount(no).getBalance();
        assertEquals(1000.0 + basarili * 10.0, gercek, 0.001,
                "Başarılı yatırma sayısı: " + basarili + " — bakiye tutarsız (kayıp güncelleme)");
    }

    @Test
    @Tag("hata")
    @DisplayName("CON-02 İki hesap arasında eşzamanlı çift yönlü transferlerde toplam bakiye sabit kalır")
    void eszamanliTransfer_toplamSabit() throws Exception {
        // G-5 (atomiklik) ve R-4.6: para yoktan var olmamalı / kaybolmamalı. Rapor: H-15
        String a = accountService.createAccount("Eşzamanlı A", "STANDARD", 5000.0).getAccountNumber();
        String b = accountService.createAccount("Eşzamanlı B", "STANDARD", 5000.0).getAccountNumber();
        List<Callable<Boolean>> gorevler = new ArrayList<>();
        for (int i = 0; i < ISLEM_SAYISI; i++) {
            final boolean ileri = i % 2 == 0;
            gorevler.add(() -> {
                try {
                    accountService.transfer(ileri ? a : b, ileri ? b : a, 5.0);
                    return true;
                } catch (RuntimeException e) {
                    return false;
                }
            });
        }
        calistir(gorevler);
        double toplam = accountService.getAccount(a).getBalance() + accountService.getAccount(b).getBalance();
        assertEquals(10000.0, toplam, 0.001, "İki hesabın toplam bakiyesi değişti");
    }
}
