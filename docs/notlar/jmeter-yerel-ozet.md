# JMeter yerel doğrulama koşusu (localhost:8080, 50+20 kullanıcı, 30 sn)

> Bu dosya canlı servis sonucu DEĞİLDİR; planın çalıştığını ve H-15'in yerelde de üretildiğini gösteren yerel kanıttır.

| Örnekleyici | İstek | Ort. (ms) | 90p (ms) | Min | Maks | Throughput (istek/sn) | Hata % |
|---|---:|---:|---:|---:|---:|---:|---:|
| S1_BakiyeSorgu | 6297 | 2.0 | 2 | 1 | 18 | 211.21 | 0.00 |
| S1_Yatirma | 6323 | 2.0 | 2 | 1 | 32 | 211.13 | 0.00 |
| S2_Transfer_AB | 2574 | 2.4 | 4 | 1 | 9 | 85.98 | 16.94 |
| S2_Transfer_BA | 2563 | 2.4 | 4 | 1 | 11 | 85.84 | 15.61 |
| SETUP_Hesap_A | 1 | 2.0 | 2 | 2 | 2 | 500.00 | 0.00 |
| SETUP_Hesap_B | 1 | 2.0 | 2 | 2 | 2 | 500.00 | 0.00 |
| SETUP_Hesap_Yatirma | 1 | 27.0 | 27 | 27 | 27 | 37.04 | 0.00 |
| TEARDOWN_Bakiye_A | 1 | 1.0 | 1 | 1 | 1 | 1000.00 | 0.00 |
| TEARDOWN_Bakiye_B | 1 | 1.0 | 1 | 1 | 1 | 1000.00 | 0.00 |
| TEARDOWN_Bakiye_Y | 1 | 2.0 | 2 | 2 | 2 | 500.00 | 0.00 |
| **S1+S2 toplam** | 17760 | 2.1 | 3 | 1 | 32 | 295.35 | 4.71 |

**HTTP kod dağılımı:** S1_BakiyeSorgu: 200×6297; S1_Yatirma: 200×6323; S2_Transfer_AB: 200×2138, 500×436; S2_Transfer_BA: 200×2163, 500×400; SETUP_Hesap_A: 201×1; SETUP_Hesap_B: 201×1; SETUP_Hesap_Yatirma: 201×1; TEARDOWN_Bakiye_A: 200×1; TEARDOWN_Bakiye_B: 200×1; TEARDOWN_Bakiye_Y: 200×1

### Tutarlılık kontrolü

| Senaryo | Beklenen | Gerçekleşen | Fark | Sonuç |
|---|---:|---:|---:|---|
| S1 yatırma hesabı (1000 + 6323 × 10) | 64230.00 | 20050.00 | -44180.00 | ✘ TUTARSIZ |
| S2 A+B toplam bakiye | 20000.00 | 20020.00 | 20.00 | ✘ TUTARSIZ |
