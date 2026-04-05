package ro.axonsoft.eval.minibank.controller;

import jakarta.validation.Valid;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ro.axonsoft.eval.minibank.exception.BusinessRuleException;
import ro.axonsoft.eval.minibank.model.dto.CreateTransferRequest;
import ro.axonsoft.eval.minibank.model.dto.PageResponse;
import ro.axonsoft.eval.minibank.model.dto.TransferResponse;
import ro.axonsoft.eval.minibank.service.TransferService;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(@Valid @RequestBody CreateTransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.createTransfer(request));
    }

    @GetMapping("/{transferId}")
    public TransferResponse getTransfer(@PathVariable Long transferId) {
        return transferService.getTransfer(transferId);
    }

    @GetMapping
    public PageResponse<TransferResponse> listTransfers(
            @RequestParam(required = false) String iban,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (page < 0) {
            throw new BusinessRuleException("Page index must not be less than zero");
        }
        if (size < 1) {
            throw new BusinessRuleException("Page size must not be less than one");
        }
        return transferService.listTransfers(iban, fromDate, toDate, page, size);
    }
}
