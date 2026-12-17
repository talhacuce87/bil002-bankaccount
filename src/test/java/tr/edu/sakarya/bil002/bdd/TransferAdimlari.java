package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/** Transfer adımları (transfer.feature). */
public class TransferAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Given("{string} hesabından {string} hesabına daha önce {double} TL transfer edilmiş")
    public void dahaOnceTransfer(String kaynak, String hedef, double tutar) {
        baglam.servis().transfer(baglam.hesap(kaynak).getAccountNumber(), baglam.hesap(hedef).getAccountNumber(),
                tutar);
    }

    @When("{string} hesabından {string} hesabına {double} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(String kaynak, String hedef, double tutar) {
        baglam.dene(() -> baglam.servis().transfer(baglam.hesap(kaynak).getAccountNumber(),
                baglam.hesap(hedef).getAccountNumber(), tutar));
    }

    @When("{string} hesabından kendi hesabına {double} TL transfer edilmeye çalışılır")
    public void kendiHesabinaTransfer(String kaynak, double tutar) {
        String no = baglam.hesap(kaynak).getAccountNumber();
        baglam.dene(() -> baglam.servis().transfer(no, no, tutar));
    }

    @When("{string} hesabından olmayan bir hesaba {double} TL transfer edilmeye çalışılır")
    public void olmayanHesabaTransfer(String kaynak, double tutar) {
        baglam.dene(() -> baglam.servis().transfer(baglam.hesap(kaynak).getAccountNumber(), "1999999911", tutar));
    }
}
