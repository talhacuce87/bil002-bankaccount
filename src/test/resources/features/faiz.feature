# Gereksinimler §5.8 (R-8.1 … R-8.5)
Feature: Aylık faiz
  Aktif hesaba hesap türüne göre aylık faiz uygulanmalı; faiz kuruşa (yarım yukarı) yuvarlanmalı.

  Scenario Outline: Aylık faiz formüle göre hesaplanır ve bakiyeye eklenir
    Given aktif bir <tur> hesap mevcut ve bakiyesi <bakiye> TL
    When aylık faiz uygulanmaya çalışılır
    Then işlem başarılı olmalı
    And uygulanan faiz <faiz> TL olmalı
    And bakiye <yeniBakiye> TL olmalı
    And işlem geçmişinde INTEREST türünde SUCCESS durumunda bir kayıt bulunmalı

    Examples: Faizin tam TL olduğu örnekler
      | tur      | bakiye | faiz | yeniBakiye |
      | STANDARD | 12000  | 30   | 12030      |
      | STANDARD | 0      | 0    | 0          |

    # R-8.3: faiz kuruşa (2 ondalık, yarım yukarı) yuvarlanır. Rapor: H-03
    @hata
    Examples: Kuruşlu faiz örnekleri (Gereksinimler tablosu)
      | tur      | bakiye  | faiz  | yeniBakiye |
      | STANDARD | 1000    | 2.50  | 1002.50    |
      | PREMIUM  | 1000    | 4.17  | 1004.17    |
      | PREMIUM  | 2500.50 | 10.42 | 2510.92    |

  Scenario Outline: Aktif olmayan hesaba faiz uygulanmaz
    Given bakiyesi <bakiye> TL olan <durum> durumunda bir hesap mevcut
    When aylık faiz uygulanmaya çalışılır
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And bakiye değişmemeli

    Examples:
      | durum  | bakiye |
      | FROZEN | 1000   |
      | CLOSED | 0      |
