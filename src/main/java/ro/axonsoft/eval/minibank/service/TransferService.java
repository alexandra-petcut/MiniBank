package ro.axonsoft.eval.minibank.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.axonsoft.eval.minibank.exception.BusinessRuleException;
import ro.axonsoft.eval.minibank.exception.ResourceNotFoundException;
import ro.axonsoft.eval.minibank.model.*;
import ro.axonsoft.eval.minibank.model.dto.CreateTransferRequest;
import ro.axonsoft.eval.minibank.model.dto.PageResponse;
import ro.axonsoft.eval.minibank.model.dto.TransferResponse;
import ro.axonsoft.eval.minibank.repository.AccountRepository;
import ro.axonsoft.eval.minibank.repository.TransactionRepository;
import ro.axonsoft.eval.minibank.repository.TransferRepository;
import ro.axonsoft.eval.minibank.repository.TransferSpecification;

@Service
@RequiredArgsConstructor
public class TransferService {

    private static final long BANK_ACCOUNT_ID = 1L;
    private static final BigDecimal SAVINGS_DAILY_LIMIT_EUR = new BigDecimal("5000.00");

    private final TransferRepository transferRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final ExchangeRateService exchangeRateService;
    private final IbanValidationService ibanValidationService;

    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest request) {
        // 1. Idempotency check
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            Optional<Transfer> existing = transferRepository.findByIdempotencyKey(request.getIdempotencyKey());
            if (existing.isPresent()) {
                return toResponse(existing.get());
            }
        }

        // 2. Basic validation
        String sourceIban = request.getSourceIban().trim().toUpperCase();
        String targetIban = request.getTargetIban().trim().toUpperCase();
        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_EVEN);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Transfer amount must be positive");
        }

        if (sourceIban.equals(targetIban)) {
            throw new BusinessRuleException("Source and target accounts must be different");
        }

        // 3. SEPA validation
        if (!ibanValidationService.isSepaCountry(sourceIban)) {
            throw new BusinessRuleException("Source IBAN does not belong to a SEPA country");
        }
        if (!ibanValidationService.isSepaCountry(targetIban)) {
            throw new BusinessRuleException("Target IBAN does not belong to a SEPA country");
        }

        // 4. Lock accounts in deterministic order to prevent deadlocks
        Account sourceAccount;
        Account targetAccount;

        if (sourceIban.compareTo(targetIban) < 0) {
            sourceAccount = accountRepository.findByIbanForUpdate(sourceIban)
                    .orElseThrow(() -> new ResourceNotFoundException("Source account not found"));
            targetAccount = accountRepository.findByIbanForUpdate(targetIban)
                    .orElseThrow(() -> new ResourceNotFoundException("Target account not found"));
        } else {
            targetAccount = accountRepository.findByIbanForUpdate(targetIban)
                    .orElseThrow(() -> new ResourceNotFoundException("Target account not found"));
            sourceAccount = accountRepository.findByIbanForUpdate(sourceIban)
                    .orElseThrow(() -> new ResourceNotFoundException("Source account not found"));
        }

        // 5. Insufficient funds check (skip for bank account)
        if (sourceAccount.getId() != BANK_ACCOUNT_ID) {
            if (sourceAccount.getBalance().compareTo(amount) < 0) {
                throw new BusinessRuleException("Insufficient funds");
            }
        }

        // 6. SAVINGS daily limit check
        if (sourceAccount.getAccountType() == AccountType.SAVINGS) {
            checkSavingsDailyLimit(sourceAccount, amount);
        }

        // 7. Currency conversion
        Currency sourceCurrency = sourceAccount.getCurrency();
        Currency targetCurrency = targetAccount.getCurrency();
        BigDecimal exchangeRate = null;
        BigDecimal convertedAmount = null;
        BigDecimal creditAmount = amount;

        if (sourceCurrency != targetCurrency) {
            exchangeRate = exchangeRateService.getExchangeRate(sourceCurrency, targetCurrency);
            convertedAmount = exchangeRateService.convert(amount, sourceCurrency, targetCurrency);
            creditAmount = convertedAmount;
        }

        // 8. Update balances (skip bank account)
        if (sourceAccount.getId() != BANK_ACCOUNT_ID) {
            sourceAccount.setBalance(sourceAccount.getBalance().subtract(amount));
            accountRepository.save(sourceAccount);
        }
        if (targetAccount.getId() != BANK_ACCOUNT_ID) {
            targetAccount.setBalance(targetAccount.getBalance().add(creditAmount));
            accountRepository.save(targetAccount);
        }

        // 9. Create transfer record
        Instant now = Instant.now();
        Transfer transfer = Transfer.builder()
                .sourceIban(sourceIban)
                .targetIban(targetIban)
                .amount(amount)
                .currency(sourceCurrency)
                .targetCurrency(targetCurrency)
                .exchangeRate(exchangeRate)
                .convertedAmount(convertedAmount)
                .idempotencyKey(request.getIdempotencyKey())
                .createdAt(now)
                .build();
        transfer = transferRepository.save(transfer);

        // 10. Create transaction records per the matrix
        boolean sourceIsBank = sourceAccount.getId() == BANK_ACCOUNT_ID;
        boolean targetIsBank = targetAccount.getId() == BANK_ACCOUNT_ID;

        if (sourceIsBank && !targetIsBank) {
            // Bank -> User: DEPOSIT on target only
            createTransaction(targetAccount, TransactionType.DEPOSIT, creditAmount,
                    targetAccount.getCurrency(), targetAccount.getBalance(), null, transfer.getId(), now);
        } else if (!sourceIsBank && targetIsBank) {
            // User -> Bank: WITHDRAWAL on source only
            createTransaction(sourceAccount, TransactionType.WITHDRAWAL, amount,
                    sourceAccount.getCurrency(), sourceAccount.getBalance(), null, transfer.getId(), now);
        } else if (!sourceIsBank) {
            // User -> User: TRANSFER_OUT on source, TRANSFER_IN on target
            createTransaction(sourceAccount, TransactionType.TRANSFER_OUT, amount,
                    sourceAccount.getCurrency(), sourceAccount.getBalance(), targetIban, transfer.getId(), now);
            createTransaction(targetAccount, TransactionType.TRANSFER_IN, creditAmount,
                    targetAccount.getCurrency(), targetAccount.getBalance(), sourceIban, transfer.getId(), now);
        }

        return toResponse(transfer);
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransfer(Long id) {
        Transfer transfer = transferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));
        return toResponse(transfer);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransferResponse> listTransfers(String iban, Instant fromDate, Instant toDate, int page, int size) {
        Page<Transfer> transferPage = transferRepository.findAll(
                TransferSpecification.withFilters(iban, fromDate, toDate),
                PageRequest.of(page, size));
        return PageResponse.fromPage(transferPage, this::toResponse);
    }

    private void checkSavingsDailyLimit(Account sourceAccount, BigDecimal newAmount) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant dayStart = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Transfer> todayTransfers = transferRepository.findOutgoingTransfersByIbanAndDay(
                sourceAccount.getIban(), dayStart, dayEnd);

        BigDecimal dailyTotalEur = BigDecimal.ZERO;
        for (Transfer t : todayTransfers) {
            dailyTotalEur = dailyTotalEur.add(exchangeRateService.convertToEur(t.getAmount(), t.getCurrency()));
        }

        BigDecimal newAmountEur = exchangeRateService.convertToEur(newAmount, sourceAccount.getCurrency());
        BigDecimal projectedTotal = dailyTotalEur.add(newAmountEur);

        if (projectedTotal.compareTo(SAVINGS_DAILY_LIMIT_EUR) > 0) {
            throw new BusinessRuleException("Daily transfer limit exceeded for SAVINGS account");
        }
    }

    private void createTransaction(Account account, TransactionType type, BigDecimal amount,
                                   Currency currency, BigDecimal balanceAfter,
                                   String counterpartyIban, Long transferId, Instant timestamp) {
        Transaction transaction = Transaction.builder()
                .accountId(account.getId())
                .timestamp(timestamp)
                .type(type)
                .amount(amount.setScale(2, RoundingMode.HALF_EVEN))
                .currency(currency)
                .balanceAfter(balanceAfter.setScale(2, RoundingMode.HALF_EVEN))
                .counterpartyIban(counterpartyIban)
                .transferId(transferId)
                .build();
        transactionRepository.save(transaction);
    }

    private TransferResponse toResponse(Transfer transfer) {
        return TransferResponse.builder()
                .id(transfer.getId())
                .sourceIban(transfer.getSourceIban())
                .targetIban(transfer.getTargetIban())
                .amount(transfer.getAmount().setScale(2, RoundingMode.HALF_EVEN))
                .currency(transfer.getCurrency().name())
                .targetCurrency(transfer.getTargetCurrency().name())
                .exchangeRate(transfer.getExchangeRate())
                .convertedAmount(transfer.getConvertedAmount())
                .idempotencyKey(transfer.getIdempotencyKey())
                .createdAt(transfer.getCreatedAt())
                .build();
    }
}
