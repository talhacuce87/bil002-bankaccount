package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Para yatırma adımları (ornek_senaryo.feature ve para_yatirma.feature).
 * Hesap hazırlama ve doğrulama adımları {@link OrtakAdimlar} sınıfındadır.
 */
public class ParaYatirmaAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @When("hesaba {double} TL yatırılır")
    public void hesabaParaYatirilir(double tutar) {
        baglam.servis().deposit(baglam.hesap().getAccountNumber(), tutar);
    }

    @When("hesaba {double} TL yatırılmaya çalışılır")
    public void hesabaParaYatirilmayaCalisilir(double tutar) {
        baglam.dene(() -> baglam.servis().deposit(baglam.hesap().getAccountNumber(), tutar));
    }
}
