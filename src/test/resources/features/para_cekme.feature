# Gereksinimler §5.3 (R-3.1 … R-3.8) ve Bölüm 3 (günlük çekim limiti)
Feature: Para çekme
  Müşteri aktif hesabından, bakiyesini ve günlük çekim limitini aşmayan tutarı çekebilmeli.

  Scenario: Aktif hesaptan geçerli tutarda para çekilir
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaptan 200 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And bakiye 800 TL olmalı
    And işlem geçmişinde WITHDRAWAL türünde SUCCESS durumunda bir kayıt bulunmalı

  Scenario: Bakiyeden fazla para çekilemez
    Given aktif bir hesap mevcut ve bakiyesi 750 TL
    When hesaptan 750.01 TL çekilmeye çalışılır
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmeli
    And bakiye değişmemeli

  # R-3.4: bakiyenin tamamı çekilebilir. Rapor: H-06
  @hata
  Scenario: Bakiyenin tamamı çekilebilir
    Given aktif bir hesap mevcut ve bakiyesi 750 TL
    When hesaptan 750 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And bakiye 0 TL olmalı

  Scenario Outline: Günlük çekim limiti gün içindeki çekimlerin toplamına uygulanır
    Given aktif bir <tur> hesap mevcut ve bakiyesi 30000 TL
    And hesaptan bugün daha önce <onceki> TL çekilmiş
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then işlem sonucu "<sonuc>" olmalı

    Examples:
      | tur      | onceki | tutar   | sonuc      |
      | STANDARD | 3000   | 2000    | başarılı   |
      | STANDARD | 3000   | 2000.01 | reddedildi |
      | PREMIUM  | 15000  | 4999.99 | başarılı   |
      | PREMIUM  | 15000  | 5000.01 | reddedildi |

    # Bölüm 3: PREMIUM hesaptan günde toplam tam 20.000,00 TL çekilebilir. Rapor: H-05
    @hata
    Examples: PREMIUM günlük limitin tam sınırı
      | tur     | onceki | tutar | sonuc    |
      | PREMIUM | 15000  | 5000  | başarılı |

  Scenario: Transferler günlük çekim limitine sayılmaz
    Given aktif bir hesap mevcut ve bakiyesi 10000 TL
    And "Mehmet" adına bakiyesi 0 TL olan aktif bir STANDARD hesap mevcut
    And "müşteri" hesabından "Mehmet" hesabına daha önce 4000 TL transfer edilmiş
    When hesaptan 5000 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And bakiye 1000 TL olmalı

  # R-3.3: FROZEN hesaptan çekim reddedilir. Rapor: H-04
  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez
    Given bakiyesi 500 TL olan FROZEN durumunda bir hesap mevcut
    When hesaptan 100 TL çekilmeye çalışılır
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And bakiye değişmemeli
