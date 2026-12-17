package tr.edu.sakarya.bil002.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;

/**
 * Hesap özeti hesaplaması (TDD ile eklendi). Hesabın varlığı AccountService üzerinden doğrulanır;
 * hesap yoksa AccountNotFoundException (404) fırlatılır.
 */
@Service
public class AccountSummaryService {

    private final AccountService accountService;

    public AccountSummaryService(AccountService accountService) {
        this.accountService = accountService;
    }

    @Transactional(readOnly = true)
    public AccountSummary summarize(String accountNumber) {
        List<Transaction> successful = accountService.getTransactionHistory(accountNumber).stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .toList();
        return new AccountSummary(accountNumber,
                total(successful, TransactionType.DEPOSIT),
                total(successful, TransactionType.WITHDRAWAL),
                successful.size());
    }

    private static double total(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .mapToDouble(Transaction::getAmount)
                .sum();
    }
}
