"""Belirtilen test metotlarına @Tag("hata") ve kural yorumu ekler.

Kullanım: python scripts/hata_etiketle.py <Dosya.java> <metot>=<"R-x.y: kural. Rapor: H-xx"> ...
Metot zaten etiketliyse dokunmaz. Gerekirse `import org.junit.jupiter.api.Tag;` ekler.
"""
import re
import sys


def main() -> None:
    yol = sys.argv[1]
    with open(yol, encoding="utf-8") as f:
        kaynak = f.read()
    for arg in sys.argv[2:]:
        metot, yorum = arg.split("=", 1)
        desen = re.compile(r"((?:[ \t]*@[^\n]*\n)*?)([ \t]*)void " + re.escape(metot) + r"\(\)([^\n]*)\{\n")
        m = desen.search(kaynak)
        if not m:
            sys.exit(f"Metot bulunamadı: {metot}")
        ann, girinti = m.group(1), m.group(2)
        if '@Tag("hata")' in ann:
            continue
        yeni = (f'{girinti}@Tag("hata")\n' + ann + f"{girinti}void {metot}(){m.group(3)}{{\n"
                + f"{girinti}    // {yorum}\n")
        kaynak = kaynak[:m.start()] + yeni + kaynak[m.end():]
    if "import org.junit.jupiter.api.Tag;" not in kaynak:
        kaynak = kaynak.replace("import org.junit.jupiter.api.Test;",
                                "import org.junit.jupiter.api.Tag;\nimport org.junit.jupiter.api.Test;", 1)
    with open(yol, "w", encoding="utf-8", newline="\n") as f:
        f.write(kaynak)


if __name__ == "__main__":
    main()
