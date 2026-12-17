package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;

/**
 * Tüm feature dosyalarında kullanılan ortak adımlar: hesap hazırlama (Given) ve sonuç doğrulama (Then).
 * Not: ornek_senaryo.feature'daki adımlar da buradan gelir (cümleler değiştirilmedi).
 */
public class OrtakAdimlar {

    private static final double TOL = 0.001;

    @Autowired
    private SenaryoBaglami baglam;

    private Account ac(String ad, String tur, double bakiye) {
        Account h = baglam.servis().createAccount("BDD " + ad, tur, bakiye);
        baglam.hesapEkle(ad, h);
        return h;
    }

    // ------------------------------------------------------------------ Given

    @Given("aktif bir hesap mevcut ve bakiyesi {double} TL")
    public void aktifBirHesapMevcut(double bakiye) {
        ac(SenaryoBaglami.VARSAYILAN, "STANDARD", bakiye);
    }

    @Given("aktif bir {word} hesap mevcut ve bakiyesi {double} TL")
    public void aktifTurluHesapMevcut(String tur, double bakiye) {
        ac(SenaryoBaglami.VARSAYILAN, tur, bakiye);
    }

    @Given("dondurulmuş bir hesap mevcut")
    public void dondurulmusBirHesapMevcut() {
        Account h = ac(SenaryoBaglami.VARSAYILAN, "STANDARD", 250.0);
        baglam.servis().freezeAccount(h.getAccountNumber());
    }

    @Given("bakiyesi {double} TL olan {word} durumunda bir hesap mevcut")
    public void durumluHesapMevcut(double bakiye, String durum) {
        Account h = ac(SenaryoBaglami.VARSAYILAN, "STANDARD", bakiye);
        durumaGetir(h, AccountStatus.valueOf(durum));
    }

    @Given("{string} adına bakiyesi {double} TL olan aktif bir {word} hesap mevcut")
    public void adliHesapMevcut(String ad, double bakiye, String tur) {
        ac(ad, tur, bakiye);
    }

    @Given("{string} adına ait hesap {word} durumuna getirilmiş")
    public void adliHesapDurumu(String ad, String durum) {
        durumaGetir(baglam.hesap(ad), AccountStatus.valueOf(durum));
    }

    private void durumaGetir(Account h, AccountStatus durum) {
        if (durum == AccountStatus.FROZEN) {
            baglam.servis().freezeAccount(h.getAccountNumber());
        } else if (durum == AccountStatus.CLOSED) {
            baglam.servis().closeAccount(h.getAccountNumber());
        }
    }

    // ------------------------------------------------------------------ Then

    @Then("işlem başarılı olmalı")
    public void islemBasariliOlmali() {
        assertNull(baglam.sonHata(), () -> "İşlemin başarılı olması bekleniyordu, reddedildi: " + baglam.sonHata());
    }

    @Then("işlem reddedilmeli")
    public void islemReddedilmeli() {
        assertNotNull(baglam.sonHata(), "İşlemin reddedilmesi bekleniyordu ama başarılı oldu");
    }

    @Then("işlem {string} gerekçesiyle reddedilmeli")
    public void islemGerekceyleReddedilmeli(String gerekce) {
        RuntimeException hata = baglam.sonHata();
        assertNotNull(hata, "İşlemin '" + gerekce + "' gerekçesiyle reddedilmesi bekleniyordu ama başarılı oldu");
        boolean uygun = switch (gerekce) {
            case "geçersiz girdi" -> hata instanceof IllegalArgumentException;
            case "hesap bulunamadı" -> hata instanceof AccountNotFoundException;
            case "uygun olmayan hesap durumu" -> hata instanceof InvalidAccountStateException;
            // §7: yetersiz bakiye ve limit aşımı aynı HTTP koduna (422) karşılık gelir.
            case "yetersiz bakiye", "limit aşımı" ->
                    hata instanceof InsufficientBalanceException || hata instanceof LimitExceededException;
            default -> throw new IllegalArgumentException("Bilinmeyen gerekçe: " + gerekce);
        };
        assertTrue(uygun, "Beklenen gerekçe: " + gerekce + ", gelen hata: " + hata);
    }

    @Then("işlem sonucu {string} olmalı")
    public void islemSonucu(String sonuc) {
        if ("başarılı".equals(sonuc)) {
            islemBasariliOlmali();
        } else if ("reddedildi".equals(sonuc)) {
            islemReddedilmeli();
        } else {
            fail("Bilinmeyen sonuç: " + sonuc);
        }
    }

    @Then("bakiye {double} TL olmalı")
    public void bakiyeOlmali(double beklenen) {
        assertEquals(beklenen, baglam.guncelBakiye(SenaryoBaglami.VARSAYILAN), TOL);
    }

    @Then("bakiye değişmemeli")
    public void bakiyeDegismemeli() {
        assertEquals(baglam.oncekiBakiye(SenaryoBaglami.VARSAYILAN),
                baglam.guncelBakiye(SenaryoBaglami.VARSAYILAN), TOL);
    }

    @Then("{string} hesabının bakiyesi {double} TL olmalı")
    public void adliHesapBakiyesi(String ad, double beklenen) {
        assertEquals(beklenen, baglam.guncelBakiye(ad), TOL);
    }

    @Then("hesabın durumu {word} olmalı")
    public void hesabinDurumu(String durum) {
        Account h = baglam.servis().getAccount(baglam.hesap().getAccountNumber());
        assertEquals(AccountStatus.valueOf(durum), h.getStatus());
    }

    @Then("işlem geçmişinde {word} kaydı bulunmalı")
    public void islemGecmisindeKayitBulunmali(String tip) {
        TransactionType beklenenTip = TransactionType.valueOf(tip);
        boolean varMi = gecmis(SenaryoBaglami.VARSAYILAN).stream().anyMatch(t -> t.getType() == beklenenTip);
        assertTrue(varMi, "İşlem geçmişinde " + tip + " kaydı bulunamadı");
    }

    @Then("{string} hesabının işlem geçmişinde {word} türünde {word} durumunda bir kayıt bulunmalı")
    public void adliHesapGecmisKaydi(String ad, String tip, String durum) {
        boolean varMi = gecmis(ad).stream().anyMatch(t -> t.getType() == TransactionType.valueOf(tip)
                && t.getStatus() == TransactionStatus.valueOf(durum));
        assertTrue(varMi, ad + " hesabının geçmişinde " + tip + "/" + durum + " kaydı bulunamadı");
    }

    @Then("işlem geçmişinde {word} türünde {word} durumunda bir kayıt bulunmalı")
    public void gecmisKaydi(String tip, String durum) {
        adliHesapGecmisKaydi(SenaryoBaglami.VARSAYILAN, tip, durum);
    }

    @Then("işlem geçmişi boş olmalı")
    public void gecmisBos() {
        assertTrue(baglam.servis().getTransactionHistory(baglam.sonAcilanHesap().getAccountNumber()).isEmpty());
    }

    private List<Transaction> gecmis(String ad) {
        return baglam.servis().getTransactionHistory(baglam.hesap(ad).getAccountNumber());
    }
}
