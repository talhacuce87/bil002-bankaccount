package tr.edu.sakarya.bil002.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD ile eklenen özellik: hesap özeti (toplam yatırılan, toplam çekilen, işlem sayısı).
 */
@RestController
@RequestMapping(value = "/api/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountSummaryController {

    private final AccountService accountService;

    public AccountSummaryController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/{accountNumber}/summary")
    public ResponseEntity<Map<String, Object>> summary(@PathVariable String accountNumber) {
        List<Transaction> history = accountService.getTransactionHistory(accountNumber);
        double deposited = 0.0;
        double withdrawn = 0.0;
        long count = 0;
        for (Transaction t : history) {
            if (t.getStatus() != TransactionStatus.SUCCESS) {
                continue;
            }
            count++;
            if (t.getType() == TransactionType.DEPOSIT) {
                deposited += t.getAmount();
            } else if (t.getType() == TransactionType.WITHDRAWAL) {
                withdrawn += t.getAmount();
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("accountNumber", accountNumber);
        body.put("totalDeposited", deposited);
        body.put("totalWithdrawn", withdrawn);
        body.put("transactionCount", count);
        return ResponseEntity.ok(body);
    }
}
