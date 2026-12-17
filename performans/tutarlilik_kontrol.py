"""JMeter sonuçlarını özetler ve eşzamanlılık altında bakiye tutarlılığını denetler.

Kullanım:
    python performans/tutarlilik_kontrol.py [sonuc.csv] [son_bakiyeler.json]
Varsayılan: performans/sonuclar/sonuc.csv ve performans/sonuclar/son_bakiyeler.json
Çıktı: ekrana ve performans/sonuclar/ozet.md dosyasına Markdown tablo.

Kontroller (Canlı Servis Rehberi §4):
  S1: beklenen bakiye = başlangıç + (HTTP 200 dönen S1_Yatirma sayısı) × tutar
  S2: A ve B hesaplarının bakiye toplamı başlangıçtaki toplama (20.000) eşit kalmalı
"""
import csv
import json
import math
import os
import sys

DIZIN = os.path.join(os.path.dirname(os.path.abspath(__file__)), "sonuclar")


def persentil(degerler, p):
    s = sorted(degerler)
    if not s:
        return float("nan")
    k = max(0, math.ceil(p / 100 * len(s)) - 1)
    return s[k]


def main() -> int:
    csv_yolu = sys.argv[1] if len(sys.argv) > 1 else os.path.join(DIZIN, "sonuc.csv")
    json_yolu = sys.argv[2] if len(sys.argv) > 2 else os.path.join(DIZIN, "son_bakiyeler.json")

    with open(csv_yolu, encoding="utf-8") as f:
        satirlar = list(csv.DictReader(f))

    etiketler = {}
    for r in satirlar:
        etiketler.setdefault(r["label"], []).append(r)

    cikti = ["| Örnekleyici | İstek | Ort. (ms) | 90p (ms) | Min | Maks | Throughput (istek/sn) | Hata % |",
             "|---|---:|---:|---:|---:|---:|---:|---:|"]
    toplam_sure = []
    for etiket in sorted(etiketler):
        rs = etiketler[etiket]
        sureler = [int(r["elapsed"]) for r in rs]
        zamanlar = [int(r["timeStamp"]) for r in rs]
        bitisler = [int(r["timeStamp"]) + int(r["elapsed"]) for r in rs]
        aralik = max(1, max(bitisler) - min(zamanlar)) / 1000
        hata = sum(1 for r in rs if r["success"].lower() != "true")
        cikti.append(f"| {etiket} | {len(rs)} | {sum(sureler) / len(rs):.1f} | {persentil(sureler, 90)} | "
                     f"{min(sureler)} | {max(sureler)} | {len(rs) / aralik:.2f} | {100 * hata / len(rs):.2f} |")
        if etiket.startswith("S"):
            toplam_sure.extend(rs)
    if toplam_sure:
        sureler = [int(r["elapsed"]) for r in toplam_sure]
        aralik = max(1, max(int(r["timeStamp"]) + int(r["elapsed"]) for r in toplam_sure)
                     - min(int(r["timeStamp"]) for r in toplam_sure)) / 1000
        hata = sum(1 for r in toplam_sure if r["success"].lower() != "true")
        cikti.append(f"| **S1+S2 toplam** | {len(toplam_sure)} | {sum(sureler) / len(sureler):.1f} | "
                     f"{persentil(sureler, 90)} | {min(sureler)} | {max(sureler)} | {len(toplam_sure) / aralik:.2f} | "
                     f"{100 * hata / len(toplam_sure):.2f} |")

    kodlar = {}
    for r in satirlar:
        kodlar.setdefault(r["label"], {}).setdefault(r["responseCode"], 0)
        kodlar[r["label"]][r["responseCode"]] += 1
    cikti += ["", "**HTTP kod dağılımı:** " + "; ".join(
        f"{e}: " + ", ".join(f"{k}×{v}" for k, v in sorted(d.items())) for e, d in sorted(kodlar.items()))]

    sonuc_kodu = 0
    if os.path.exists(json_yolu):
        with open(json_yolu, encoding="utf-8") as f:
            b = json.load(f)
        basarili_yatirma = sum(1 for r in etiketler.get("S1_Yatirma", []) if r["responseCode"] == "200")
        beklenen = b["baslangicYatirma"] + basarili_yatirma * b["yatirmaTutari"]
        gercek = float(b["bakiyeYatirma"])
        toplam_ab = float(b["bakiyeA"]) + float(b["bakiyeB"])
        s1_ok = abs(beklenen - gercek) < 0.001
        s2_ok = abs(toplam_ab - b["baslangicToplamAB"]) < 0.001
        cikti += ["", "### Tutarlılık kontrolü", "",
                  "| Senaryo | Beklenen | Gerçekleşen | Fark | Sonuç |", "|---|---:|---:|---:|---|",
                  f"| S1 yatırma hesabı (1000 + {basarili_yatirma} × {b['yatirmaTutari']:g}) | {beklenen:.2f} | "
                  f"{gercek:.2f} | {gercek - beklenen:.2f} | {'✔ tutarlı' if s1_ok else '✘ TUTARSIZ'} |",
                  f"| S2 A+B toplam bakiye | {b['baslangicToplamAB']:.2f} | {toplam_ab:.2f} | "
                  f"{toplam_ab - b['baslangicToplamAB']:.2f} | {'✔ tutarlı' if s2_ok else '✘ TUTARSIZ'} |"]
        if not (s1_ok and s2_ok):
            sonuc_kodu = 1
    else:
        cikti += ["", f"(Bakiye dosyası bulunamadı: {json_yolu})"]

    metin = "\n".join(cikti)
    print(metin)
    with open(os.path.join(os.path.dirname(csv_yolu), "ozet.md"), "w", encoding="utf-8") as f:
        f.write(metin + "\n")
    return sonuc_kodu


if __name__ == "__main__":
    sys.exit(main())
