package ro.axonsoft.eval.minibank.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ro.axonsoft.eval.minibank.exception.BusinessRuleException;
import ro.axonsoft.eval.minibank.model.dto.AccountResponse;
import ro.axonsoft.eval.minibank.model.dto.CreateAccountRequest;
import ro.axonsoft.eval.minibank.model.dto.PageResponse;
import ro.axonsoft.eval.minibank.model.dto.TransactionResponse;
import ro.axonsoft.eval.minibank.service.AccountService;
import ro.axonsoft.eval.minibank.service.TransactionService;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.createAccount(request));
    }

    @GetMapping("/{accountId}")
    public AccountResponse getAccount(@PathVariable Long accountId) {
        return accountService.getAccount(accountId);
    }

    @GetMapping
    public PageResponse<AccountResponse> listAccounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        validatePagination(page, size);
        return accountService.listAccounts(page, size);
    }

    @GetMapping("/{accountId}/transactions")
    public PageResponse<TransactionResponse> getTransactions(
            @PathVariable Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        validatePagination(page, size);
        return transactionService.getTransactions(accountId, page, size);
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new BusinessRuleException("Page index must not be less than zero");
        }
        if (size < 1) {
            throw new BusinessRuleException("Page size must not be less than one");
        }
    }
}
