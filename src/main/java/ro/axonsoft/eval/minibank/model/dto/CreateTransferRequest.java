package ro.axonsoft.eval.minibank.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateTransferRequest {

    @NotBlank
    private String sourceIban;

    @NotBlank
    private String targetIban;

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal amount;

    private String idempotencyKey;
}
