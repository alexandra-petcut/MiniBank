package ro.axonsoft.eval.minibank.service;

import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.axonsoft.eval.minibank.exception.ResourceNotFoundException;
import ro.axonsoft.eval.minibank.model.Transaction;
import ro.axonsoft.eval.minibank.model.dto.PageResponse;
import ro.axonsoft.eval.minibank.model.dto.TransactionResponse;
import ro.axonsoft.eval.minibank.repository.AccountRepository;
import ro.axonsoft.eval.minibank.repository.TransactionRepository;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getTransactions(Long accountId, int page, int size) {
        if (!accountRepository.existsById(accountId)) {
            throw new ResourceNotFoundException("Account not found");
        }

        Page<Transaction> txPage = transactionRepository.findByAccountIdOrderByTimestampAsc(
                accountId, PageRequest.of(page, size));
        return PageResponse.fromPage(txPage, this::toResponse);
    }

    private TransactionResponse toResponse(Transaction tx) {
        return TransactionResponse.builder()
                .id(tx.getId())
                .timestamp(tx.getTimestamp())
                .type(tx.getType().name())
                .amount(tx.getAmount().setScale(2, RoundingMode.HALF_EVEN))
                .currency(tx.getCurrency().name())
                .balanceAfter(tx.getBalanceAfter().setScale(2, RoundingMode.HALF_EVEN))
                .counterpartyIban(tx.getCounterpartyIban())
                .transferId(tx.getTransferId())
                .build();
    }
}
