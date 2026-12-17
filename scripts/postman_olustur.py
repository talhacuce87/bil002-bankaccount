"""docs/postman/ altındaki Postman v2.1 koleksiyonunu ve ortam dosyalarını üretir.

Çalıştırma: python scripts/postman_olustur.py
Koleksiyon {{baseUrl}} kullanır; yerel ve canlı ortam için iki environment dosyası yazılır.
Canlı ortam dosyasında token YOKTUR (<TOKEN> yer tutucusu); gerçek token yalnızca kullanıcının
Postman'inde / komut satırında (--env-var) verilir.
"""
import json
import os
import uuid

KOK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "postman")


def test(*satirlar):
    return [{"listen": "test", "script": {"type": "text/javascript", "exec": list(satirlar)}}]


def istek(ad, metot, yol, govde=None, testler=(), aciklama=""):
    req = {
        "method": metot,
        "header": [
            {"key": "Content-Type", "value": "application/json"},
            # Canlı servisin güvenlik filtresi bot imzalarını 403 ile engelliyor (Canlı Servis Rehberi §6).
            {"key": "User-Agent", "value": "Mozilla/5.0"},
        ],
        "url": {"raw": "{{baseUrl}}" + yol, "host": ["{{baseUrl}}"],
                "path": [p for p in yol.strip("/").split("/")]},
        "description": aciklama,
    }
    if govde is not None:
        req["body"] = {"mode": "raw", "raw": govde, "options": {"raw": {"language": "json"}}}
    return {"name": ad, "event": test(*testler), "request": req}


def kod(k, ad=None):
    return f'pm.test("{ad or f"HTTP {k}"}", () => pm.response.to.have.status({k}));'


JSON_YANIT = 'pm.test("Yanıt JSON", () => pm.response.to.be.json);'
HATA_GOVDESI = ('pm.test("§7 hata gövdesi", () => { const j = pm.response.json(); '
                'pm.expect(j).to.have.keys("timestamp","status","error","message","path"); });')

hesaplar = [
    istek("01 Hesap aç (STANDARD, 1000) → 201", "POST", "/api/accounts",
          '{"ownerName":"Ayşe Yılmaz","accountType":"STANDARD","initialBalance":1000}',
          ["const r = pm.response.json();",
           'pm.environment.set("hesapNo", r.accountNumber);',
           'pm.test("201 veya 200 döndü", () => pm.expect(pm.response.code).to.be.oneOf([200,201]));',
           'pm.test("ACTIVE ve bakiye 1000", () => { pm.expect(r.status).to.eql("ACTIVE"); '
           'pm.expect(r.balance).to.eql(1000); });',
           'pm.test("R-1.5 hesap no biçimi", () => pm.expect(r.accountNumber).to.match(/^[1-9][0-9]{9}$/));'],
          "R-1.x. Hesap numarası sonraki istekler için {{hesapNo}} değişkenine yazılır."),
    istek("02 İkinci hesap aç (PREMIUM, 200) → 201", "POST", "/api/accounts",
          '{"ownerName":"Mehmet Kaya","accountType":"PREMIUM","initialBalance":200}',
          ['pm.environment.set("hesapNo2", pm.response.json().accountNumber);', kod(201)]),
    istek("03 Hesap aç — geçersiz tür → 400", "POST", "/api/accounts",
          '{"ownerName":"Ali","accountType":"standard"}', [kod(400), HATA_GOVDESI], "R-1.2"),
    istek("04 Hesap aç — negatif bakiye → 400 (H-01)", "POST", "/api/accounts",
          '{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-50}', [kod(400)], "R-1.4 — hata H-01"),
    istek("05 Hesap aç — bozuk JSON → 400", "POST", "/api/accounts", '{"ownerName":"Ali",',
          [kod(400), HATA_GOVDESI], "§7"),
    istek("06 Tüm hesaplar → 200", "GET", "/api/accounts", None,
          [kod(200), 'pm.test("Dizi döner", () => pm.expect(pm.response.json()).to.be.an("array"));']),
    istek("07 Hesap bilgisi → 200", "GET", "/api/accounts/{{hesapNo}}", None,
          [kod(200), 'pm.test("Doğru hesap", () => pm.expect(pm.response.json().accountNumber)'
                     '.to.eql(pm.environment.get("hesapNo")));']),
    istek("08 Olmayan hesap → 404 (H-13)", "GET", "/api/accounts/1999999999", None, [kod(404)],
          "R-10.2 — hata H-13 (uygulama 200 + boş gövde döndürüyor)"),
]

