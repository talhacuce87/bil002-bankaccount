package tr.edu.sakarya.bil002.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.service.AccountSummaryService;

/**
 * TDD ile eklenen özellik: hesap özeti (toplam yatırılan, toplam çekilen, işlem sayısı).
 */
@RestController
@RequestMapping(value = "/api/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountSummaryController {

    private final AccountSummaryService accountSummaryService;

    public AccountSummaryController(AccountSummaryService accountSummaryService) {
        this.accountSummaryService = accountSummaryService;
    }

    @GetMapping("/{accountNumber}/summary")
    public ResponseEntity<AccountSummary> summary(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountSummaryService.summarize(accountNumber));
    }
}
