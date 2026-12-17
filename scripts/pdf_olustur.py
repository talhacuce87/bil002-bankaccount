"""docs/RAPOR.md dosyasını BYS teslimi için tek PDF'e çevirir.

Kullanım:
    python scripts/pdf_olustur.py <OgrenciNo>

Çıktı: teslim/<OgrenciNo>_TalhaCuce_BIL002.pdf (git'e gitmez; BYS'ye yüklenir).
Gerekenler: `pip install markdown`, Microsoft Edge veya Chrome (başsız yazdırma için).
Rapordaki göreli bağlantılar GitHub adreslerine, görseller yerel dosya yollarına çevrilir.
"""
import html
import pathlib
import re
import shutil
import subprocess
import sys

import markdown

KOK = pathlib.Path(__file__).resolve().parent.parent
REPO_URL = "https://github.com/talhacuce87/bil002-bankaccount"
TARAYICILAR = [
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    "msedge", "google-chrome", "chromium",
]

CSS = """
@page { size: A4; margin: 16mm 14mm 16mm 14mm; }
body { font-family: "Segoe UI", Arial, sans-serif; font-size: 10pt; line-height: 1.45; color: #1b1b1b; }
h1 { font-size: 18pt; border-bottom: 2px solid #333; padding-bottom: 4px; margin-top: 18px; }
h2 { font-size: 14pt; border-bottom: 1px solid #bbb; padding-bottom: 3px; margin-top: 22px; }
h3 { font-size: 11.5pt; margin-top: 16px; }
table { border-collapse: collapse; width: 100%; margin: 8px 0; font-size: 8.4pt; page-break-inside: auto; }
tr { page-break-inside: avoid; }
th, td { border: 1px solid #c8c8c8; padding: 3px 5px; vertical-align: top; text-align: left; }
th { background: #f0f0f0; }
td:first-child { white-space: nowrap; }
code { font-family: Consolas, monospace; font-size: 8.6pt; background: #f4f4f4; padding: 0 2px; }
pre { background: #f4f4f4; padding: 6px 8px; border: 1px solid #ddd; white-space: pre-wrap; font-size: 8.4pt; }
pre code { background: none; padding: 0; }
blockquote { border-left: 3px solid #999; margin: 8px 0; padding: 2px 10px; color: #444; }
img { max-width: 100%; border: 1px solid #ddd; margin: 6px 0; }
a { color: #0b57d0; text-decoration: none; word-break: break-all; }
hr { border: none; border-top: 1px solid #ddd; margin: 14px 0; }
.kapak { page-break-after: always; padding-top: 120px; text-align: center; }
.kapak h1 { border: none; font-size: 22pt; }
.kapak .uni { font-size: 13pt; margin-bottom: 70px; }
.kapak table { width: 80%; margin: 40px auto; font-size: 11pt; }
.kapak td { border: none; border-bottom: 1px solid #ddd; padding: 8px; }
.kapak td:first-child { font-weight: 600; width: 38%; }
.eksik { background: #fff3b0; }
"""


def baglantilari_duzelt(metin: str) -> str:
    """Göreli bağlantıları GitHub'a, görselleri yerel dosyaya yönlendirir."""

    def gorsel(m):
        yol = (KOK / "docs" / m.group(2)).resolve()
        return f"![{m.group(1)}]({yol.as_uri()})"

    metin = re.sub(r"!\[([^\]]*)\]\((img/[^)]+)\)", gorsel, metin)

    def baglanti(m):
        hedef = m.group(2)
        if re.match(r"^(https?:|mailto:|#)", hedef):
            return m.group(0)
        yol = (KOK / "docs" / hedef).resolve()
        try:
            goreli = yol.relative_to(KOK).as_posix()
        except ValueError:
            return m.group(0)
        tur = "tree" if yol.is_dir() else "blob"
        return f"[{m.group(1)}]({REPO_URL}/{tur}/main/{goreli})"

    return re.sub(r"(?<!!)\[([^\]]+)\]\(([^)]+)\)", baglanti, metin)


def kapak_olustur(metin: str, ogrenci_no: str):
    """İlk '---' çizgisine kadar olan kapak alanlarını ayrı bir kapak sayfasına çevirir."""
    bas, _, govde = metin.partition("\n---\n")
    alanlar = re.findall(r"\*\*(.+?):\*\*\s*(.*)", bas)
    satirlar = []
    for ad, deger in alanlar:
        deger = deger.strip()
        if ad.startswith("Öğrenci No") and ogrenci_no:
            deger = ogrenci_no
        if deger.startswith("http"):
            hucre = f'<a href="{html.escape(deger)}">{html.escape(deger)}</a>'
        else:
            hucre = html.escape(deger)
        sinif = ' class="eksik"' if "DOLDURULACAK" in deger else ""
        satirlar.append(f"<tr{sinif}><td>{html.escape(ad)}</td><td>{hucre}</td></tr>")
    kapak = (
        '<div class="kapak"><div class="uni">Sakarya Uygulamalı Bilimler Üniversitesi<br>'
        "Bilgisayar Mühendisliği</div>"
        "<h1>BIL 002 Yazılım Doğrulama ve Sınama<br>Dönem Projesi Test Raporu</h1>"
        f"<table>{''.join(satirlar)}</table></div>"
    )
    return kapak, govde


def main():
    ogrenci_no = sys.argv[1] if len(sys.argv) > 1 else ""
    if not ogrenci_no:
        print("Kullanım: python scripts/pdf_olustur.py <OgrenciNo>")
        sys.exit(2)
    metin = (KOK / "docs" / "RAPOR.md").read_text(encoding="utf-8")
    metin = re.sub(r"\*\*Öğrenci No:\*\*.*", f"**Öğrenci No:** {ogrenci_no}", metin, count=1)

    eksikler = [s for s in metin.splitlines() if "DOLDURULACAK" in s]
    if eksikler:
        print(f"UYARI: raporda {len(eksikler)} satırda [DOLDURULACAK] işareti var:")
        for s in eksikler[:15]:
            print("   ", s.strip()[:110])

    kapak, govde = kapak_olustur(metin, ogrenci_no)
    # Kapaktaki teslim notu (blockquote) PDF'te tekrar etmesin
    govde_html = markdown.markdown(
        baglantilari_duzelt(govde), extensions=["tables", "fenced_code", "sane_lists"])
    govde_html = govde_html.replace("[DOLDURULACAK", '<span class="eksik">[DOLDURULACAK')
    govde_html = re.sub(r'(<span class="eksik">\[DOLDURULACAK[^\]]*\])', r"\1</span>", govde_html)

    cikti_dizin = KOK / "teslim"
    cikti_dizin.mkdir(exist_ok=True)
    html_yol = cikti_dizin / "rapor.html"
    html_yol.write_text(
        "<!DOCTYPE html><html lang='tr'><head><meta charset='utf-8'>"
        f"<title>{ogrenci_no}_TalhaCuce_BIL002</title><style>{CSS}</style></head>"
        f"<body>{kapak}{govde_html}</body></html>", encoding="utf-8")

    tarayici = next((t for t in TARAYICILAR if pathlib.Path(t).exists() or shutil.which(t)), None)
    if not tarayici:
        print(f"Tarayıcı bulunamadı; HTML hazır: {html_yol}")
        sys.exit(1)
    pdf_yol = cikti_dizin / f"{ogrenci_no}_TalhaCuce_BIL002.pdf"
    subprocess.run([tarayici, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    f"--print-to-pdf={pdf_yol}", html_yol.as_uri()],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=180)
    print(f"PDF yazıldı: {pdf_yol} ({pdf_yol.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