para = [
    istek("10 Para yatır 500 → 200", "POST", "/api/accounts/{{hesapNo}}/deposit", '{"amount":500}',
          [kod(200), JSON_YANIT, 'pm.test("Bakiye 1500", () => pm.expect(pm.response.json().balance).to.eql(1500));']),
    istek("11 Para yatır 10000.01 → 422", "POST", "/api/accounts/{{hesapNo}}/deposit", '{"amount":10000.01}',
          [kod(422), HATA_GOVDESI], "R-2.4"),
    istek("12 Para yatır 0 → 400 (H-02)", "POST", "/api/accounts/{{hesapNo}}/deposit", '{"amount":0}',
          [kod(400)], "R-2.2 — hata H-02"),
    istek("13 Para yatır — eksik tutar → 400", "POST", "/api/accounts/{{hesapNo}}/deposit", "{}",
          [kod(400), HATA_GOVDESI]),
    istek("14 Para çek 200 → 200", "POST", "/api/accounts/{{hesapNo}}/withdraw", '{"amount":200}',
          [kod(200), 'pm.test("Bakiye 1300", () => pm.expect(pm.response.json().balance).to.eql(1300));']),
    istek("15 Para çek — bakiyeden fazla → 422", "POST", "/api/accounts/{{hesapNo}}/withdraw",
          '{"amount":99999}', [kod(422), HATA_GOVDESI], "R-3.4"),
    istek("16 Olmayan hesaptan çek → 404", "POST", "/api/accounts/1999999999/withdraw", '{"amount":1}',
          [kod(404), HATA_GOVDESI]),
    istek("17 Faiz uygula → 200, PREMIUM faiz (H-03)", "POST", "/api/accounts/{{hesapNo2}}/interest", None,
          [kod(200), 'pm.test("PREMIUM 200 TL → 0,83 TL faiz (R-8.3)", () => '
                     'pm.expect(pm.response.json().balance).to.be.closeTo(200.83, 0.001));'],
          "R-8.3 — 200×0,05/12 = 0,8333 → 0,83 (hata H-03: uygulama 0 ekliyor)"),
    istek("18 İşlem geçmişi → 200 (en yeni ilk)", "GET", "/api/accounts/{{hesapNo}}/transactions", None,
          [kod(200), "const l = pm.response.json();",
           'pm.test("R-9.3 azalan sıra", () => { for (let i = 1; i < l.length; i++) '
           '{ pm.expect(l[i-1].timestamp >= l[i].timestamp).to.be.true; } });',
           'pm.test("İlk kayıt son yapılan çekim", () => pm.expect(l[0].type).to.eql("WITHDRAWAL"));']),
    istek("19 İşlem geçmişi — olmayan hesap → 404", "GET", "/api/accounts/1999999999/transactions", None,
          [kod(404)]),
    istek("20 Hesap özeti (TDD) → 200", "GET", "/api/accounts/{{hesapNo}}/summary", None,
          [kod(200), "const s = pm.response.json();",
           'pm.test("Özet alanları", () => pm.expect(s).to.include.keys("totalDeposited","totalWithdrawn",'
           '"transactionCount"));']),
]

transfer = [
    istek("30 Transfer 100 → 200", "POST", "/api/transactions/transfer",
          '{"fromAccount":"{{hesapNo}}","toAccount":"{{hesapNo2}}","amount":100}',
          [kod(200), 'pm.test("Başarı mesajı", () => pm.expect(pm.response.json().message)'
                     '.to.eql("Transfer başarılı"));']),
    istek("31 Transfer — yetersiz bakiye → 422", "POST", "/api/transactions/transfer",
          '{"fromAccount":"{{hesapNo}}","toAccount":"{{hesapNo2}}","amount":999999}', [kod(422), HATA_GOVDESI]),
    istek("32 Transfer — aynı hesap → 400 (H-09)", "POST", "/api/transactions/transfer",
          '{"fromAccount":"{{hesapNo}}","toAccount":"{{hesapNo}}","amount":10}', [kod(400)], "R-4.4 — hata H-09"),
    istek("33 Transfer — eksik alan → 400", "POST", "/api/transactions/transfer",
          '{"fromAccount":"{{hesapNo}}","amount":10}', [kod(400), HATA_GOVDESI]),
    istek("34 Transfer — olmayan hedef → 404", "POST", "/api/transactions/transfer",
          '{"fromAccount":"{{hesapNo}}","toAccount":"1999999999","amount":10}', [kod(404), HATA_GOVDESI]),
    istek("35 İşlem geçmişi (alternatif yol) → 200", "GET", "/api/transactions/{{hesapNo2}}", None,
          [kod(200), 'pm.test("TRANSFER kaydı var", () => pm.expect(pm.response.json().some(t => '
                     't.type === "TRANSFER")).to.be.true);']),
]

