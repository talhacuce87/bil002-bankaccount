# Gereksinimler §5.1 (R-1.1 … R-1.7)
Feature: Hesap açma
  Banka müşterisi geçerli bilgilerle STANDARD veya PREMIUM hesap açabilmeli,
  geçersiz bilgilerle yapılan başvurular reddedilmeli.

  Scenario Outline: Geçerli bilgilerle hesap açılır
    When "<ad>" adına "<tur>" türünde <bakiye> TL başlangıç bakiyeli hesap açılmaya çalışılır
    Then işlem başarılı olmalı
    And hesap ACTIVE durumda ve <bakiye> TL bakiyeyle açılmış olmalı
    And hesap numarası 10 haneli olmalı ve 0 ile başlamamalı
    And işlem geçmişi boş olmalı

    Examples:
      | ad          | tur      | bakiye  |
      | Ayşe Yılmaz | STANDARD | 1000    |
      | Mehmet Kaya | PREMIUM  | 0       |
      | Zeynep Ak   | PREMIUM  | 2500.50 |

  Scenario: Başlangıç bakiyesi belirtilmezse hesap 0 TL bakiyeyle açılır
    When "Ali Veli" adına "STANDARD" türünde başlangıç bakiyesi belirtilmeden hesap açılmaya çalışılır
    Then işlem başarılı olmalı
    And hesap ACTIVE durumda ve 0 TL bakiyeyle açılmış olmalı

  Scenario Outline: Geçersiz bilgilerle hesap açılamaz
    When "<ad>" adına "<tur>" türünde <bakiye> TL başlangıç bakiyeli hesap açılmaya çalışılır
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli

    Examples: Ad ve hesap türü kuralları (R-1.1, R-1.2)
      | ad  | tur      | bakiye |
      |     | STANDARD | 100    |
      | Ali | standard | 100    |
      | Ali | Premium  | 100    |
      | Ali | GOLD     | 100    |

    # R-1.4: negatif başlangıç bakiyesi reddedilmeli. Rapor: H-01
    @hata
    Examples: Negatif başlangıç bakiyesi (R-1.4)
      | ad  | tur      | bakiye |
      | Ali | STANDARD | -100   |
      | Ali | PREMIUM  | -0.01  |
