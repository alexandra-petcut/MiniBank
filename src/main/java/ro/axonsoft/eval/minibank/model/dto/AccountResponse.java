package ro.axonsoft.eval.minibank.model.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountResponse {
    private Long id;
    private String ownerName;
    private String iban;
    private String currency;
    private String accountType;
    private BigDecimal balance;
    private Instant createdAt;
}