durum = [
    istek("40 Dondur → 200 FROZEN", "POST", "/api/accounts/{{hesapNo2}}/freeze", None,
          [kod(200), 'pm.test("FROZEN", () => pm.expect(pm.response.json().status).to.eql("FROZEN"));']),
    istek("41 Tekrar dondur → 409 (H-08)", "POST", "/api/accounts/{{hesapNo2}}/freeze", None, [kod(409)],
          "R-5.1 — hata H-08"),
    istek("42 Dondurulmuş hesaba yatır → 409", "POST", "/api/accounts/{{hesapNo2}}/deposit", '{"amount":10}',
          [kod(409), HATA_GOVDESI], "R-2.3"),
    istek("43 Dondurulmuş hesaptan çek → 409 (H-04)", "POST", "/api/accounts/{{hesapNo2}}/withdraw",
          '{"amount":10}', [kod(409)], "R-3.3 — hata H-04"),
    istek("44 Dondurulmuş hesaba transfer → 409 (H-10)", "POST", "/api/transactions/transfer",
          '{"fromAccount":"{{hesapNo}}","toAccount":"{{hesapNo2}}","amount":10}', [kod(409)],
          "R-4.3 — hata H-10"),
    istek("45 Dondurmayı kaldır → 200 ACTIVE", "POST", "/api/accounts/{{hesapNo2}}/unfreeze", None,
          [kod(200), 'pm.test("ACTIVE", () => pm.expect(pm.response.json().status).to.eql("ACTIVE"));']),
    istek("46 Aktif hesabı çöz → 409", "POST", "/api/accounts/{{hesapNo2}}/unfreeze", None,
          [kod(409), HATA_GOVDESI], "R-6.1"),
    istek("47 Bakiyeli hesabı kapat → 409 (H-07)", "POST", "/api/accounts/{{hesapNo}}/close", None,
          [kod(409)], "R-7.2 — hata H-07"),
    istek("48 Sıfır bakiyeli hesap aç → 201", "POST", "/api/accounts",
          '{"ownerName":"Kapanacak","accountType":"STANDARD","initialBalance":0}',
          ['pm.environment.set("hesapNo3", pm.response.json().accountNumber);', kod(201)]),
    istek("49 Hesabı kapat → 200 CLOSED", "POST", "/api/accounts/{{hesapNo3}}/close", None,
          [kod(200), 'pm.test("CLOSED", () => pm.expect(pm.response.json().status).to.eql("CLOSED"));']),
    istek("50 Kapalı hesabı tekrar kapat → 409", "POST", "/api/accounts/{{hesapNo3}}/close", None,
          [kod(409), HATA_GOVDESI], "R-7.1"),
    istek("51 Kapalı hesabı aç (unfreeze) → 409", "POST", "/api/accounts/{{hesapNo3}}/unfreeze", None,
          [kod(409), HATA_GOVDESI], "R-7.4"),
    istek("52 Olmayan hesabı dondur → 404", "POST", "/api/accounts/1999999999/freeze", None, [kod(404)]),
]

koleksiyon = {
    "info": {
        "_postman_id": str(uuid.uuid5(uuid.NAMESPACE_URL, "bil002-bankaccount")),
        "name": "BIL002 BankAccount API",
        "description": "BIL 002 Kısım 1 — BankAccount API kabul testleri. Adres {{baseUrl}} ortam değişkeninden gelir "
                       "(yerel: http://localhost:8080, canlı: https://lab.mykucukkara.com/s/<TOKEN>). "
                       "İstek adında (H-xx) geçenler kasıtlı hatayı yakalayan, kırmızı olması beklenen isteklerdir.",
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "item": [
        {"name": "1 Hesaplar", "item": hesaplar},
        {"name": "2 Para işlemleri", "item": para},
        {"name": "3 Transfer", "item": transfer},
        {"name": "4 Hesap durumu", "item": durum},
    ],
}


def ortam(ad, url):
    return {"id": str(uuid.uuid5(uuid.NAMESPACE_URL, ad)), "name": ad,
            "values": [{"key": "baseUrl", "value": url, "type": "default", "enabled": True},
                       {"key": "hesapNo", "value": "", "type": "default", "enabled": True},
                       {"key": "hesapNo2", "value": "", "type": "default", "enabled": True},
                       {"key": "hesapNo3", "value": "", "type": "default", "enabled": True}],
            "_postman_variable_scope": "environment"}


def yaz(ad, veri):
    with open(os.path.join(KOK, ad), "w", encoding="utf-8", newline="\n") as f:
        json.dump(veri, f, ensure_ascii=False, indent=2)
        f.write("\n")


os.makedirs(KOK, exist_ok=True)
yaz("bankaccount.postman_collection.json", koleksiyon)
yaz("yerel.postman_environment.json", ortam("BIL002-Yerel", "http://localhost:8080"))
yaz("canli.postman_environment.json", ortam("BIL002-Canli", "https://lab.mykucukkara.com/s/<TOKEN>"))
print("Postman koleksiyonu ve ortamları yazıldı:", os.path.normpath(KOK))
