# Gereksinimler §5.4 (R-4.1 … R-4.8), G-5 (atomiklik)
Feature: Hesaplar arası transfer
  Müşteri aktif hesabından başka bir aktif hesaba, bakiyesi yettiği kadar para gönderebilmeli.
  Transfer ya tamamen gerçekleşmeli ya hiç gerçekleşmemeli.

  Background:
    Given "Ayşe" adına bakiyesi 1000 TL olan aktif bir STANDARD hesap mevcut
    And "Mehmet" adına bakiyesi 200 TL olan aktif bir PREMIUM hesap mevcut

  Scenario: İki aktif hesap arasında transfer yapılır
    When "Ayşe" hesabından "Mehmet" hesabına 250 TL transfer edilmeye çalışılır
    Then işlem başarılı olmalı
    And "Ayşe" hesabının bakiyesi 750 TL olmalı
    And "Mehmet" hesabının bakiyesi 450 TL olmalı
    And "Ayşe" hesabının işlem geçmişinde TRANSFER türünde SUCCESS durumunda bir kayıt bulunmalı
    And "Mehmet" hesabının işlem geçmişinde TRANSFER türünde SUCCESS durumunda bir kayıt bulunmalı

  Scenario Outline: Transfer tutarı ve bakiye yeterliliği
    When "Ayşe" hesabından "Mehmet" hesabına <tutar> TL transfer edilmeye çalışılır
    Then işlem sonucu "<sonuc>" olmalı
    And "Ayşe" hesabının bakiyesi <ayse> TL olmalı
    And "Mehmet" hesabının bakiyesi <mehmet> TL olmalı

    Examples:
      | tutar   | sonuc      | ayse   | mehmet |
      | 1000    | başarılı   | 0      | 1200   |
      | 0.01    | başarılı   | 999.99 | 200.01 |
      | 1000.01 | reddedildi | 1000   | 200    |
      | 0       | reddedildi | 1000   | 200    |
      | -10     | reddedildi | 1000   | 200    |

  Scenario: Dondurulmuş hesaptan transfer yapılamaz
    Given "Ayşe" adına ait hesap FROZEN durumuna getirilmiş
    When "Ayşe" hesabından "Mehmet" hesabına 100 TL transfer edilmeye çalışılır
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi 1000 TL olmalı
    And "Mehmet" hesabının bakiyesi 200 TL olmalı

  Scenario: Olmayan bir hesaba transfer yapılamaz ve kaynak bakiye değişmez
    When "Ayşe" hesabından olmayan bir hesaba 100 TL transfer edilmeye çalışılır
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi 1000 TL olmalı

  # R-4.3: hedef hesap da ACTIVE olmalı. Rapor: H-10
  @hata
  Scenario: Dondurulmuş hesaba transfer yapılamaz
    Given "Mehmet" adına ait hesap FROZEN durumuna getirilmiş
    When "Ayşe" hesabından "Mehmet" hesabına 100 TL transfer edilmeye çalışılır
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi 1000 TL olmalı
    And "Mehmet" hesabının bakiyesi 200 TL olmalı

  # R-4.4: aynı hesaba transfer reddedilir (400). Rapor: H-09
  @hata
  Scenario: Bir hesaptan aynı hesaba transfer yapılamaz
    When "Ayşe" hesabından kendi hesabına 100 TL transfer edilmeye çalışılır
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi 1000 TL olmalı
