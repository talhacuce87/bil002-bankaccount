# Gereksinimler §5.2 (R-2.1 … R-2.7) ve Bölüm 3 (yatırma limitleri)
Feature: Para yatırma
  Müşteri aktif hesabına, hesap türünün tek seferlik limitini aşmayan
  pozitif bir tutarı yatırabilmeli.

  Scenario: Aktif hesaba geçerli tutarda para yatırılır
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba 500 TL yatırılmaya çalışılır
    Then işlem başarılı olmalı
    And bakiye 1500 TL olmalı
    And işlem geçmişinde DEPOSIT türünde SUCCESS durumunda bir kayıt bulunmalı

  Scenario Outline: Tek seferlik yatırma limiti hesap türüne göre uygulanır
    Given aktif bir <tur> hesap mevcut ve bakiyesi 0 TL
    When hesaba <tutar> TL yatırılmaya çalışılır
    Then işlem sonucu "<sonuc>" olmalı
    And bakiye <yeniBakiye> TL olmalı

    Examples:
      | tur      | tutar    | sonuc      | yeniBakiye |
      | STANDARD | 0.01     | başarılı   | 0.01       |
      | STANDARD | 10000    | başarılı   | 10000      |
      | STANDARD | 10000.01 | reddedildi | 0          |
      | PREMIUM  | 50000    | başarılı   | 50000      |
      | PREMIUM  | 50000.01 | reddedildi | 0          |

  Scenario: Negatif tutar yatırılamaz
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba -50 TL yatırılmaya çalışılır
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And bakiye değişmemeli

  # R-2.2: amount <= 0 (0 dahil) reddedilir. Rapor: H-02
  @hata
  Scenario: Sıfır TL yatırma reddedilir
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba 0 TL yatırılmaya çalışılır
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And bakiye değişmemeli

  Scenario: Dondurulmuş hesaba para yatırılamaz
    Given bakiyesi 300 TL olan FROZEN durumunda bir hesap mevcut
    When hesaba 100 TL yatırılmaya çalışılır
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And bakiye değişmemeli

  # R-2.7 / §6: reddedilen deneme DEPOSIT/FAILED olarak kaydedilir. Rapor: H-11
  @hata
  Scenario: Reddedilen yatırma denemesi işlem geçmişine FAILED olarak yazılır
    Given aktif bir hesap mevcut ve bakiyesi 100 TL
    When hesaba 20000 TL yatırılmaya çalışılır
    Then işlem "limit aşımı" gerekçesiyle reddedilmeli
    And işlem geçmişinde DEPOSIT türünde FAILED durumunda bir kayıt bulunmalı
