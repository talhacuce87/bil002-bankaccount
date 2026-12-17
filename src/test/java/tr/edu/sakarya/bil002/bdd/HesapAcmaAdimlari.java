package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;

/** Hesap açma adımları (hesap_acma.feature). */
public class HesapAcmaAdimlari {

    private static final double TOL = 0.001;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} adına {string} türünde {double} TL başlangıç bakiyeli hesap açılmaya çalışılır")
    public void hesapAcilir(String ad, String tur, double bakiye) {
        baglam.dene(() -> baglam.hesapEkle(SenaryoBaglami.VARSAYILAN,
                baglam.servis().createAccount(ad, tur, bakiye)));
    }

    @When("{string} adına {string} türünde başlangıç bakiyesi belirtilmeden hesap açılmaya çalışılır")
    public void bakiyesizHesapAcilir(String ad, String tur) {
        baglam.dene(() -> baglam.hesapEkle(SenaryoBaglami.VARSAYILAN,
                baglam.servis().createAccount(ad, tur, null)));
    }

    @Then("hesap ACTIVE durumda ve {double} TL bakiyeyle açılmış olmalı")
    public void hesapAcilmis(double bakiye) {
        Account h = baglam.sonAcilanHesap();
        assertNotNull(h, "Hesap açılmadı: " + baglam.sonHata());
        assertEquals(AccountStatus.ACTIVE, h.getStatus());
        assertEquals(bakiye, h.getBalance(), TOL);
    }

    @Then("hesap numarası 10 haneli olmalı ve 0 ile başlamamalı")
    public void hesapNumarasiBicimi() {
        String no = baglam.sonAcilanHesap().getAccountNumber();
        assertTrue(no.matches("[1-9][0-9]{9}"), "Hesap numarası biçimi hatalı: " + no);
    }
}
