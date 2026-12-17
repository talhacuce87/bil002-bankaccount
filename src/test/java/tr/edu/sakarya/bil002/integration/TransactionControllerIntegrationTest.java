package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.hasSize;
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
 * TransactionController entegrasyon testleri: POST /api/transactions/transfer ve
 * GET /api/transactions/{accountNumber}. Test ID'leri API-3x (rapor Bölüm 6).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TransactionControllerIntegrationTest {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private MockMvc mockMvc;

    private String hesapAc(double bakiye) throws Exception {
        String yanit = mockMvc.perform(post("/api/accounts").contentType(JSON)
                        .content("{\"ownerName\":\"Transfer\",\"accountType\":\"STANDARD\",\"initialBalance\":"
                                + bakiye + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    private ResultActions transfer(String kaynak, String hedef, Object tutar) throws Exception {
        return mockMvc.perform(post("/api/transactions/transfer").contentType(JSON)
                .content("{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":"
                        + tutar + "}"));
    }

    private void bakiye(String no, double beklenen) throws Exception {
        mockMvc.perform(get("/api/accounts/{no}", no)).andExpect(jsonPath("$.balance").value(beklenen));
    }

    private static void hataGovdesi(ResultActions r, int kod) throws Exception {
        r.andExpect(status().is(kod))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(kod))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/transactions/transfer"));
    }

    @Test
    @DisplayName("API-30 POST /transfer geçerli → 200 + mesaj gövdesi, bakiyeler güncellenir")
    void transfer_gecerli_200Donmeli() throws Exception {
        String a = hesapAc(1000.0);
        String b = hesapAc(100.0);
        transfer(a, b, 250.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(a))
                .andExpect(jsonPath("$.toAccount").value(b))
                .andExpect(jsonPath("$.amount").value(250.0));
        bakiye(a, 750.0);
        bakiye(b, 350.0);
    }

    @Test
    @DisplayName("API-31 POST /transfer geçersiz tutar / eksik alan / bozuk JSON → 400")
    void transfer_gecersizGirdi_400Donmeli() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        hataGovdesi(transfer(a, b, 0), 400);
        hataGovdesi(transfer(a, b, -5), 400);
        hataGovdesi(mockMvc.perform(post("/api/transactions/transfer").contentType(JSON)
                .content("{\"fromAccount\":\"" + a + "\",\"amount\":10}")), 400);
        hataGovdesi(mockMvc.perform(post("/api/transactions/transfer").contentType(JSON)
                .content("{\"fromAccount\":")), 400);
        bakiye(a, 100.0);
    }

    @Test
    @DisplayName("API-32 POST /transfer olmayan hesap → 404, kaynak bakiye değişmez")
    void transfer_olmayanHesap_404Donmeli() throws Exception {
        String a = hesapAc(100.0);
        hataGovdesi(transfer(a, "1999999920", 10), 404);
        hataGovdesi(transfer("1999999921", a, 10), 404);
        bakiye(a, 100.0);
    }

    @Test
    @DisplayName("API-33 POST /transfer kaynak FROZEN → 409")
    void transfer_kaynakDondurulmus_409Donmeli() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", a)).andExpect(status().isOk());
        hataGovdesi(transfer(a, b, 10), 409);
    }

    @Test
    @DisplayName("API-34 POST /transfer yetersiz bakiye → 422, iki bakiye değişmez")
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        hataGovdesi(transfer(a, b, 100.01), 422);
        bakiye(a, 100.0);
        bakiye(b, 0.0);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-35 POST /transfer aynı hesaba → 400")
    void transfer_ayniHesap_400Donmeli() throws Exception {
        // R-4.4 / §7: aynı hesaba transfer → 400 Bad Request. Rapor: H-09
        String a = hesapAc(100.0);
        hataGovdesi(transfer(a, a, 10), 400);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-36 POST /transfer hedef FROZEN → 409, bakiyeler değişmez")
    void transfer_hedefDondurulmus_409Donmeli() throws Exception {
        // R-4.3 / §7: hesaplardan biri ACTIVE değil → 409. Rapor: H-10
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", b)).andExpect(status().isOk());
        hataGovdesi(transfer(a, b, 10), 409);
        bakiye(a, 100.0);
        bakiye(b, 0.0);
    }

    @Test
    @DisplayName("API-37 GET /api/transactions/{no} → 200, transfer sonrası iki hesapta da TRANSFER kaydı")
    void gecmisAlternatif_200Donmeli() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        transfer(a, b, 40).andExpect(status().isOk());
        mockMvc.perform(get("/api/transactions/{no}", a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(60.0));
        mockMvc.perform(get("/api/transactions/{no}", b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(40.0));
    }

    @Test
    @DisplayName("API-38 GET /api/transactions/{no} olmayan hesap → 404")
    void gecmisAlternatif_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/transactions/{no}", "1999999922"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
