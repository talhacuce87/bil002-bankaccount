package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionType;

/** Faiz adımları (faiz.feature). */
public class FaizAdimlari {

    private static final double TOL = 0.001;

    @Autowired
    private SenaryoBaglami baglam;

    @When("aylık faiz uygulanmaya çalışılır")
    public void faizUygulanir() {
        baglam.dene(() -> baglam.servis().calculateInterest(baglam.hesap().getAccountNumber()));
    }

    @Then("uygulanan faiz {double} TL olmalı")
    public void faizTutari(double beklenen) {
        Transaction faiz = baglam.servis().getTransactionHistory(baglam.hesap().getAccountNumber()).stream()
                .filter(t -> t.getType() == TransactionType.INTEREST)
                .findFirst()
                .orElseThrow(() -> new AssertionError("INTEREST kaydı bulunamadı"));
        assertEquals(beklenen, faiz.getAmount(), TOL);
    }
}
