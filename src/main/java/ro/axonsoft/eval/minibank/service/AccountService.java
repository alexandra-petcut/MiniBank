package ro.axonsoft.eval.minibank.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.axonsoft.eval.minibank.exception.BusinessRuleException;
import ro.axonsoft.eval.minibank.exception.ConflictException;
import ro.axonsoft.eval.minibank.exception.ResourceNotFoundException;
import ro.axonsoft.eval.minibank.model.Account;
import ro.axonsoft.eval.minibank.model.AccountType;
import ro.axonsoft.eval.minibank.model.Currency;
import ro.axonsoft.eval.minibank.model.dto.AccountResponse;
import ro.axonsoft.eval.minibank.model.dto.CreateAccountRequest;
import ro.axonsoft.eval.minibank.model.dto.PageResponse;
import ro.axonsoft.eval.minibank.repository.AccountRepository;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final IbanValidationService ibanValidationService;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        String iban = request.getIban().trim().toUpperCase();

        if (!ibanValidationService.isValidIban(iban)) {
            throw new BusinessRuleException("Invalid IBAN");
        }

        Currency currency;
        try {
            currency = Currency.valueOf(request.getCurrency().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Invalid currency. Supported: RON, EUR, USD, GBP");
        }

        AccountType accountType;
        try {
            accountType = AccountType.valueOf(request.getAccountType().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Invalid account type. Supported: CHECKING, SAVINGS");
        }

        if (accountRepository.existsByIban(iban)) {
            throw new ConflictException("An account with this IBAN already exists");
        }

        Account account = Account.builder()
                .ownerName(request.getOwnerName().trim())
                .iban(iban)
                .currency(currency)
                .accountType(accountType)
                .balance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN))
                .createdAt(Instant.now())
                .build();

        account = accountRepository.save(account);
        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        return toResponse(account);
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountResponse> listAccounts(int page, int size) {
        Page<Account> accountPage = accountRepository.findAll(PageRequest.of(page, size));
        return PageResponse.fromPage(accountPage, this::toResponse);
    }

    private AccountResponse toResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .ownerName(account.getOwnerName())
                .iban(account.getIban())
                .currency(account.getCurrency().name())
                .accountType(account.getAccountType().name())
                .balance(account.getBalance().setScale(2, RoundingMode.HALF_EVEN))
                .createdAt(account.getCreatedAt())
                .build();
    }
}
