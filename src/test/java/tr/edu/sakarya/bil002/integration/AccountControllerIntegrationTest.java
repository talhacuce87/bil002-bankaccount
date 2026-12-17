package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akış (MockMvc).
 * Beklenen kodlar: docs/API.md ve Gereksinimler §7. Test ID'leri API-xx (rapor Bölüm 6).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private MockMvc mockMvc;

    // ------------------------------------------------------------------ yardımcılar

    private String hesapAc(String tur, double bakiye) throws Exception {
        String yanit = mockMvc.perform(post("/api/accounts").contentType(JSON)
                        .content("{\"ownerName\":\"Entegrasyon\",\"accountType\":\"" + tur
                                + "\",\"initialBalance\":" + bakiye + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    private ResultActions postJson(String yol, String govde) throws Exception {
        return mockMvc.perform(post(yol).contentType(JSON).content(govde));
    }

    private ResultActions islem(String no, String islem, double tutar) throws Exception {
        return postJson("/api/accounts/" + no + "/" + islem, "{\"amount\":" + tutar + "}");
    }

    /** §7: hata gövdesi timestamp, status, error, message, path alanlarını içerir. */
    private static void hataGovdesi(ResultActions r, int kod) throws Exception {
        r.andExpect(status().is(kod))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(kod))
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").exists());
    }

    // ================= POST /api/accounts =================

    @Test
    @DisplayName("API-01 POST /api/accounts geçerli istek → 201 + hesap JSON")
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ayşe Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber", matchesPattern("[1-9][0-9]{9}")))
                .andExpect(jsonPath("$.ownerName").value("Ayşe Yılmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    @DisplayName("API-02 POST /api/accounts geçersiz tür / boş ad / eksik alan → 400")
    void createAccount_gecersizGirdi_400Donmeli() throws Exception {
        hataGovdesi(postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"GOLD\"}"), 400);
        hataGovdesi(postJson("/api/accounts", "{\"ownerName\":\"\",\"accountType\":\"STANDARD\"}"), 400);
        hataGovdesi(postJson("/api/accounts", "{\"ownerName\":\"Ali\"}"), 400);
    }

    @Test
    @DisplayName("API-03 POST /api/accounts bozuk JSON → 400")
    void createAccount_bozukJson_400Donmeli() throws Exception {
        hataGovdesi(postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":"), 400);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-04 POST /api/accounts negatif başlangıç bakiyesi → 400")
    void createAccount_negatifBakiye_400Donmeli() throws Exception {
        // R-1.4 / §7: negatif başlangıç bakiyesi → 400. Rapor: H-01
        hataGovdesi(postJson("/api/accounts",
                "{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-50}"), 400);
    }

    // ================= GET /api/accounts =================

    @Test
    @DisplayName("API-05 GET /api/accounts → 200 + açılan hesabı içeren dizi")
    void getAll_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 5.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[?(@.accountNumber == '" + no + "')]").exists());
    }

    @Test
    @DisplayName("API-06 DELETE /api/accounts (desteklenmeyen metot) → 405, JSON hata gövdesi")
    void getAll_desteklenmeyenMetot_405() throws Exception {
        // API referansında bu yol için DELETE tanımlı değil; hata yine §7 biçiminde JSON dönmeli (G-3).
        hataGovdesi(mockMvc.perform(delete("/api/accounts")), 405);
    }

    // ================= GET /api/accounts/{no} =================

    @Test
    @DisplayName("API-07 GET /api/accounts/{no} mevcut hesap → 200")
    void getAccount_mevcut_200Donmeli() throws Exception {
        String no = hesapAc("PREMIUM", 10.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("PREMIUM"));
    }

    @Test
    @Tag("hata")
    @DisplayName("API-08 GET /api/accounts/{no} olmayan hesap → 404")
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // R-10.2: Hesap mevcut değilse 404 Not Found döner. Rapor: H-13
        hataGovdesi(mockMvc.perform(get("/api/accounts/{no}", "1999999900")), 404);
    }

    // ================= POST /deposit =================

    @Test
    @DisplayName("API-09 POST /deposit aktif hesap → 200 + güncel bakiye")
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        islem(no, "deposit", 500.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    @DisplayName("API-10 POST /deposit hatalar: eksik tutar 400, bozuk JSON 400, yok 404, FROZEN 409, limit 422")
    void deposit_hataKodlari() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        hataGovdesi(postJson("/api/accounts/" + no + "/deposit", "{}"), 400);
        hataGovdesi(postJson("/api/accounts/" + no + "/deposit", "{\"amount\": \"abc\"}"), 400);
        hataGovdesi(islem(no, "deposit", -5.0), 400);
        hataGovdesi(islem("1999999901", "deposit", 5.0), 404);
        hataGovdesi(islem(no, "deposit", 10000.01), 422);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        hataGovdesi(islem(no, "deposit", 5.0), 409);
        mockMvc.perform(get("/api/accounts/{no}", no)).andExpect(jsonPath("$.balance").value(100.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("API-11 POST /deposit amount = 0 → 400")
    void deposit_sifirTutar_400Donmeli() throws Exception {
        // R-2.2 / §7: amount <= 0 → 400. Rapor: H-02
        String no = hesapAc("STANDARD", 100.0);
        hataGovdesi(islem(no, "deposit", 0.0), 400);
    }

    // ================= POST /withdraw =================

    @Test
    @DisplayName("API-12 POST /withdraw aktif hesap → 200 + güncel bakiye")
    void withdraw_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        islem(no, "withdraw", 200.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    @Test
    @DisplayName("API-13 POST /withdraw hatalar: 0 tutar 400, yok 404, yetersiz bakiye 422, günlük limit 422")
    void withdraw_hataKodlari() throws Exception {
        String no = hesapAc("STANDARD", 9000.0);
        hataGovdesi(islem(no, "withdraw", 0.0), 400);
        hataGovdesi(islem("1999999902", "withdraw", 5.0), 404);
        hataGovdesi(islem(no, "withdraw", 9000.01), 422);
        hataGovdesi(islem(no, "withdraw", 5000.01), 422);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-14 POST /withdraw FROZEN hesap → 409")
    void withdraw_dondurulmusHesap_409Donmeli() throws Exception {
        // R-3.3 / §7: FROZEN hesapta işlem → 409. Rapor: H-04
        String no = hesapAc("STANDARD", 500.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        hataGovdesi(islem(no, "withdraw", 100.0), 409);
    }

    // ================= POST /freeze, /unfreeze, /close =================

    @Test
    @DisplayName("API-15 POST /freeze → 200 FROZEN; /unfreeze → 200 ACTIVE; /close (bakiye 0) → 200 CLOSED")
    void durumIslemleri_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FROZEN"));
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("API-16 Durum işlemleri hataları: olmayan hesap 404; ACTIVE unfreeze 409; CLOSED freeze/close 409")
    void durumIslemleri_hataKodlari() throws Exception {
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/freeze", "1999999903")), 404);
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/unfreeze", "1999999903")), 404);
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/close", "1999999903")), 404);
        String no = hesapAc("STANDARD", 0.0);
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/unfreeze", no)), 409);
        mockMvc.perform(post("/api/accounts/{no}/close", no)).andExpect(status().isOk());
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/freeze", no)), 409);
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/close", no)), 409);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-17 POST /freeze zaten FROZEN hesap → 409")
    void freeze_zatenDondurulmus_409Donmeli() throws Exception {
        // R-5.1: zaten FROZEN olan hesap için reddedilir. Rapor: H-08
        String no = hesapAc("STANDARD", 10.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/freeze", no)), 409);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-18 POST /close bakiyesi olan hesap → 409, hesap ACTIVE kalır")
    void close_bakiyeliHesap_409Donmeli() throws Exception {
        // R-7.2 / §7: bakiyesi olan hesabı kapatma → 409. Rapor: H-07
        String no = hesapAc("STANDARD", 250.0);
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/close", no)), 409);
        mockMvc.perform(get("/api/accounts/{no}", no)).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // ================= POST /interest =================

    @Test
    @DisplayName("API-19 POST /interest aktif hesap → 200 (STANDARD 12.000 → 12.030)")
    void interest_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 12000.0);
        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12030.0));
    }

    @Test
    @DisplayName("API-20 POST /interest olmayan hesap 404, FROZEN hesap 409")
    void interest_hataKodlari() throws Exception {
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/interest", "1999999904")), 404);
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        hataGovdesi(mockMvc.perform(post("/api/accounts/{no}/interest", no)), 409);
    }

    // ================= GET /transactions =================

    @Test
    @DisplayName("API-21 GET /api/accounts/{no}/transactions → 200, en yeni işlem ilk sırada")
    void transactions_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        islem(no, "deposit", 500.0).andExpect(status().isOk());
        islem(no, "withdraw", 200.0).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(1300.0))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));
    }

    @Test
    @DisplayName("API-22 GET /api/accounts/{no}/transactions olmayan hesap → 404")
    void transactions_404Donmeli() throws Exception {
        hataGovdesi(mockMvc.perform(get("/api/accounts/{no}/transactions", "1999999905")), 404);
    }

    // ================= GET /summary (TDD özelliği) =================

    @Test
    @DisplayName("API-23 GET /api/accounts/{no}/summary → 200; olmayan hesap → 404")
    void summary_200ve404() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        islem(no, "deposit", 300.0).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(300.0))
                .andExpect(jsonPath("$.transactionCount").value(1));
        hataGovdesi(mockMvc.perform(get("/api/accounts/{no}/summary", "1999999906")), 404);
    }

    @Test
    @DisplayName("API-24 Hesap numaraları API üzerinden de benzersiz ve biçime uygun")
    void hesapNumaralari_benzersiz() throws Exception {
        String a = hesapAc("STANDARD", 0.0);
        String b = hesapAc("STANDARD", 0.0);
        assertFalse(a.equals(b), "İki hesap aynı numarayı aldı");
    }
}
