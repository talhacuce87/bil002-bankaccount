# Gereksinimler §4.2 durum geçiş tablosu (11 satır), R-5.x, R-6.x, R-7.x
Feature: Hesap durumu yönetimi
  Banka hesabı dondurulabilmeli, dondurması kaldırılabilmeli ve bakiyesi sıfırsa kapatılabilmeli.
  Kapalı hesap son durumdur; dondurma ve çözme işlemleri bakiyeyi değiştirmez.

  Scenario Outline: Durum geçişleri §4.2 tablosuna uyar
    Given bakiyesi <bakiye> TL olan <durum> durumunda bir hesap mevcut
    When hesap için "<islem>" işlemi yapılmaya çalışılır
    Then işlem sonucu "<sonuc>" olmalı
    And hesabın durumu <yeniDurum> olmalı
    And bakiye <bakiye> TL olmalı

    Examples: Geçerli ve geçersiz geçişler
      | durum  | bakiye | islem               | sonuc      | yeniDurum |
      | ACTIVE | 100    | dondurma            | başarılı   | FROZEN    |
      | ACTIVE | 100    | dondurmayı kaldırma | reddedildi | ACTIVE    |
      | ACTIVE | 0      | kapatma             | başarılı   | CLOSED    |
      | FROZEN | 100    | dondurmayı kaldırma | başarılı   | ACTIVE    |
      | FROZEN | 0      | kapatma             | başarılı   | CLOSED    |
      | CLOSED | 0      | dondurma            | reddedildi | CLOSED    |
      | CLOSED | 0      | dondurmayı kaldırma | reddedildi | CLOSED    |
      | CLOSED | 0      | kapatma             | reddedildi | CLOSED    |

    # R-7.2: bakiyesi olan hesap kapatılamaz (H-07). R-5.1: FROZEN hesap tekrar dondurulamaz (H-08).
    @hata
    Examples: Uygulamanın tabloya uymadığı geçişler
      | durum  | bakiye | islem    | sonuc      | yeniDurum |
      | ACTIVE | 100    | kapatma  | reddedildi | ACTIVE    |
      | FROZEN | 100    | kapatma  | reddedildi | FROZEN    |
      | FROZEN | 100    | dondurma | reddedildi | FROZEN    |

  Scenario: Kapalı hesap tekrar açılamaz
    Given bakiyesi 0 TL olan CLOSED durumunda bir hesap mevcut
    When hesap için "dondurmayı kaldırma" işlemi yapılmaya çalışılır
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And hesabın durumu CLOSED olmalı
