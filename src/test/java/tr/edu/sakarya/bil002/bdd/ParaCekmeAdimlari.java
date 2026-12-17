package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/** Para çekme adımları (para_cekme.feature). */
public class ParaCekmeAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Given("hesaptan bugün daha önce {double} TL çekilmiş")
    public void bugunCekilmis(double tutar) {
        baglam.servis().withdraw(baglam.hesap().getAccountNumber(), tutar);
    }

    @When("hesaptan {double} TL çekilmeye çalışılır")
    public void cekilmeyeCalisilir(double tutar) {
        baglam.dene(() -> baglam.servis().withdraw(baglam.hesap().getAccountNumber(), tutar));
    }
}
