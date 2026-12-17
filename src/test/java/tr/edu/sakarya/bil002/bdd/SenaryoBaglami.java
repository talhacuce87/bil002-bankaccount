package tr.edu.sakarya.bil002.bdd;

import java.util.LinkedHashMap;
import java.util.Map;

import io.cucumber.spring.ScenarioScope;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Bir senaryo boyunca adım sınıfları arasında paylaşılan durum (her senaryoda yeniden oluşturulur).
 * Adım cümleleri yalnızca bir sınıfta tanımlanır; ortak veri bu bağlam üzerinden taşınır.
 */
@Component
@ScenarioScope
public class SenaryoBaglami {

    public static final String VARSAYILAN = "müşteri";

    @Autowired
    private AccountService accountService;

    private final Map<String, Account> hesaplar = new LinkedHashMap<>();
    private final Map<String, Double> oncekiBakiyeler = new LinkedHashMap<>();
    private Account sonAcilanHesap;
    private RuntimeException sonHata;

    public AccountService servis() {
        return accountService;
    }

    public void hesapEkle(String ad, Account hesap) {
        hesaplar.put(ad, hesap);
        sonAcilanHesap = hesap;
    }

    public Account hesap() {
        return hesap(VARSAYILAN);
    }

    public Account hesap(String ad) {
        Account h = hesaplar.get(ad);
        if (h == null) {
            throw new IllegalStateException("Senaryoda '" + ad + "' adlı hesap tanımlanmamış");
        }
        return h;
    }

    public Account sonAcilanHesap() {
        return sonAcilanHesap;
    }

    public double guncelBakiye(String ad) {
        return accountService.getAccount(hesap(ad).getAccountNumber()).getBalance();
    }

    /** İşlemi çalıştırır; öncesindeki bakiyeleri saklar, istisna olursa yakalar (iş kuralı reddi). */
    public void dene(Runnable islem) {
        oncekiBakiyeler.clear();
        hesaplar.forEach((ad, h) -> oncekiBakiyeler.put(ad,
                accountService.getAccount(h.getAccountNumber()).getBalance()));
        sonHata = null;
        try {
            islem.run();
        } catch (RuntimeException e) {
            sonHata = e;
        }
    }

    public RuntimeException sonHata() {
        return sonHata;
    }

    public double oncekiBakiye(String ad) {
        return oncekiBakiyeler.get(ad);
    }
}
