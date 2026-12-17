package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD — yeni özellik: GET /api/accounts/{accountNumber}/summary
 *
 * <p>Tanım: Yalnızca SUCCESS durumundaki işlemler dikkate alınır.
 * totalDeposited = DEPOSIT tutarlarının toplamı, totalWithdrawn = WITHDRAWAL tutarlarının toplamı,
 * transactionCount = tipi ne olursa olsun SUCCESS işlem sayısı. Hesap yoksa 404 (R-10.2 ile tutarlı).
 * Başlangıç bakiyesi bir işlem değildir (R-1.7), bu yüzden toplamlara girmez.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapOzetiTddTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    @DisplayName("TDD-01 Özet: yatırma ve çekme toplamları ile işlem sayısı döner")
    void ozet_yatirmaCekmeToplamlari() throws Exception {
        Account h = accountService.createAccount("Özet", "STANDARD", 1000.0);
        accountService.deposit(h.getAccountNumber(), 500.0);
        accountService.deposit(h.getAccountNumber(), 250.0);
        accountService.withdraw(h.getAccountNumber(), 100.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", h.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(h.getAccountNumber()))
                .andExpect(jsonPath("$.totalDeposited").value(750.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(100.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    @DisplayName("TDD-02 Özet: işlemsiz hesap için sıfırlar döner")
    void ozet_islemsizHesap() throws Exception {
        Account h = accountService.createAccount("Özet", "PREMIUM", 300.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", h.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    @DisplayName("TDD-03 Özet: transfer ve faiz toplamlara girmez ama işlem sayısına girer")
    void ozet_transferVeFaizToplamaGirmez() throws Exception {
        Account kaynak = accountService.createAccount("Özet", "STANDARD", 12000.0);
        Account hedef = accountService.createAccount("Özet", "STANDARD", 0.0);
        accountService.calculateInterest(kaynak.getAccountNumber());
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", kaynak.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    @DisplayName("TDD-05 Özet: FAILED işlemler ne toplamlara ne sayıya girer")
    void ozet_basarisizIslemlerSayilmaz() throws Exception {
        // Uygulama şu an FAILED kaydı üretmediği için (H-11) kayıt doğrudan repository'ye yazılır.
        Account h = accountService.createAccount("Özet", "STANDARD", 100.0);
        accountService.deposit(h.getAccountNumber(), 40.0);
        transactionRepository.save(new Transaction(h.getAccountNumber(), TransactionType.WITHDRAWAL, 999.0,
                140.0, "başarısız deneme", TransactionStatus.FAILED));

        mockMvc.perform(get("/api/accounts/{no}/summary", h.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(40.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(1));
    }

    @Test
    @DisplayName("TDD-04 Özet: olmayan hesap için 404")
    void ozet_olmayanHesap404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/summary", "1999999990"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
