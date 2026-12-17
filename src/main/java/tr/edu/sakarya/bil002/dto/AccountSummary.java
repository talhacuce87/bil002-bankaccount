package tr.edu.sakarya.bil002.dto;

/**
 * Hesap özeti (TDD özelliği). Yalnızca SUCCESS işlemler dikkate alınır.
 *
 * @param accountNumber    hesap numarası
 * @param totalDeposited   başarılı DEPOSIT işlemlerinin toplam tutarı
 * @param totalWithdrawn   başarılı WITHDRAWAL işlemlerinin toplam tutarı
 * @param transactionCount tipi ne olursa olsun başarılı işlem sayısı
 */
public record AccountSummary(String accountNumber, double totalDeposited, double totalWithdrawn,
                             long transactionCount) {
}
