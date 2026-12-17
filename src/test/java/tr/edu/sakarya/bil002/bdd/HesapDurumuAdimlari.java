package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/** Hesap durumu geçiş adımları (hesap_durumu.feature). */
public class HesapDurumuAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @When("hesap için {string} işlemi yapılmaya çalışılır")
    public void durumIslemi(String islem) {
        String no = baglam.hesap().getAccountNumber();
        Runnable eylem = switch (islem) {
            case "dondurma" -> () -> baglam.servis().freezeAccount(no);
            case "dondurmayı kaldırma" -> () -> baglam.servis().unfreezeAccount(no);
            case "kapatma" -> () -> baglam.servis().closeAccount(no);
            default -> throw new IllegalArgumentException("Bilinmeyen işlem: " + islem);
        };
        baglam.dene(eylem);
    }
}
